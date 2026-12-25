import React from 'react';
import { CheckCircle2, Lock, Sparkles, Trash2 } from 'lucide-react';

export default function SkillTreeNode({ skill, onSelect, onDelete }) {
  const unlocked = skill.status === 'UNLOCKED';
  const ready = skill.prerequisitesMet;

  return (
    <div
      className={`rpg-card ${unlocked ? 'emerald-frame' : ready ? 'gold-frame' : ''}`}
      style={{ opacity: unlocked || ready ? 1 : 0.78 }}
    >
      <div className="card-header">
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          <span className="badge">Tier {skill.tier}</span>
          <span className={`badge ${unlocked ? 'badge-emerald' : ready ? 'badge-gold' : ''}`}>
            {unlocked ? 'UNLOCKED' : ready ? 'READY' : 'PREREQ LOCKED'}
          </span>
        </div>
        <span className="badge badge-gold">+{skill.xpReward} XP</span>
      </div>

      <h3 style={{ fontSize: 15.5, marginBottom: 6 }}>{skill.name}</h3>
      <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '0 0 8px' }}>{skill.description}</p>
      <div style={{ fontSize: 12, color: 'var(--text-muted)', marginBottom: 12 }}>
        <div><strong>Prerequisites:</strong> {skill.prerequisites?.length ? skill.prerequisites.join(', ') : 'None (Entry Node)'}</div>
        <div><strong>Challenge:</strong> {skill.practicalChallenge}</div>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
        {unlocked ? (
          <span className="badge badge-emerald">
            <CheckCircle2 size={12} /> Verified {skill.unlockedAt ? new Date(skill.unlockedAt).toLocaleDateString() : ''}
          </span>
        ) : (
          <button
            type="button"
            className={`btn btn-sm ${ready ? 'btn-primary' : ''}`}
            disabled={!ready}
            onClick={() => onSelect?.(skill)}
          >
            {ready ? <><Sparkles size={13} /> Verify & Unlock</> : <><Lock size={13} /> Locked by Prerequisites</>}
          </button>
        )}

        {onDelete && (
          <button
            type="button"
            className="btn btn-sm btn-danger"
            onClick={() => onDelete(skill)}
            aria-label={`Delete ${skill.name}`}
            title="Delete skill"
          >
            <Trash2 size={13} /> Delete
          </button>
        )}
      </div>
    </div>
  );
}
