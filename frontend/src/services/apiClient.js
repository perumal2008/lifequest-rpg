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

// Track slow requests (>3.5s) to surface a non-blocking cold-start / connecting indicator
let activeRequests = 0;
let slowTimer = null;
function emitSlowState(isSlow) {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('lifequest:backend-slow', { detail: { slow: isSlow } }));
  }
}
function onRequestStart() {
  activeRequests += 1;
  if (activeRequests === 1 && !slowTimer) {
    slowTimer = setTimeout(() => {
      if (activeRequests > 0) emitSlowState(true);
    }, 3500);
  }
}
function onRequestEnd() {
  activeRequests = Math.max(0, activeRequests - 1);
  if (activeRequests === 0) {
    if (slowTimer) {
      clearTimeout(slowTimer);
      slowTimer = null;
    }
    emitSlowState(false);
  }
}

// Wrap apiClient.get with in-flight promise deduplication (no stale personal data caching!)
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

apiClient.interceptors.request.use((config) => {
  onRequestStart();
  const session = getStoredSession();
  if (session?.accessToken) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  return config;
});

let refreshPromise = null;

apiClient.interceptors.response.use(
  (response) => {
    onRequestEnd();
    return response;
  },
  async (error) => {
    onRequestEnd();
    const originalRequest = error.config;

    // One safe automatic retry for idempotent GET on transient cold-start / gateway errors
    const status = error?.response?.status;
    const isTransient = !error.response && (error.code === 'ECONNABORTED' || error.code === 'ERR_NETWORK')
      || status === 502 || status === 503 || status === 504;
    if (isTransient && originalRequest?.method === 'get' && !originalRequest._retryTransient) {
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
  const data = err?.response?.data;
  if (data?.errors && typeof data.errors === 'object') {
    const first = Object.values(data.errors)[0];
    if (first) return `${data.message || 'Validation failed'}: ${first}`;
  }
  if (data?.message) return data.message;
  if (!navigator.onLine) return 'You appear to be offline. Server validation requires network connectivity.';
  if (err?.code === 'ECONNABORTED' || err?.code === 'ETIMEDOUT') {
    return 'Server is waking up or taking longer than expected. Please retry in a few seconds.';
  }
  if (err?.code === 'ERR_NETWORK' || err?.message === 'Network Error') {
    return 'Cannot reach the LIFEQUEST server right now (it may be waking up from free-tier sleep). Please retry shortly.';
  }
  return err?.message || fallback;
}
