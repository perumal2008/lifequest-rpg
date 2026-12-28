import axios from 'axios';
import { Capacitor } from '@capacitor/core';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
const SESSION_KEY = 'lifequest_session';

export function getStoredSession() {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function setStoredSession(session) {
  if (!session) {
    localStorage.removeItem(SESSION_KEY);
  } else {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  }
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 45000,
  headers: {
    'Content-Type': 'application/json',
    'X-Client-Platform': Capacitor.isNativePlatform() ? 'android-capacitor' : 'web',
  },
});

// --- Centralized Request Telemetry, Progressive Timing & Safe Cancellation ---
const activeRequestsMap = new Map(); // reqId -> { method, url, startedAt, controller, isGet }
const listeners = new Set();
let reqSeq = 0;
let earliestStartAt = null;
let tickInterval = null;
let lastConnectionStatus = typeof navigator !== 'undefined' && !navigator.onLine ? 'offline' : 'connected';
let lastErrorMsg = '';

function computeSnapshot() {
  const count = activeRequestsMap.size;
  const elapsedMs = count > 0 && earliestStartAt ? Math.max(0, Date.now() - earliestStartAt) : 0;
  let slowPhase = 'idle';
  if (count > 0) {
    if (elapsedMs >= 10000) slowPhase = 'slow';
    else if (elapsedMs >= 5000) slowPhase = 'warming';
    else if (elapsedMs >= 300) slowPhase = 'subtle';
  }
  const hasCancellableGet = Array.from(activeRequestsMap.values()).some((r) => r.isGet && r.controller);
  return {
    activeCount: count,
    elapsedMs,
    slowPhase,
    status: lastConnectionStatus,
    lastError: lastErrorMsg,
    hasCancellableGet,
  };
}

function notifyTelemetry() {
  const snap = computeSnapshot();
  listeners.forEach((fn) => {
    try {
      fn(snap);
    } catch {
      // ignore subscriber errors
    }
  });
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('lifequest:backend-slow', {
      detail: { slow: snap.slowPhase === 'warming' || snap.slowPhase === 'slow', ...snap },
    }));
  }
}

export function subscribeConnectionTelemetry(fn) {
  listeners.add(fn);
  fn(computeSnapshot());
  return () => listeners.delete(fn);
}

function ensureTicker() {
  if (tickInterval || activeRequestsMap.size === 0) return;
  tickInterval = setInterval(() => {
    if (activeRequestsMap.size === 0) {
      clearInterval(tickInterval);
      tickInterval = null;
      return;
    }
    notifyTelemetry();
  }, 400);
}

function registerRequestStart(config) {
  const id = ++reqSeq;
  const method = (config.method || 'get').toLowerCase();
  const isGet = method === 'get';
  let controller = null;
  if (isGet && !config.signal && typeof AbortController !== 'undefined') {
    controller = new AbortController();
    config.signal = controller.signal;
  }
  config._telemetryId = id;
  if (activeRequestsMap.size === 0) {
    earliestStartAt = Date.now();
  }
  activeRequestsMap.set(id, { method, url: config.url || '', startedAt: Date.now(), controller, isGet });
  if (lastConnectionStatus !== 'offline') {
    lastConnectionStatus = 'connecting';
  }
  ensureTicker();
  notifyTelemetry();
}

