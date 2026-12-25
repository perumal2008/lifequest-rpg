import { Capacitor } from '@capacitor/core';
import { apiClient, extractErrorMessage } from './apiClient';
import { getNotificationPermissionStatus, requestNotificationPermission } from './notifications';

export function urlBase64ToUint8Array(base64String) {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
  const rawData = atob(base64);
  const outputArray = new Uint8Array(rawData.length);
  for (let i = 0; i < rawData.length; i += 1) {
    outputArray[i] = rawData.charCodeAt(i);
  }
  return outputArray;
}

export function detectDeviceMetadata() {
  if (typeof navigator === 'undefined') {
    return { deviceLabel: 'Unknown Device', browser: 'Unknown' };
  }
  const ua = navigator.userAgent || '';
  let browser = 'Browser';
  if (/SamsungBrowser/i.test(ua)) browser = 'Samsung Internet';
  else if (/Edg/i.test(ua)) browser = 'Microsoft Edge';
  else if (/Chrome/i.test(ua)) browser = 'Chrome';
  else if (/Firefox/i.test(ua)) browser = 'Firefox';
  else if (/Safari/i.test(ua)) browser = 'Safari';

  const isAndroid = /Android/i.test(ua);
  const isIOS = /iPhone|iPad|iPod/i.test(ua);
  const isStandalone =
    typeof window !== 'undefined' &&
    (window.matchMedia?.('(display-mode: standalone)')?.matches || window.navigator?.standalone === true);

  const platform = isAndroid ? 'Android' : isIOS ? 'iOS' : 'Desktop';
  const mode = isStandalone ? 'PWA' : 'Web';
  return {
    deviceLabel: `${platform} ${mode} (${browser})`,
    browser,
  };
}

export function isWebPushSupported() {
  if (typeof window === 'undefined' || typeof navigator === 'undefined') return false;
  if (Capacitor.isNativePlatform()) return false;
  const isSecure = window.isSecureContext || window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1';
  return (
    isSecure &&
    'serviceWorker' in navigator &&
    'PushManager' in window &&
    'Notification' in window
  );
}

async function getReadyRegistration() {
  if (!('serviceWorker' in navigator)) {
    throw new Error('Service Worker not supported in this browser.');
  }
  let reg = await navigator.serviceWorker.getRegistration('/');
  if (!reg) {
    reg = await navigator.serviceWorker.register('/sw.js', { scope: '/' });
  }
  const readyReg = await navigator.serviceWorker.ready;
  return readyReg || reg;
}

export async function fetchPublicVapidKey() {
  const envKey = import.meta.env.VITE_VAPID_PUBLIC_KEY;
  try {
    const res = await apiClient.get('/notifications/vapid-public-key');
    const data = res.data?.data;
    if (data?.configured && data?.publicKey) {
      return data.publicKey;
    }
  } catch {
    // fall back to envKey if provided
  }
  return envKey || '';
}

export async function subscribeDeviceToWebPush({ forceRenew = false } = {}) {
  if (!isWebPushSupported()) {
    return {
      ok: false,
      diagnosticState: 'UNSUPPORTED DEVICE',
      message: 'Web Push requires HTTPS and a browser with Service Worker + PushManager support.',
    };
  }

  let perm = getNotificationPermissionStatus();
  if (perm === 'default') {
    const granted = await requestNotificationPermission();
    perm = granted ? 'granted' : getNotificationPermissionStatus();
  }
  if (perm === 'denied') {
    return {
      ok: false,
      diagnosticState: 'PERMISSION BLOCKED',
      message: 'Notification permission is blocked in browser/OS settings. Allow notifications for LIFEQUEST and retry.',
    };
  }

  let reg;
  try {
    reg = await getReadyRegistration();
  } catch (err) {
    return {
      ok: false,
      diagnosticState: 'SERVICE WORKER ERROR',
      message: err?.message || 'Service worker could not be activated.',
    };
  }

  const vapidPublicKey = await fetchPublicVapidKey();
  if (!vapidPublicKey) {
    return {
      ok: false,
      diagnosticState: 'BACKEND ERROR',
      message: 'Backend VAPID public key is not configured yet.',
    };
  }

  try {
    let sub = await reg.pushManager.getSubscription();
    if (forceRenew && sub) {
      await sub.unsubscribe();
      sub = null;
    }
    if (!sub) {
      sub = await reg.pushManager.subscribe({
        userVisibleOnly: true,
        applicationServerKey: urlBase64ToUint8Array(vapidPublicKey),
      });
    }

    const json = sub.toJSON();
    const { deviceLabel, browser } = detectDeviceMetadata();
    const res = await apiClient.post('/notifications/subscribe', {
      endpoint: json.endpoint,
      keys: {
        p256dh: json.keys?.p256dh,
        auth: json.keys?.auth,
      },
      deviceLabel,
      browser,
    });

    return {
      ok: true,
      diagnosticState: 'CONNECTED',
      subscription: res.data?.data,
      deviceLabel,
      message: 'Device registered for background Web Push notifications.',
    };
  } catch (err) {
    return {
      ok: false,
      diagnosticState: 'BACKEND ERROR',
      message: extractErrorMessage(err),
    };
  }
}

export async function unsubscribeDeviceFromWebPush() {
  let endpoint = null;
  try {
    if ('serviceWorker' in navigator) {
      const reg = await navigator.serviceWorker.getRegistration('/');
      const sub = await reg?.pushManager?.getSubscription();
      if (sub) {
        endpoint = sub.endpoint;
        await sub.unsubscribe();
      }
    }
  } catch {
    // proceed to notify backend
  }
  const res = await apiClient.post('/notifications/unsubscribe', endpoint ? { endpoint } : {});
  return res.data?.data;
}

export async function getWebPushDiagnostics() {
  const permission = getNotificationPermissionStatus();
  const supported = isWebPushSupported();
  const { deviceLabel } = detectDeviceMetadata();

  let swStatus = 'MISSING';
  let localSub = null;
  if (typeof navigator !== 'undefined' && 'serviceWorker' in navigator) {
    try {
      const reg = await navigator.serviceWorker.getRegistration('/');
      if (reg?.active) swStatus = 'ACTIVE';
      else if (reg?.installing || reg?.waiting) swStatus = 'ACTIVATING';
      if (reg?.pushManager) {
        localSub = await reg.pushManager.getSubscription();
      }
    } catch {
      swStatus = 'ERROR';
    }
  }

  let backendStatus = null;
  let backendError = '';
  try {
    const res = await apiClient.get('/notifications/status');
    backendStatus = res.data?.data || null;
  } catch (err) {
    backendError = extractErrorMessage(err);
  }

  let overallState = 'NOT REGISTERED';
  if (!supported && !Capacitor.isNativePlatform()) {
    overallState = 'UNSUPPORTED DEVICE';
  } else if (permission === 'denied') {
    overallState = 'PERMISSION BLOCKED';
  } else if (swStatus === 'ERROR' || swStatus === 'MISSING') {
    overallState = 'SERVICE WORKER ERROR';
  } else if (backendError || (backendStatus && !backendStatus.vapidConfigured)) {
    overallState = 'BACKEND ERROR';
  } else if (backendStatus?.hasExpiredSubscription && !localSub) {
    overallState = 'SUBSCRIPTION EXPIRED';
  } else if (localSub && (backendStatus?.activeSubscriptions || 0) > 0) {
    overallState = 'CONNECTED';
  }

  return {
    overallState,
    permission,
    supported,
    swStatus,
    hasLocalSubscription: Boolean(localSub),
    deviceLabel,
    backendError,
    backendStatus,
  };
}
