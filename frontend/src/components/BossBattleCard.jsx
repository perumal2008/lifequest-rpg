import React from 'react';
import { ShieldAlert, Swords } from 'lucide-react';
import { Link } from 'react-router-dom';

export default function BossBattleCard({ bossMission, onSummonBoss, onInspect }) {
  if (!bossMission) {
    return (
      <div className="rpg-card boss-frame">
        <div className="card-header">
          <h3 className="rpg-title" style={{ color: 'var(--red)', display: 'flex', alignItems: 'center', gap: 8 }}>
            <Swords size={18} /> Boss Encounter Chamber
          </h3>
          <span className="badge badge-crimson">Awaiting Summon</span>
        </div>
        <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginTop: 0 }}>
          No active Boss Battle is currently engaged. Summon a practical milestone Boss calibrated to your skills.
        </p>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {onSummonBoss && (
            <button className="btn btn-danger btn-sm" onClick={onSummonBoss}>
              <Swords size={14} /> Summon Boss Battle
            </button>
          )}
          <Link to="/missions/boss" className="btn btn-sm">Open Boss Arena</Link>
        </div>
      </div>
    );
  }

  return (
    <div className="rpg-card boss-frame" style={{ overflow: 'hidden' }}>
      <svg
        aria-hidden="true"
        viewBox="0 0 220 140"
        style={{ position: 'absolute', right: -10, bottom: -10, width: 170, height: 115, opacity: 0.14, pointerEvents: 'none' }}
      >
        <path d="M110 10 L170 42 L195 100 L110 132 L25 100 L50 42 Z" fill="none" stroke="#FF5B67" strokeWidth="3" />
        <path d="M70 50 L110 85 L150 50 L132 105 L110 92 L88 105 Z" fill="#FF5B67" />
      </svg>

      <div style={{ position: 'relative', zIndex: 1 }}>
        <div className="card-header">
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            <span className="badge badge-crimson"><Swords size={11} /> BOSS BATTLE</span>
            <span className="badge">{bossMission.difficulty || 'BOSS'}</span>
          </div>
          <span className="badge badge-gold">+{bossMission.xpReward} XP</span>
        </div>

        <h3 className="rpg-title" style={{ fontSize: 18, color: '#FFB4BA', marginBottom: 6 }}>
          {bossMission.title}
        </h3>
        <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', margin: '0 0 10px' }}>
          {bossMission.description}
        </p>

        <div style={{ fontSize: 12.5, color: 'var(--text-muted)', display: 'grid', gap: 4, marginBottom: 12 }}>
          <div><strong>Target Domain:</strong> {bossMission.targetAttribute || bossMission.activityCategory}</div>
          <div><strong>Victory Condition:</strong> {bossMission.completionCriteria}</div>
          <div><strong>Proof Required:</strong> {bossMission.evidenceRequirements}</div>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <Link to={`/missions/${bossMission.id}`} className="btn btn-primary btn-sm" onClick={onInspect}>
            <ShieldAlert size={14} /> Enter Boss Chamber
          </Link>
          <Link to="/missions/boss" className="btn btn-sm">All Bosses</Link>
        </div>
      </div>
    </div>
  );
}