function registerRequestEnd(config, succeeded, err) {
  const id = config?._telemetryId;
  if (id) activeRequestsMap.delete(id);
  if (activeRequestsMap.size === 0) {
    earliestStartAt = null;
    if (tickInterval) {
      clearInterval(tickInterval);
      tickInterval = null;
    }
  }
  if (succeeded) {
    lastConnectionStatus = 'connected';
    lastErrorMsg = '';
  } else if (err && !axios.isCancel(err)) {
    const isNetFailure = !err.response && (err.code === 'ECONNABORTED' || err.code === 'ETIMEDOUT' || err.code === 'ERR_NETWORK' || err.message === 'Network Error');
    const isGatewayDown = err?.response?.status >= 502 && err?.response?.status <= 504;
    if (typeof navigator !== 'undefined' && !navigator.onLine) {
      lastConnectionStatus = 'offline';
      lastErrorMsg = 'You appear to be offline.';
    } else if (isNetFailure || isGatewayDown) {
      lastConnectionStatus = 'failed';
      lastErrorMsg = 'Unable to connect to LIFEQUEST server.';
    } else {
      // Server responded (4xx/500 business error), so backend IS connected
      lastConnectionStatus = 'connected';
    }
  } else if (axios.isCancel(err) && activeRequestsMap.size === 0) {
    lastConnectionStatus = typeof navigator !== 'undefined' && !navigator.onLine ? 'offline' : 'connected';
  }
  notifyTelemetry();
}

/** Cancel only safe idempotent GET requests (never cancels XP/quest/raid mutations). */
export function cancelActiveGetRequests() {
  for (const [id, entry] of activeRequestsMap.entries()) {
    if (entry.isGet && entry.controller) {
      try {
        entry.controller.abort();
      } catch {
        // ignore abort error
      }
      activeRequestsMap.delete(id);
    }
  }
  if (activeRequestsMap.size === 0) {
    earliestStartAt = null;
  }
  notifyTelemetry();
}

// --- In-flight GET Deduplication + Non-idempotent Mutation Guard ---
const inFlightGets = new Map();
const rawGet = apiClient.get.bind(apiClient);
apiClient.get = (url, config = {}) => {
  if (config?.skipDedupe || config?.signal) {
    return rawGet(url, config);
  }
  const session = getStoredSession();
  const tokKey = session?.userId || 'anon';
  const paramKey = config?.params ? JSON.stringify(config.params) : '';
  const dedupeKey = `${tokKey}:${url}:${paramKey}`;
  if (inFlightGets.has(dedupeKey)) {
    return inFlightGets.get(dedupeKey);
  }
  const promise = rawGet(url, config).finally(() => {
    inFlightGets.delete(dedupeKey);
  });
  inFlightGets.set(dedupeKey, promise);
  return promise;
};

const inFlightMutations = new Map();
function guardMutation(methodName, rawFn) {
  return (url, data, config = {}) => {
    if (config?.allowConcurrent) {
      return rawFn(url, data, config);
    }
    const key = `${methodName}:${url}:${data ? JSON.stringify(data).slice(0, 180) : ''}`;
    if (inFlightMutations.has(key)) {
      return Promise.reject(new Error('Request already in progress. Please wait.'));
    }
    const promise = rawFn(url, data, config).finally(() => {
      inFlightMutations.delete(key);
    });
    inFlightMutations.set(key, promise);
    return promise;
  };
}
const rawPost = apiClient.post.bind(apiClient);
const rawPut = apiClient.put.bind(apiClient);
const rawDelete = apiClient.delete.bind(apiClient);
apiClient.post = guardMutation('post', rawPost);
apiClient.put = guardMutation('put', rawPut);
apiClient.delete = (url, config = {}) => guardMutation('delete', (u, _d, c) => rawDelete(u, c))(url, null, config);

// Deduplicated single health probe (prevents spamming Render /health)
let inFlightHealth = null;
let firstBackendResponseMs = null;
let lastHealthLatencyMs = null;

export function getConnectionMetrics() {
  return {
    firstBackendResponseMs,
    lastHealthLatencyMs,
  };
}

export async function checkBackendHealth(force = false, signal = undefined) {
  if (inFlightHealth && !force) return inFlightHealth;
  const startedAt = Date.now();
  inFlightHealth = apiClient
    .get('/health/ready', { timeout: 15000, skipDedupe: true, signal })
    .catch(async (err) => {
      if (axios.isCancel(err)) throw err;
      if (err?.response?.status === 404) {
        return apiClient.get('/health', { timeout: 15000, skipDedupe: true, signal });
      }
      throw err;
    })
    .then((res) => {
      const latency = Math.max(1, Date.now() - startedAt);
      lastHealthLatencyMs = latency;
      if (firstBackendResponseMs === null) {
        firstBackendResponseMs = latency;
      }
      return res;
    })
    .finally(() => {
      inFlightHealth = null;
    });
  return inFlightHealth;
}

