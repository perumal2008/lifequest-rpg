import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { ToastProvider } from '../context/ToastContext';
import NotificationCenterWidget from '../components/NotificationCenterWidget';
import { apiClient } from '../services/apiClient';
import {
  getWebPushDiagnostics,
  subscribeDeviceToWebPush,
  urlBase64ToUint8Array,
} from '../services/webPush';

describe('LIFEQUEST PWA Web Push Subscription & Diagnostics', () => {
  const originalSw = navigator.serviceWorker;
  const originalNotification = globalThis.Notification;
  const originalPushManager = globalThis.PushManager;

  beforeEach(() => {
    vi.restoreAllMocks();
    globalThis.PushManager = function PushManager() {};
  });

  afterEach(() => {
    Object.defineProperty(navigator, 'serviceWorker', { value: originalSw, configurable: true });
    globalThis.Notification = originalNotification;
    globalThis.PushManager = originalPushManager;
  });

  it('converts VAPID base64url key and registers PushSubscription with backend', async () => {
    const sampleKey = 'BNcRdreALRFXTkOOUHK1EtK2wtaz5Ry4YfYCA_0QTpQtUbVlUls0VJXg7A8u-Ts1XbjhazAkj7I99e8QcYP7DkM';
    const bytes = urlBase64ToUint8Array(sampleKey);
    expect(bytes).toBeInstanceOf(Uint8Array);
    expect(bytes.length).toBe(65);

    globalThis.Notification = { permission: 'granted', requestPermission: vi.fn(async () => 'granted') };
    const subscribeMock = vi.fn(async () => ({
      endpoint: 'https://fcm.googleapis.com/fcm/send/test-1',
      toJSON: () => ({
        endpoint: 'https://fcm.googleapis.com/fcm/send/test-1',
        keys: { p256dh: 'pubKey123', auth: 'authKey456' },
      }),
    }));

    const reg = {
      active: { state: 'activated' },
      pushManager: {
        getSubscription: vi.fn(async () => null),
        subscribe: subscribeMock,
      },
    };
    Object.defineProperty(navigator, 'serviceWorker', {
      configurable: true,
      value: {
        getRegistration: vi.fn(async () => reg),
        register: vi.fn(async () => reg),
        ready: Promise.resolve(reg),
      },
    });

    vi.spyOn(apiClient, 'get').mockImplementation(async (url) => {
      if (url === '/notifications/vapid-public-key') {
        return { data: { data: { configured: true, publicKey: sampleKey } } };
      }
      if (url === '/notifications/status') {
        return { data: { data: { vapidConfigured: true, activeSubscriptions: 1, devices: [{ deviceLabel: 'Desktop Web' }] } } };
      }
      return { data: { data: {} } };
    });

    const postSpy = vi.spyOn(apiClient, 'post').mockResolvedValue({
      data: { data: { subscriptionId: 'sub-1', active: true } },
    });

    const result = await subscribeDeviceToWebPush();
    expect(result.ok).toBe(true);
    expect(result.diagnosticState).toBe('CONNECTED');
    expect(subscribeMock).toHaveBeenCalledTimes(1);
    expect(postSpy).toHaveBeenCalledWith(
      '/notifications/subscribe',
      expect.objectContaining({
        endpoint: 'https://fcm.googleapis.com/fcm/send/test-1',
        keys: { p256dh: 'pubKey123', auth: 'authKey456' },
      })
    );

    const diag = await getWebPushDiagnostics();
    expect(diag.swStatus).toBe('ACTIVE');
  });

  it('reports PERMISSION BLOCKED when Notification.permission is denied', async () => {
    globalThis.Notification = { permission: 'denied', requestPermission: vi.fn(async () => 'denied') };
    Object.defineProperty(navigator, 'serviceWorker', {
      configurable: true,
      value: { getRegistration: vi.fn(async () => ({ active: {} })) },
    });

    const res = await subscribeDeviceToWebPush();
    expect(res.ok).toBe(false);
    expect(res.diagnosticState).toBe('PERMISSION BLOCKED');
  });

  it('renders NotificationCenterWidget diagnostics and distinguishes backend vs push service acceptance on test', async () => {
    globalThis.Notification = { permission: 'granted' };
    Object.defineProperty(navigator, 'serviceWorker', {
      configurable: true,
      value: {
        getRegistration: vi.fn(async () => ({
          active: {},
          pushManager: {
            getSubscription: vi.fn(async () => ({
              endpoint: 'https://fcm.googleapis.com/fcm/send/test-1',
              unsubscribe: vi.fn(async () => true),
            })),
          },
        })),
      },
    });

    vi.spyOn(apiClient, 'get').mockResolvedValue({
      data: {
        data: {
          vapidConfigured: true,
          activeSubscriptions: 1,
          lastSuccessfulDelivery: null,
          lastDeliveryAttempt: null,
        },
      },
    });
    vi.spyOn(apiClient, 'post').mockResolvedValue({
      data: {
        data: {
          backendAccepted: true,
          pushServiceAccepted: true,
          sentCount: 1,
          detail: 'Push service accepted payload for 1 device(s).',
        },
      },
    });

    render(
      <ToastProvider>
        <NotificationCenterWidget />
      </ToastProvider>
    );

    await waitFor(() => {
      expect(screen.getByTestId('push-overall-status')).toHaveTextContent('CONNECTED');
    });

    fireEvent.click(screen.getByRole('button', { name: /Test Notification/i }));
    await waitFor(() => {
      expect(screen.getByTestId('push-test-outcome')).toBeInTheDocument();
    });
    expect(screen.getByTestId('push-test-outcome')).toHaveTextContent(/Backend Accepted:\s*Yes/i);
    expect(screen.getByTestId('push-test-outcome')).toHaveTextContent(/Push Service Accepted:\s*Yes/i);
  });
});
