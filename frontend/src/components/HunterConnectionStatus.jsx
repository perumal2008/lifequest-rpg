import React from 'react';
import { motion } from 'framer-motion';
import { CheckCircle2, RefreshCw, WifiOff, Zap } from 'lucide-react';
import { useConnection } from '../context/ConnectionContext';

const STATE_COPY = {
  INITIALIZING: {
    text: '[SYSTEM] Initializing Hunter Connection...',
    tone: 'cyan',
    progress: 20,
  },
  CONNECTING: {
    text: '[ SYSTEM ] Establishing connection to LIFEQUEST...',
    tone: 'cyan',
    progress: 40,
  },
  WAKING_UP: {
    text: '[ SYSTEM ] Backend awakening detected. Restoring server connection...',
    tone: 'arcane',
    progress: 62,
  },
  VERIFYING: {
    text: '[ SYSTEM ] Verifying database and authentication services...',
    tone: 'cyan',
    progress: 85,
  },
  CONNECTED: {
    text: '[ SYSTEM ] Hunter Gate connection established.',
    tone: 'emerald',
    progress: 100,
  },
  DEGRADED: {
    text: '[ SYSTEM ] Verifying database and authentication services...',
    tone: 'warning',
    progress: 75,
  },
  OFFLINE: {
    text: '[ SYSTEM ] Connection interrupted. Retrying automatically...',
    tone: 'danger',
    progress: 15,
  },
  SERVER_ERROR: {
    text: '[ SYSTEM ] Connection interrupted. Retrying automatically...',
    tone: 'danger',
    progress: 30,
  },
};

export default function HunterConnectionStatus() {
  const conn = useConnection();
  if (!conn) return null;

  const { connectionState, retryAttempt, maxRetries, healthLatencyMs, retrying, retryConnection } = conn;
  const meta = STATE_COPY[connectionState] || STATE_COPY.CONNECTING;
  const isReady = connectionState === 'CONNECTED';
  const showRetry = connectionState === 'OFFLINE' || connectionState === 'SERVER_ERROR' || connectionState === 'WAKING_UP' || connectionState === 'DEGRADED';

  return (
    <motion.div
      initial={{ opacity: 0, y: -4 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.25 }}
      data-testid="hunter-connection-status"
      style={{
        marginBottom: 16,
        padding: '10px 12px',
        borderRadius: 10,
        background: 'rgba(10, 18, 42, 0.72)',
        border: isReady
          ? '1px solid rgba(50, 214, 154, 0.4)'
          : '1px solid rgba(54, 200, 255, 0.35)',
        display: 'grid',
        gap: 6,
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 12, fontWeight: 600, color: isReady ? '#32D69A' : '#B8E7FF' }}>
          {isReady ? (
            <CheckCircle2 size={15} color="#32D69A" />
          ) : connectionState === 'OFFLINE' ? (
            <WifiOff size={15} color="#FCA5A5" />
          ) : (
            <motion.span
              animate={{ opacity: [0.45, 1, 0.45] }}
              transition={{ duration: 1.4, repeat: Infinity }}
              style={{ display: 'inline-flex' }}
            >
              <Zap size={15} color="#36C8FF" />
            </motion.span>
          )}
          <span>{meta.text}</span>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          {isReady && healthLatencyMs != null && (
            <span className="badge badge-emerald" style={{ fontSize: 10.5 }}>
              {healthLatencyMs} ms
            </span>
          )}
          {!isReady && retryAttempt > 0 && (
            <span className="badge" style={{ fontSize: 10.5 }}>
              Retry {retryAttempt}/{maxRetries}
            </span>
          )}
          {showRetry && (
            <button
              type="button"
              className="btn btn-sm"
              style={{ padding: '4px 8px', fontSize: 11 }}
              disabled={retrying}
              onClick={retryConnection}
            >
              <RefreshCw size={12} /> {retrying ? 'Checking...' : 'Retry'}
            </button>
          )}
        </div>
      </div>

      {!isReady && (
        <div className="progress-track" style={{ height: 4 }}>
          <motion.div
            className="progress-fill"
            initial={{ width: '10%' }}
            animate={{ width: `${meta.progress}%` }}
            transition={{ duration: 0.4 }}
          />
        </div>
      )}
    </motion.div>
  );
}
