import React from 'react';
import { motion } from 'framer-motion';
import { Award, Crown, Sparkles, X } from 'lucide-react';

export default function RewardPopup({ reward, onClose }) {
  if (!reward) return null;

  const isCyan = Boolean(reward.cyan) && !reward.levelUp;
  const accent = reward.levelUp ? '#FFD36A' : isCyan ? '#24CEFF' : 'var(--gold)';
  const shadow = reward.levelUp
    ? '0 0 46px rgba(255,211,106,0.42), 0 0 80px rgba(145,53,255,0.36)'
    : isCyan
      ? '0 0 42px rgba(36,206,255,0.46), 0 0 72px rgba(8,125,255,0.28)'
      : '0 0 42px rgba(232,184,74,0.34), 0 0 70px rgba(166,107,255,0.22)';

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <motion.div
        initial={{ opacity: 0, scale: 0.9, y: 16 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        transition={{ duration: 0.24, ease: 'easeOut' }}
        className="modal-panel"
        onClick={(e) => e.stopPropagation()}
        style={{
          maxWidth: 460,
          textAlign: 'center',
          background: isCyan
            ? 'linear-gradient(160deg, rgba(0, 29, 66, 0.96), rgba(0, 10, 29, 0.98))'
            : 'linear-gradient(160deg, #1E172E, #0B0D14)',
          border: `2px solid ${accent}`,
          boxShadow: shadow,
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
          <button className="btn btn-sm" onClick={onClose} aria-label="Close reward popup">
            <X size={14} />
          </button>
        </div>
        <div
          style={{
            width: 68,
            height: 68,
            borderRadius: 20,
            margin: '0 auto 14px',
            display: 'grid',
            placeItems: 'center',
            background: isCyan
              ? 'linear-gradient(135deg, rgba(36,206,255,0.28), rgba(8,125,255,0.22))'
              : 'linear-gradient(135deg, rgba(232,184,74,0.28), rgba(166,107,255,0.28))',
            border: `2px solid ${accent}`,
            color: accent,
          }}
        >
          {reward.levelUp ? <Crown size={32} /> : <Sparkles size={30} />}
        </div>
        <div
          className={`badge ${isCyan ? 'badge-cyan' : 'badge-gold'}`}
          style={{ marginBottom: 8, fontSize: 11.5, padding: '5px 12px' }}
        >
          {reward.badge || (isCyan ? `QUEST COMPLETED! +${reward.xp} XP` : 'VERIFIED REWARD')}
        </div>
        <h2
          className="rpg-title"
          style={{ fontSize: 22, color: isCyan ? '#D5F8FF' : 'var(--gold-bright)', marginBottom: 8 }}
        >
          {reward.title}
        </h2>
        <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, margin: '0 0 14px' }}>
          {reward.subtitle}
        </p>
        {reward.xp > 0 && (
          <div
            className="stat-value mono"
            style={{ color: isCyan ? '#24CEFF' : 'var(--emerald)', marginBottom: 14, textShadow: isCyan ? '0 0 16px rgba(36,206,255,0.6)' : undefined }}
          >
            +{reward.xp} XP
          </div>
        )}
        {reward.achievements?.length > 0 && (
          <div style={{ display: 'grid', gap: 6, marginBottom: 16 }}>
            {reward.achievements.map((a) => (
              <div key={a.achievementCode} className="badge badge-gold" style={{ justifyContent: 'center', padding: '6px 12px' }}>
                <Award size={14} /> Unlocked Badge: {a.achievementName} ({a.rarity})
              </div>
            ))}
          </div>
        )}
        <button className={`btn ${isCyan ? 'btn-cyan' : 'btn-primary'}`} onClick={onClose} style={{ width: '100%' }}>
          Continue Quest
        </button>
      </motion.div>
    </div>
  );
}