apiClient.interceptors.request.use((config) => {
  registerRequestStart(config);
  const session = getStoredSession();
  if (session?.accessToken) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  return config;
});

let refreshPromise = null;

apiClient.interceptors.response.use(
  (response) => {
    registerRequestEnd(response.config, true, null);
    return response;
  },
  async (error) => {
    const originalRequest = error.config;
    registerRequestEnd(originalRequest, false, error);

    if (axios.isCancel(error)) {
      return Promise.reject(error);
    }

    // One safe automatic retry ONLY for idempotent GET on transient cold-start / gateway errors
    const status = error?.response?.status;
    const isTransient = (!error.response && (error.code === 'ECONNABORTED' || error.code === 'ERR_NETWORK'))
      || status === 502 || status === 503 || status === 504;
    if (isTransient && originalRequest?.method === 'get' && !originalRequest._retryTransient && !originalRequest?.url?.includes('/health')) {
      originalRequest._retryTransient = true;
      await new Promise((r) => setTimeout(r, 900));
      return apiClient(originalRequest);
    }

    if (!error.response || error.response.status !== 401 || originalRequest?._retry) {
      return Promise.reject(error);
    }
    const url = originalRequest?.url || '';
    if (url.includes('/auth/login') || url.includes('/auth/register') || url.includes('/auth/refresh')) {
      return Promise.reject(error);
    }

    const session = getStoredSession();
    if (!session?.refreshToken) {
      return Promise.reject(error);
    }

    originalRequest._retry = true;
    try {
      if (!refreshPromise) {
        refreshPromise = axios
          .post(`${API_BASE_URL}/auth/refresh`, { refreshToken: session.refreshToken })
          .then((res) => {
            const updated = res.data?.data;
            setStoredSession(updated);
            return updated;
          })
          .finally(() => {
            refreshPromise = null;
          });
      }
      const nextSession = await refreshPromise;
      originalRequest.headers.Authorization = `Bearer ${nextSession.accessToken}`;
      return apiClient(originalRequest);
    } catch (refreshErr) {
      setStoredSession(null);
      window.dispatchEvent(new Event('lifequest:session-expired'));
      return Promise.reject(refreshErr);
    }
  }
);

export function extractErrorMessage(err, fallback = 'Operation failed') {
  if (axios.isCancel(err)) return 'Request cancelled.';
  const status = err?.response?.status;
  const data = err?.response?.data;
  if (data?.errors && typeof data.errors === 'object') {
    const first = Object.values(data.errors)[0];
    if (first) return `${data.message || 'Validation failed'}: ${first}`;
  }
  if (status === 401) {
    return data?.message || 'Invalid email or password.';
  }
  if (status >= 500) {
    return data?.message || 'LIFEQUEST server encountered an error. Please try again shortly.';
  }
  if (data?.message) return data.message;
  if (typeof navigator !== 'undefined' && !navigator.onLine) {
    return 'You appear to be offline. Waiting for internet connectivity.';
  }
  if (err?.code === 'ECONNABORTED' || err?.code === 'ETIMEDOUT') {
    return 'Backend awakening detected — server is taking longer than usual. Please retry in a moment.';
  }
  if (err?.code === 'ERR_NETWORK' || err?.message === 'Network Error') {
    return 'Unable to reach LIFEQUEST server right now. Automatic connection recovery is active.';
  }
  return err?.message || fallback;
}

export function isNetworkOrColdStartError(err) {
  if (!err || axios.isCancel(err)) return false;
  if (err.response) {
    return err.response.status === 502 || err.response.status === 503 || err.response.status === 504;
  }
  return err.code === 'ECONNABORTED' || err.code === 'ETIMEDOUT' || err.code === 'ERR_NETWORK' || err.message === 'Network Error';
}
