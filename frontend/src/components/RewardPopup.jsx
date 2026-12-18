import React from 'react';
import { motion } from 'framer-motion';
import { Award, Crown, Sparkles, X } from 'lucide-react';

export default function RewardPopup({ reward, onClose }) {
  if (!reward) return null;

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
          background: 'linear-gradient(160deg, #1E172E, #0B0D14)',
          border: '2px solid var(--gold)',
          boxShadow: '0 0 42px rgba(232,184,74,0.34), 0 0 70px rgba(166,107,255,0.22)',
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
            background: 'linear-gradient(135deg, rgba(232,184,74,0.28), rgba(166,107,255,0.28))',
            border: '2px solid var(--gold-bright)',
            color: 'var(--gold-bright)',
          }}
        >
          {reward.levelUp ? <Crown size={32} /> : <Sparkles size={30} />}
        </div>
        <div className="badge badge-gold" style={{ marginBottom: 8 }}>
          {reward.badge || 'VERIFIED REWARD'}
        </div>
        <h2 className="rpg-title" style={{ fontSize: 22, color: 'var(--gold-bright)', marginBottom: 8 }}>
          {reward.title}
        </h2>
        <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, margin: '0 0 14px' }}>
          {reward.subtitle}
        </p>
        {reward.xp > 0 && (
          <div className="stat-value mono" style={{ color: 'var(--emerald)', marginBottom: 14 }}>
            +{reward.xp} VERIFIED XP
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
        <button className="btn btn-primary" onClick={onClose} style={{ width: '100%' }}>
          Continue Quest
        </button>
      </motion.div>
    </div>
  );
}
