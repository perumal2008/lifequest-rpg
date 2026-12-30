import React from 'react';
import { Wifi, WifiOff, AlertTriangle, Loader2 } from 'lucide-react';
import { useConnection } from '../../context/ConnectionContext';

const STATUS_META = {
  connected: { label: 'Connected', className: 'rpg-conn-pill--connected', Icon: Wifi },
  connecting: { label: 'Connecting…', className: 'rpg-conn-pill--connecting', Icon: Loader2 },
  slow: { label: 'Slow Connection', className: 'rpg-conn-pill--slow', Icon: AlertTriangle },
  failed: { label: 'Server Unreachable', className: 'rpg-conn-pill--failed', Icon: WifiOff },
  offline: { label: 'Offline', className: 'rpg-conn-pill--offline', Icon: WifiOff },
};

export default function ConnectionStatus({ compact = false, statusOverride = null }) {
  const connection = useConnection();
  const status = statusOverride || connection?.status || 'connected';
  const meta = STATUS_META[status] || STATUS_META.connected;
  const { Icon } = meta;

  return (
    <span
      className={`rpg-conn-pill ${meta.className}`}
      role="status"
      aria-live="polite"
      title={`Backend status: ${meta.label}`}
      data-testid="connection-status-pill"
    >
      <span className="rpg-conn-dot" aria-hidden="true" />
      {!compact && <Icon size={12} aria-hidden="true" />}
      <span>{meta.label}</span>
    </span>
  );
}
