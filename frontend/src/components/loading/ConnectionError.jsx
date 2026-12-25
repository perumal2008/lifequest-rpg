import React from 'react';
import { ServerOff, WifiOff } from 'lucide-react';
import RetryConnection from './RetryConnection';

export default function ConnectionError({
  title = 'Unable to connect to LIFEQUEST server.',
  message,
  onRetry,
  retrying = false,
  offline = false,
  secondaryAction = null,
}) {
  const defaultMessage = offline
    ? 'Your device appears to be offline. Any unsaved inputs on this page remain intact.'
    : 'The backend server may be waking up from sleep or temporarily unreachable. Your current page and entered data are preserved.';

  return (
    <div className="rpg-conn-error-card" role="alert" data-testid="connection-error-card">
      <div style={{ display: 'flex', alignItems: 'flex-start', gap: 12 }}>
        <div
          style={{
            width: 38,
            height: 38,
            borderRadius: 10,
            display: 'grid',
            placeItems: 'center',
            background: 'rgba(255, 82, 119, 0.14)',
            border: '1px solid rgba(255, 82, 119, 0.35)',
            color: '#ff9cb0',
            flexShrink: 0,
          }}
        >
          {offline ? <WifiOff size={18} /> : <ServerOff size={18} />}
        </div>
        <div style={{ flex: 1 }}>
          <h3 style={{ margin: '0 0 4px', fontSize: '0.98rem', color: '#f3f7ff' }}>{title}</h3>
          <p style={{ margin: 0, fontSize: '0.84rem', lineHeight: 1.48, color: '#b7c4dc' }}>
            {message || defaultMessage}
          </p>
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginTop: 14 }}>
            {onRetry && <RetryConnection onRetry={onRetry} loading={retrying} label="Retry" />}
            {secondaryAction}
          </div>
        </div>
      </div>
    </div>
  );
}
