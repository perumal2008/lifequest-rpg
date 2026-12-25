import React, { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCircle2, RefreshCw, Send, ShieldAlert, Smartphone, Trash2, WifiOff } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import {
  getWebPushDiagnostics,
  subscribeDeviceToWebPush,
  unsubscribeDeviceFromWebPush,
} from '../services/webPush';

const STATE_BADGE_CLASS = {
  CONNECTED: 'badge-emerald',
  'NOT REGISTERED': 'badge-gold',
  'PERMISSION BLOCKED': 'badge-crimson',
  'SERVICE WORKER ERROR': 'badge-crimson',
  'BACKEND ERROR': 'badge-crimson',
  'SUBSCRIPTION EXPIRED': 'badge-gold',
  'UNSUPPORTED DEVICE': 'badge-crimson',
};

export default function NotificationCenterWidget({ onStatusChange }) {
  const { addToast } = useToast();
  const [diag, setDiag] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busyAction, setBusyAction] = useState('');
  const [testOutcome, setTestOutcome] = useState(null);

  const refresh = useCallback(async () => {
    setLoading(true);
    try {
      const next = await getWebPushDiagnostics();
      setDiag(next);
      if (onStatusChange) onStatusChange(next);
    } finally {
      setLoading(false);
    }
  }, [onStatusChange]);

  useEffect(() => {
    refresh();
    const onPush = () => refresh();
    window.addEventListener('lifequest:push-received', onPush);
    return () => window.removeEventListener('lifequest:push-received', onPush);
  }, [refresh]);

  const handleEnable = async (forceRenew = false) => {
    setBusyAction(forceRenew ? 'reregister' : 'enable');
    try {
      const res = await subscribeDeviceToWebPush({ forceRenew });
      addToast(res.message, res.ok ? 'success' : 'error');
      await refresh();
    } finally {
      setBusyAction('');
    }
  };

  const handleDisable = async () => {
    setBusyAction('disable');
    try {
      await unsubscribeDeviceFromWebPush();
      addToast('This device has been unregistered from background push notifications.', 'info');
      await refresh();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusyAction('');
    }
  };

  const handleTestPush = async () => {
    setBusyAction('test');
    setTestOutcome(null);
    try {
      const res = await apiClient.post('/notifications/test', {
        title: 'LIFEQUEST SYSTEM',
        body: 'Test push verified! Background notifications are active, Hunter.',
      });
      const payload = res.data?.data || {};
      setTestOutcome(payload);
      if (payload.pushServiceAccepted) {
        addToast('Push service accepted delivery. Check your device notification shade.', 'success');
      } else {
        addToast(payload.detail || 'Backend accepted request, but push service did not confirm delivery.', 'error');
      }
      await refresh();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusyAction('');
    }
  };

  const stateLabel = diag?.overallState || (loading ? 'CHECKING…' : 'NOT REGISTERED');
  const bs = diag?.backendStatus;

  return (
    <div className="lq-dual-card" data-testid="notification-center-widget">
      <div className="lq-dual-card-head">
        <span className="lq-dual-card-title">
          <Bell size={17} color="var(--primary-purple)" /> Notification Center — Push Diagnostics
        </span>
        <span className={`badge ${STATE_BADGE_CLASS[stateLabel] || 'badge-cyan'}`} data-testid="push-overall-status">
          {stateLabel}
        </span>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))', gap: 10, fontSize: 12.5 }}>
        <div className="lq-dual-mission-row">
          <span style={{ color: 'var(--text-secondary)' }}>Browser Permission</span>
          <strong className="mono">{diag?.permission || 'unknown'}</strong>
        </div>
        <div className="lq-dual-mission-row">
          <span style={{ color: 'var(--text-secondary)' }}>Service Worker</span>
          <strong className="mono">{diag?.swStatus || 'CHECKING'}</strong>
        </div>
        <div className="lq-dual-mission-row">
          <span style={{ color: 'var(--text-secondary)' }}>Local Push Subscription</span>
          <strong className="mono">{diag?.hasLocalSubscription ? 'PRESENT' : 'NONE'}</strong>
        </div>
        <div className="lq-dual-mission-row">
          <span style={{ color: 'var(--text-secondary)' }}>Backend VAPID</span>
          <strong className="mono">
            {diag?.backendError ? 'ERROR' : bs?.vapidConfigured ? 'CONFIGURED' : 'MISSING KEYS'}
          </strong>
        </div>
        <div className="lq-dual-mission-row">
          <span style={{ color: 'var(--text-secondary)' }}>Registered Devices</span>
          <strong className="mono">{bs?.activeSubscriptions ?? 0}</strong>
        </div>
        <div className="lq-dual-mission-row">
          <span style={{ color: 'var(--text-secondary)' }}>Current Device</span>
          <strong style={{ fontSize: 11.5, textAlign: 'right' }}>{diag?.deviceLabel || 'Browser'}</strong>
        </div>
      </div>

      <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', fontSize: 12, color: 'var(--text-muted)' }}>
        <span>
          Last Successful Delivery:{' '}
          <strong style={{ color: 'var(--text-primary)' }}>
            {bs?.lastSuccessfulDelivery ? new Date(bs.lastSuccessfulDelivery).toLocaleString() : 'Never'}
          </strong>
        </span>
        <span>
          Last Attempt:{' '}
          <strong style={{ color: 'var(--text-primary)' }}>
            {bs?.lastDeliveryAttempt ? new Date(bs.lastDeliveryAttempt).toLocaleString() : 'None'}
          </strong>
        </span>
      </div>

      {diag?.overallState === 'PERMISSION BLOCKED' && (
        <div className="alert alert-danger" style={{ fontSize: 12.5 }}>
          <ShieldAlert size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
          Notifications are blocked in your browser/OS settings. Open site settings for LIFEQUEST and allow Notifications.
        </div>
      )}

      {diag?.overallState === 'BACKEND ERROR' && (
        <div className="alert alert-warning" style={{ fontSize: 12.5 }}>
          <WifiOff size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
          {diag.backendError || 'Backend VAPID keys are not configured. Set VAPID_PUBLIC_KEY and VAPID_PRIVATE_KEY on Render.'}
        </div>
      )}

      {testOutcome && (
        <div
          className={`alert ${testOutcome.pushServiceAccepted ? 'alert-success' : 'alert-warning'}`}
          style={{ fontSize: 12.5 }}
          data-testid="push-test-outcome"
        >
          <CheckCircle2 size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
          <strong>Backend Accepted:</strong> {testOutcome.backendAccepted ? 'Yes' : 'No'} |{' '}
          <strong>Push Service Accepted:</strong> {testOutcome.pushServiceAccepted ? `Yes (${testOutcome.sentCount} device)` : 'No'} |{' '}
          <span>{testOutcome.detail}</span>
        </div>
      )}

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <button
          type="button"
          className="lq-btn-rpg-primary"
          disabled={Boolean(busyAction)}
          onClick={() => handleEnable(false)}
        >
          <Smartphone size={14} />
          <span>{busyAction === 'enable' ? 'Registering…' : 'Enable Notifications'}</span>
        </button>
        <button
          type="button"
          className="btn btn-sm btn-cyan"
          disabled={Boolean(busyAction)}
          onClick={handleTestPush}
        >
          <Send size={13} />
          <span>{busyAction === 'test' ? 'Sending…' : 'Test Notification'}</span>
        </button>
        <button
          type="button"
          className="btn btn-sm"
          disabled={Boolean(busyAction) || loading}
          onClick={refresh}
        >
          <RefreshCw size={13} />
          <span>Refresh Status</span>
        </button>
        <button
          type="button"
          className="btn btn-sm"
          disabled={Boolean(busyAction)}
          onClick={() => handleEnable(true)}
        >
          <RefreshCw size={13} />
          <span>{busyAction === 'reregister' ? 'Re-registering…' : 'Re-register Device'}</span>
        </button>
        <button
          type="button"
          className="btn btn-sm"
          disabled={Boolean(busyAction)}
          onClick={handleDisable}
        >
          <Trash2 size={13} />
          <span>{busyAction === 'disable' ? 'Disabling…' : 'Disable Notifications'}</span>
        </button>
      </div>
    </div>
  );
}
