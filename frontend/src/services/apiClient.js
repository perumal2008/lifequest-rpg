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
  timeout: 65000,
  headers: {
    'Content-Type': 'application/json',
    'X-Client-Platform': Capacitor.isNativePlatform() ? 'android-capacitor' : 'web',
  },
});

apiClient.interceptors.request.use((config) => {
  const session = getStoredSession();
  if (session?.accessToken) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  return config;
});

let refreshPromise = null;

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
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
