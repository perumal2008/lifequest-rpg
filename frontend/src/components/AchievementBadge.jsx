import React from 'react';
import { Award, Lock } from 'lucide-react';

export default function AchievementBadge({ achievement }) {
  const unlocked = Boolean(achievement.unlocked);
  const frameStyles = {
    LEGENDARY: { border: 'rgba(232,184,74,0.65)', bg: 'linear-gradient(155deg, rgba(44,32,12,0.92), rgba(16,19,27,0.96))', badge: 'badge-gold', glow: '0 0 24px rgba(232,184,74,0.22)' },
    EPIC: { border: 'rgba(166,107,255,0.6)', bg: 'linear-gradient(155deg, rgba(32,16,52,0.92), rgba(16,19,27,0.96))', badge: 'badge-arcane', glow: '0 0 22px rgba(166,107,255,0.2)' },
    RARE: { border: 'rgba(70,165,255,0.55)', bg: 'linear-gradient(155deg, rgba(14,29,48,0.92), rgba(16,19,27,0.96))', badge: 'badge-cyan', glow: '0 0 18px rgba(70,165,255,0.18)' },
    UNCOMMON: { border: 'rgba(50,214,154,0.5)', bg: 'linear-gradient(155deg, rgba(13,34,26,0.92), rgba(16,19,27,0.96))', badge: 'badge-emerald', glow: '0 0 16px rgba(50,214,154,0.16)' },
    COMMON: { border: 'rgba(161,176,200,0.35)', bg: 'linear-gradient(155deg, rgba(21,28,44,0.92), rgba(12,15,23,0.96))', badge: 'badge', glow: 'none' },
  };
  const st = unlocked
    ? (frameStyles[achievement.rarity] || frameStyles.COMMON)
    : { border: 'rgba(102,117,143,0.22)', bg: 'rgba(12,14,20,0.78)', badge: 'badge', glow: 'none' };

  return (
    <div
      className="rpg-card"
      style={{
        background: st.bg,
        borderColor: st.border,
        boxShadow: unlocked ? `var(--shadow-card), ${st.glow}` : 'none',
        opacity: unlocked ? 1 : 0.68,
      }}
    >
      <div className="card-header">
        <span className={`badge ${unlocked ? st.badge : ''}`}>{achievement.rarity}</span>
        <span className="badge">{achievement.category}</span>
      </div>
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 8 }}>
        <div
          style={{
            width: 38,
            height: 38,
            borderRadius: 10,
            display: 'grid',
            placeItems: 'center',
            background: unlocked ? 'rgba(232,184,74,0.14)' : 'rgba(102,117,143,0.12)',
            border: `1px solid ${st.border}`,
            color: unlocked ? 'var(--gold-bright)' : 'var(--text-muted)',
          }}
        >
          {unlocked ? <Award size={19} /> : <Lock size={16} />}
        </div>
        <div>
          <h3 style={{ fontSize: 15 }}>{achievement.name}</h3>
          <div style={{ fontSize: 11, color: unlocked ? 'var(--emerald)' : 'var(--text-muted)' }}>
            {unlocked ? `Unlocked ${new Date(achievement.unlockedAt).toLocaleDateString()}` : 'Locked'}
          </div>
        </div>
      </div>
      <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '0 0 10px' }}>{achievement.description}</p>
      <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
        <strong>Condition:</strong> {achievement.unlockCondition}
      </div>
      {unlocked && achievement.evidence && (
        <div style={{ fontSize: 11.5, color: 'var(--emerald)', marginTop: 6 }}>
          <strong>Verified Proof:</strong> {achievement.evidence}
        </div>
      )}
    </div>
  );
}
