import React from 'react';
import { ArrowDownRight, ArrowUpRight, HelpCircle } from 'lucide-react';

export default function AttributeBar({ attribute, onSelect, compact = true }) {
  const score = attribute.currentScore;
  const prev = attribute.previousScore;
  const delta = score !== null && prev !== null && prev !== undefined ? score - prev : null;
  const isUnknown = score === null || attribute.status === 'UNKNOWN';

  return (
    <button
      type="button"
      onClick={() => onSelect?.(attribute)}
      style={{
        width: '100%',
        textAlign: 'left',
        background: 'var(--glass-secondary)',
        border: '1px solid var(--glass-border)',
        borderRadius: 10,
        padding: compact ? '7px 10px' : '11px 13px',
        transition: 'border-color 0.16s ease, background 0.16s ease',
      }}
      onMouseEnter={(e) => { e.currentTarget.style.borderColor = 'rgba(232,184,74,0.45)'; }}
      onMouseLeave={(e) => { e.currentTarget.style.borderColor = 'var(--border-subtle)'; }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6, marginBottom: 5 }}>
        <span style={{ fontSize: compact ? 12 : 13, fontWeight: 600, color: 'var(--text-primary)' }}>
          {attribute.displayName}
        </span>
        <div style={{ display: 'flex', alignItems: 'center', gap: 5 }}>
          {delta !== null && delta !== 0 && (
            <span className="mono" style={{ fontSize: 10.5, color: delta > 0 ? 'var(--emerald)' : 'var(--red)', display: 'inline-flex', alignItems: 'center' }}>
              {delta > 0 ? <ArrowUpRight size={11} /> : <ArrowDownRight size={11} />}
              {delta > 0 ? `+${delta}` : delta}
            </span>
          )}
          <span
            className="mono"
            style={{
              fontSize: compact ? 11.5 : 12.5,
              fontWeight: 700,
              color: isUnknown ? 'var(--text-muted)' : score >= 70 ? 'var(--gold-bright)' : 'var(--blue)',
              display: 'inline-flex',
              alignItems: 'center',
              gap: 3,
            }}
          >
            {isUnknown ? <><HelpCircle size={11} /> UNKNOWN</> : `${score}/100`}
          </span>
        </div>
      </div>
      <div className="attr-bar-track">
        <div className={`attr-bar-fill ${score >= 70 ? 'high' : ''}`} style={{ width: `${score ?? 0}%` }} />
      </div>
    </button>
  );
}
