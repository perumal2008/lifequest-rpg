import React from 'react';
import { motion, useReducedMotion } from 'framer-motion';
import { AlertTriangle, WifiOff, X } from 'lucide-react';
import { useConnection } from '../context/ConnectionContext';
import LoadingProgress from './loading/LoadingProgress';
import RetryConnection from './loading/RetryConnection';

export default function BackendConnectingPill() {
  const {
    activeCount,
    elapsedMs,
    slowPhase,
    status,
    lastError,
    hasCancellableGet,
    initialBootPending,
    initialBootVisible,
    retrying,
    dismissedSlowOverlay,
    retryConnection,
    continueWaiting,
    cancelGets,
  } = useConnection();

  const prefersReduced = useReducedMotion();

  // Do not duplicate the full-screen GlobalLoadingScreen when it is visible
  if (initialBootPending && initialBootVisible) return null;

  const isFailed = status === 'failed' || status === 'offline';
  const isWarmingOrSlow =
    activeCount > 0 && (slowPhase === 'warming' || slowPhase === 'slow') && !dismissedSlowOverlay;

  const visible = isWarmingOrSlow || (isFailed && Boolean(lastError) && !dismissedSlowOverlay);
  const elapsedSec = Math.floor(elapsedMs / 1000);
  const isVerySlow = slowPhase === 'slow';

  let title = 'The server is taking longer than usual...';
  let subtitle = `Still attempting to connect (${elapsedSec}s).`;
  let bannerVariant = '';

  if (status === 'offline') {
    title = 'Offline Mode';
    subtitle = 'Your device is offline. Changes will wait until you reconnect.';
    bannerVariant = 'rpg-slow-banner--error';
  } else if (status === 'failed' && lastError) {
    title = 'Unable to connect to LIFEQUEST server.';
    subtitle = lastError;
    bannerVariant = 'rpg-slow-banner--error';
  } else if (isVerySlow) {
    title = 'Backend Server Waking Up…';
    subtitle = `Waiting ${elapsedSec}s for LIFEQUEST server response. Your data is safe.`;
    bannerVariant = 'rpg-slow-banner--warn';
  }

  if (!visible) return null;

  return (
    <motion.aside
      className={`rpg-slow-banner ${bannerVariant}`.trim()}
      role="status"
      aria-live="polite"
      data-testid="backend-slow-banner"
      initial={prefersReduced ? { opacity: 1 } : { opacity: 0, y: 16 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2 }}
    >
      <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          {isFailed ? (
            <WifiOff size={16} color="#ff9cb0" />
          ) : (
            <AlertTriangle size={16} color={isVerySlow ? '#ffca65' : '#36c8ff'} />
          )}
          <strong style={{ fontSize: '0.86rem', color: '#f3f7ff' }}>{title}</strong>
        </div>
        <button
          type="button"
          onClick={continueWaiting}
          aria-label="Continue waiting in background"
          style={{
            background: 'transparent',
            border: 'none',
            color: '#9baac5',
            cursor: 'pointer',
            padding: 2,
            lineHeight: 1,
          }}
        >
          <X size={15} />
        </button>
      </div>

      <p style={{ margin: '6px 0 10px', fontSize: '0.78rem', lineHeight: 1.4, color: '#b7c4dc' }}>
        {subtitle}
      </p>

      {activeCount > 0 && !isFailed && <LoadingProgress label="Waiting for backend response" />}

      {(isVerySlow || isFailed) && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginTop: 10 }}>
          <RetryConnection onRetry={retryConnection} loading={retrying} label="Retry" />
          {hasCancellableGet && activeCount > 0 && (
            <button type="button" className="rpg-btn-ghost" onClick={cancelGets}>
              Cancel Request
            </button>
          )}
          {activeCount > 0 && (
            <button type="button" className="rpg-btn-ghost" onClick={continueWaiting}>
              Continue Waiting
            </button>
          )}
        </div>
      )}
    </motion.aside>
  );
}
