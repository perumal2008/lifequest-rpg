import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  cancelActiveGetRequests,
  checkBackendHealth,
  subscribeConnectionTelemetry,
} from '../services/apiClient';

const ConnectionContext = createContext(null);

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
  const [initialBootPending, setInitialBootPending] = useState(Boolean(autoCheck));
  const [initialBootVisible, setInitialBootVisible] = useState(false);
  const [dismissedSlowOverlay, setDismissedSlowOverlay] = useState(false);
  const [healthError, setHealthError] = useState('');
  const [retrying, setRetrying] = useState(false);

  useEffect(() => {
    const unsub = subscribeConnectionTelemetry((snap) => {
      setTelemetry(snap);
      if (snap.activeCount === 0) {
        setDismissedSlowOverlay(false);
      }
    });
    return unsub;
  }, []);

  // Online / Offline listeners
  useEffect(() => {
    const onOnline = () => {
      setHealthError('');
      window.dispatchEvent(new CustomEvent('lifequest:retry-connection'));
    };
    const onOffline = () => {
      setTelemetry((prev) => ({ ...prev, status: 'offline', lastError: 'You appear to be offline.' }));
    };
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  // Single lightweight initial backend availability check (shows GlobalLoadingScreen ONLY if >300ms)
  useEffect(() => {
    if (!autoCheck) {
      setInitialBootPending(false);
      setInitialBootVisible(false);
      return undefined;
    }
    let active = true;
    const showTimer = setTimeout(() => {
      if (active) setInitialBootVisible(true);
    }, 300);

    checkBackendHealth()
      .then(() => {
        if (!active) return;
        setHealthError('');
        setInitialBootPending(false);
        setInitialBootVisible(false);
      })
      .catch(() => {
        if (!active) return;
        setHealthError('Unable to connect to LIFEQUEST server.');
        // Keep app usable after showing brief feedback or allow user to enter cached/offline mode
      })
      .finally(() => {
        clearTimeout(showTimer);
      });

    return () => {
      active = false;
      clearTimeout(showTimer);
    };
  }, [autoCheck]);

  const retryConnection = useCallback(async () => {
    setRetrying(true);
    setHealthError('');
    try {
      await checkBackendHealth(true);
      setInitialBootPending(false);
      setInitialBootVisible(false);
      window.dispatchEvent(new CustomEvent('lifequest:retry-connection'));
    } catch {
      setHealthError('Unable to connect to LIFEQUEST server.');
    } finally {
      setRetrying(false);
    }
  }, []);

  const dismissInitialBoot = useCallback(() => {
    setInitialBootPending(false);
    setInitialBootVisible(false);
  }, []);

  const continueWaiting = useCallback(() => {
    setDismissedSlowOverlay(true);
  }, []);

  const cancelGets = useCallback(() => {
    cancelActiveGetRequests();
    setDismissedSlowOverlay(true);
  }, []);

  return (
    <ConnectionContext.Provider
      value={{
        ...telemetry,
        initialBootPending,
        initialBootVisible,
        healthError,
        retrying,
        dismissedSlowOverlay,
        retryConnection,
        dismissInitialBoot,
        continueWaiting,
        cancelGets,
      }}
    >
      {children}
    </ConnectionContext.Provider>
  );
}

export function useConnection() {
  return useContext(ConnectionContext);
}
