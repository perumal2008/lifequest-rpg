import React from 'react';
import { Crown, Shield } from 'lucide-react';

export default function LevelBadge({ level = 1, rank = 'Beginner', compact = false }) {
  const isElite = level >= 21;
  return (
    <span
      className={`badge ${isElite ? 'badge-arcane' : 'badge-gold'}`}
      style={{ padding: compact ? '2px 8px' : '4px 11px', fontSize: compact ? 10.5 : 11.5 }}
    >
      {isElite ? <Crown size={12} /> : <Shield size={12} />}
      <span>LV {level}</span>
      {!compact && <span>· {rank}</span>}
    </span>
  );
}
