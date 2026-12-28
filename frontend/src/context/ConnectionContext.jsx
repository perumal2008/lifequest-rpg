import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import {
  cancelActiveGetRequests,
  checkBackendHealth,
  getConnectionMetrics,
  subscribeConnectionTelemetry,
} from '../services/apiClient';

const ConnectionContext = createContext(null);

const BACKOFF_DELAYS_MS = [1000, 2000, 4000, 8000, 12000];

function withJitter(ms) {
  const factor = 0.85 + Math.random() * 0.3; // +-15% jitter
  return Math.round(ms * factor);
}

export function ConnectionProvider({
  children,
  autoCheck = import.meta.env.MODE !== 'test',
}) {
  const [telemetry, setTelemetry] = useState({
    activeCount: 0,
    elapsedMs: 0,
    slowPhase: 'idle',
    status: typeof navigator !== 'undefined' && !navigator.onLine ? 'offline' : 'connected',
    lastError: '',
    hasCancellableGet: false,
  });
  const [connectionState, setConnectionState] = useState(() => {
    if (typeof navigator !== 'undefined' && !navigator.onLine) return 'OFFLINE';
    return autoCheck ? 'INITIALIZING' : 'CONNECTED';
  });
  const [retryAttempt, setRetryAttempt] = useState(0);
  const [healthLatencyMs, setHealthLatencyMs] = useState(null);
  const [initialBootPending, setInitialBootPending] = useState(Boolean(autoCheck));
  const [initialBootVisible, setInitialBootVisible] = useState(false);
  const [dismissedSlowOverlay, setDismissedSlowOverlay] = useState(false);
  const [healthError, setHealthError] = useState('');
  const [retrying, setRetrying] = useState(false);

  const abortRef = useRef(null);
  const retryTimerRef = useRef(null);
  const mountedRef = useRef(true);

  useEffect(() => {
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
      abortRef.current?.abort();
      if (retryTimerRef.current) clearTimeout(retryTimerRef.current);
    };
  }, []);

  useEffect(() => {
    const unsub = subscribeConnectionTelemetry((snap) => {
      setTelemetry(snap);
      if (snap.activeCount === 0) {
        setDismissedSlowOverlay(false);
      }
    });
    return unsub;
  }, []);

  const runHealthProbe = useCallback(async (attemptIndex = 0, force = false) => {
    if (!mountedRef.current) return false;
    if (typeof navigator !== 'undefined' && !navigator.onLine) {
      setConnectionState('OFFLINE');
      setHealthError('You appear to be offline.');
      return false;
    }

    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;

    if (attemptIndex === 0) {
      setConnectionState('CONNECTING');
    } else {
      setConnectionState('WAKING_UP');
    }

    try {
      const res = await checkBackendHealth(force, controller.signal);
      if (!mountedRef.current) return false;

      setConnectionState('VERIFYING');
      const dbStatus = res?.data?.data?.database;
      const metrics = getConnectionMetrics();
      if (metrics.lastHealthLatencyMs != null) {
        setHealthLatencyMs(metrics.lastHealthLatencyMs);
      }

      if (dbStatus === 'DOWN' || dbStatus === 'DEGRADED') {
        setConnectionState('DEGRADED');
        setHealthError('Unable to connect to LIFEQUEST server.');
        return false;
      }

      setConnectionState('CONNECTED');
      setHealthError('');
      setRetryAttempt(0);
      setInitialBootPending(false);
      setInitialBootVisible(false);
      return true;
    } catch (err) {
      if (!mountedRef.current || err?.name === 'CanceledError' || err?.code === 'ERR_CANCELED') {
        return false;
      }
      const status = err?.response?.status;
      if (status && status >= 500 && status !== 502 && status !== 503 && status !== 504) {
        setConnectionState('SERVER_ERROR');
        setHealthError('Unable to connect to LIFEQUEST server.');
      } else if (typeof navigator !== 'undefined' && !navigator.onLine) {
        setConnectionState('OFFLINE');
        setHealthError('Unable to connect to LIFEQUEST server.');
      } else {
        setConnectionState('WAKING_UP');
        setHealthError('Unable to connect to LIFEQUEST server.');
      }
      return false;
    }
  }, []);

  const scheduleWithBackoff = useCallback((startAttempt = 0) => {
    if (retryTimerRef.current) {
      clearTimeout(retryTimerRef.current);
      retryTimerRef.current = null;
    }
    const run = async (attempt) => {
      if (!mountedRef.current) return;
      setRetryAttempt(attempt);
      const ok = await runHealthProbe(attempt, attempt > 0);
      if (ok || !mountedRef.current) return;

      if (attempt < BACKOFF_DELAYS_MS.length) {
        const delay = withJitter(BACKOFF_DELAYS_MS[attempt]);
        retryTimerRef.current = setTimeout(() => {
          run(attempt + 1);
        }, delay);
      } else {
        setConnectionState((prev) => (prev === 'OFFLINE' ? 'OFFLINE' : 'SERVER_ERROR'));
      }
    };
    run(startAttempt);
  }, [runHealthProbe]);

  // Online / Offline listeners
  useEffect(() => {
    const onOnline = () => {
      setHealthError('');
      setConnectionState('CONNECTING');
      window.dispatchEvent(new CustomEvent('lifequest:retry-connection'));
      scheduleWithBackoff(0);
    };
    const onOffline = () => {
      if (retryTimerRef.current) clearTimeout(retryTimerRef.current);
      setConnectionState('OFFLINE');
      setTelemetry((prev) => ({ ...prev, status: 'offline', lastError: 'You appear to be offline.' }));
    };
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, [scheduleWithBackoff]);

  // Initial background check (shows GlobalLoadingScreen only if > 300ms)
  useEffect(() => {
    if (!autoCheck) {
      setInitialBootPending(false);
      setInitialBootVisible(false);
      setConnectionState('CONNECTED');
      return undefined;
    }
    let active = true;
    const showTimer = setTimeout(() => {
      if (active) setInitialBootVisible(true);
    }, 300);

    scheduleWithBackoff(0);

    return () => {
      active = false;
      clearTimeout(showTimer);
      if (retryTimerRef.current) clearTimeout(retryTimerRef.current);
      abortRef.current?.abort();
    };
  }, [autoCheck, scheduleWithBackoff]);

  const retryConnection = useCallback(async () => {
    setRetrying(true);
    setHealthError('');
    if (retryTimerRef.current) clearTimeout(retryTimerRef.current);
    try {
      const ok = await runHealthProbe(0, true);
      if (ok) {
        window.dispatchEvent(new CustomEvent('lifequest:retry-connection'));
      } else {
        scheduleWithBackoff(1);
      }
    } finally {
      if (mountedRef.current) setRetrying(false);
    }
  }, [runHealthProbe, scheduleWithBackoff]);

  const cancelPendingRequests = useCallback(() => {
    cancelActiveGetRequests('Cancelled by user');
  }, []);

  const dismissSlowOverlay = useCallback(() => {
    setDismissedSlowOverlay(true);
  }, []);

  const enterApp = useCallback(() => {
    setInitialBootPending(false);
    setInitialBootVisible(false);
    setDismissedSlowOverlay(true);
    if (retryTimerRef.current) {
      clearTimeout(retryTimerRef.current);
      retryTimerRef.current = null;
    }
  }, []);

  const effectiveSlowPhase = telemetry.slowPhase;
  const showGlobalLoading =
    !dismissedSlowOverlay &&
    (initialBootVisible ||
      (telemetry.activeCount > 0 &&
        (effectiveSlowPhase === 'subtle' ||
          effectiveSlowPhase === 'warming' ||
          effectiveSlowPhase === 'slow')));

  return (
    <ConnectionContext.Provider
      value={{
        ...telemetry,
        telemetry,
        connectionState,
        retryAttempt,
        maxRetries: BACKOFF_DELAYS_MS.length,
        healthLatencyMs,
        isConnected: connectionState === 'CONNECTED',
        isWakingUp: connectionState === 'WAKING_UP' || connectionState === 'CONNECTING' || connectionState === 'INITIALIZING',
        initialBootPending,
        initialBootVisible,
        showGlobalLoading,
        slowPhase: effectiveSlowPhase,
        dismissedSlowOverlay,
        healthError,
        retrying,
        retryConnection,
        continueWaiting: dismissSlowOverlay,
        cancelGets: cancelPendingRequests,
        dismissInitialBoot: enterApp,
        enterApp,
        cancelPendingRequests,
        dismissSlowOverlay,
      }}
    >
      {children}
    </ConnectionContext.Provider>
  );
}

export function useConnection() {
  return useContext(ConnectionContext);
}
