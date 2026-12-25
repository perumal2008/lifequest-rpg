import React from 'react';

/**
 * Renders either a determinate progress bar when a real numeric percentage (0..100)
 * is provided, or an honest indeterminate energy sweep when progress is unknown.
 */
export default function LoadingProgress({ value = null, label = 'Loading progress' }) {
  const isDeterminate = typeof value === 'number' && Number.isFinite(value);
  const clamped = isDeterminate ? Math.max(0, Math.min(100, Math.round(value))) : null;

  return (
    <div
      className="rpg-progress-track"
      role="progressbar"
      aria-label={label}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={isDeterminate ? clamped : undefined}
    >
      {isDeterminate ? (
        <div className="rpg-progress-fill" style={{ width: `${clamped}%` }} />
      ) : (
        <div className="rpg-progress-indeterminate" />
      )}
    </div>
  );
}
