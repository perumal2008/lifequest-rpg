import React, { useEffect, useState } from 'react';
import { motion, useReducedMotion } from 'framer-motion';
import { ShieldAlert, ArrowRight } from 'lucide-react';
import { useConnection } from '../../context/ConnectionContext';
import RPGLoadingAnimation from './RPGLoadingAnimation';
import LoadingProgress from './LoadingProgress';
import RetryConnection from './RetryConnection';
import ConnectionStatus from './ConnectionStatus';

const BOOT_MESSAGES = [
  'Connecting to the LIFEQUEST world...',
  'Synchronizing your character data...',
  'Preparing your active quests...',
  'Loading your skill progression...',
  'Restoring your adventure...',
  'Almost ready, Hunter!',
];

const RPG_TIPS = [
  'Tip: Consistent daily timetable completions build streak momentum and steady XP.',
  'Tip: Custom AI Skill Trees adapt your quests to any real-world discipline.',
  'Tip: Physical Training scales progressive overload from your logged workout recovery.',
  'Tip: Boss Raids convert weekly study and coding targets into milestone victories.',
];

export default function GlobalLoadingScreen() {
  const {
    initialBootPending,
    initialBootVisible,
    healthError,
    elapsedMs,
    retrying,
    status,
    retryConnection,
    dismissInitialBoot,
    continueWaiting,
  } = useConnection();

  const prefersReduced = useReducedMotion();
  const [msgIdx, setMsgIdx] = useState(0);
  const [tipIdx, setTipIdx] = useState(0);

  const visible = (initialBootPending && initialBootVisible) || (initialBootPending && Boolean(healthError));

  useEffect(() => {
    if (!visible) return undefined;
    const msgTimer = setInterval(() => {
      setMsgIdx((prev) => (prev + 1) % BOOT_MESSAGES.length);
    }, 2400);
    const tipTimer = setInterval(() => {
      setTipIdx((prev) => (prev + 1) % RPG_TIPS.length);
    }, 4500);
    return () => {
      clearInterval(msgTimer);
      clearInterval(tipTimer);
    };
  }, [visible]);

  const elapsedSec = Math.floor(elapsedMs / 1000);
  const isWarming = elapsedMs >= 5000 && elapsedMs < 10000;
  const isVerySlow = elapsedMs >= 10000;

  let heading = BOOT_MESSAGES[msgIdx];
  let subtitle = 'Establishing secure link to the LIFEQUEST Hunter System.';

  if (healthError) {
    heading = 'Unable to connect to LIFEQUEST server.';
    subtitle =
      status === 'offline'
        ? 'Your browser is offline. You can retry once reconnected or enter offline mode.'
        : 'The backend server may be waking up or temporarily unreachable.';
  } else if (isVerySlow) {
    heading = 'Still connecting to LIFEQUEST server…';
    subtitle =
      'The server is taking longer than usual (cold-start wake-up in progress). You can retry, keep waiting, or enter the app.';
  } else if (isWarming) {
    heading = 'The server is taking longer than usual...';
    subtitle = 'Warming up backend services and MongoDB connection pool. Hang tight, Hunter.';
  }

  if (!visible) return null;

  return (
    <motion.div
      className="rpg-loading-overlay"
      role="dialog"
      aria-modal="true"
      aria-label="LIFEQUEST Loading"
      data-testid="global-loading-screen"
      initial={prefersReduced ? { opacity: 1 } : { opacity: 0 }}
      animate={{ opacity: 1 }}
      transition={{ duration: 0.22 }}
    >
      <motion.div
        className="rpg-loading-card"
        initial={prefersReduced ? undefined : { opacity: 0, y: 12, scale: 0.98 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.24 }}
      >
        <div className="rpg-loading-brand">LIFEQUEST // HUNTER SYSTEM</div>
        <RPGLoadingAnimation label="LIFEQUEST energy core" />

        <h2 className="rpg-loading-title">{heading}</h2>
        <p className="rpg-loading-subtitle">{subtitle}</p>

        {!healthError && <LoadingProgress label="Initial server connection" />}

        <div className="rpg-loading-meta">
          <ConnectionStatus />
          {elapsedSec >= 1 && !healthError && <span>Elapsed: {elapsedSec}s</span>}
        </div>

        {healthError && (
          <div
            style={{
              marginTop: 12,
              padding: '9px 12px',
              borderRadius: 10,
              background: 'rgba(255, 82, 119, 0.1)',
              border: '1px solid rgba(255, 82, 119, 0.3)',
              color: '#ffadc0',
              fontSize: '0.78rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 6,
            }}
          >
            <ShieldAlert size={14} />
            <span>{healthError}</span>
          </div>
        )}

        <p className="rpg-loading-tip">{RPG_TIPS[tipIdx]}</p>

        {(healthError || isVerySlow || isWarming) && (
          <div className="rpg-loading-actions">
            <RetryConnection onRetry={retryConnection} loading={retrying} />
            {isVerySlow && !healthError && (
              <button type="button" className="rpg-btn-ghost" onClick={continueWaiting}>
                Continue Waiting
              </button>
            )}
            <button type="button" className="rpg-btn-ghost" onClick={dismissInitialBoot}>
              <span>Enter App</span>
              <ArrowRight size={14} aria-hidden="true" />
            </button>
          </div>
        )}
      </motion.div>
    </motion.div>
  );
}
