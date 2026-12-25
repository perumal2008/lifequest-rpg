import React from 'react';
import { RefreshCw } from 'lucide-react';

export default function RetryConnection({
  onRetry,
  loading = false,
  label = 'Retry Connection',
  variant = 'primary',
}) {
  return (
    <button
      type="button"
      className={variant === 'ghost' ? 'rpg-btn-ghost' : 'rpg-btn-primary'}
      onClick={onRetry}
      disabled={loading}
    >
      <RefreshCw size={14} className={loading ? 'spin' : ''} aria-hidden="true" />
      <span>{loading ? 'Reconnecting…' : label}</span>
    </button>
  );
}
