import React from 'react';

export default function XPProgressBar({ current = 0, max = 500, percentage = 0, label = 'XP Progress', compact = false }) {
  const pct = Math.min(100, Math.max(0, percentage || (max > 0 ? Math.round((current / max) * 1000) / 10 : 0)));
  return (
    <div style={{ width: '100%' }}>
      {!compact && (
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11.5, marginBottom: 4 }}>
          <span style={{ color: 'var(--text-secondary)', fontWeight: 600 }}>{label}</span>
          <span className="mono" style={{ color: 'var(--gold-bright)' }}>
            {current} / {max} XP ({pct}%)
          </span>
        </div>
      )}
      <div className="xp-bar-track" style={{ height: compact ? 6 : 9 }}>
        <div className="xp-bar-fill" style={{ width: `${pct}%` }} />
      </div>
    </div>
  );
}
