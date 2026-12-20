import React, { useEffect, useState } from 'react';
import { Loader2 } from 'lucide-react';

export default function BackendConnectingPill() {
  const [slow, setSlow] = useState(false);

  useEffect(() => {
    const handler = (e) => setSlow(Boolean(e?.detail?.slow));
    window.addEventListener('lifequest:backend-slow', handler);
    return () => window.removeEventListener('lifequest:backend-slow', handler);
  }, []);

  if (!slow) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      style={{
        position: 'fixed',
        bottom: 16,
        left: '50%',
        transform: 'translateX(-50%)',
        zIndex: 9999,
        display: 'inline-flex',
        alignItems: 'center',
        gap: 8,
        padding: '8px 14px',
        borderRadius: 999,
        background: 'rgba(0, 20, 49, 0.92)',
        border: '1px solid rgba(36, 206, 255, 0.65)',
        boxShadow: '0 0 18px rgba(36, 206, 255, 0.35)',
        color: '#D5F8FF',
        fontSize: 12,
        fontWeight: 600,
      }}
    >
      <Loader2 size={14} className="spin" />
      <span>Connecting to server (free-tier cold start can take ~30s)…</span>
    </div>
  );
}
