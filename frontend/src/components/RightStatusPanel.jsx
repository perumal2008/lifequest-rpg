import React, { useState } from 'react';
import { Award, GitBranch, Sliders, Sparkles } from 'lucide-react';
import { Link } from 'react-router-dom';
import AttributeBar from './AttributeBar';

export default function RightStatusPanel({
  attributes = [],
  skillsProgress,
  achievements = [],
  stats,
}) {
  const [selectedAttr, setSelectedAttr] = useState(null);
  const unlockedBadges = achievements.filter((a) => a.unlocked).slice(0, 4);
  const assessedCount = attributes.filter((a) => a.currentScore !== null).length;

  return (
    <>
      <aside className="right-status-panel" aria-label="Character status">
        {/* Next Milestone & Skill Summary */}
        <div className="rpg-card gold-frame" style={{ padding: 14 }}>
          <div className="stat-label" style={{ color: 'var(--gold)' }}>Next Character Milestone</div>
          <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 8 }}>
            {stats?.nextLevelReward || 'Reach Level 2 Mastery'}
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: 'var(--text-secondary)' }}>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
              <GitBranch size={13} color="var(--blue)" /> Skills: {skillsProgress?.totalUnlocked ?? 0}/{skillsProgress?.totalSkills ?? 87}
            </span>
            <Link to="/skills">Open Tree</Link>
          </div>
          <div style={{ display: 'flex', gap: 8, marginTop: 8, fontSize: 11.5 }}>
            <Link to="/physical" className="badge badge-cyan">Physical Status</Link>
            <Link to="/career" className="badge badge-arcane">Gov Jobs & Exams</Link>
          </div>
        </div>

        {/* All Character Attributes */}
        <div className="rpg-card" style={{ padding: 14 }}>
          <div className="card-header" style={{ marginBottom: 8 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Sliders size={15} color="var(--blue)" />
              <strong style={{ fontSize: 13.5 }}>{attributes.length || 37} Attributes</strong>
            </div>
            <Link to="/attributes" className="badge badge-cyan">{assessedCount}/{attributes.length || 37} Assessed</Link>
          </div>
          <div style={{ display: 'grid', gap: 6 }}>
            {attributes.map((attr) => (
              <AttributeBar key={attr.attributeKey} attribute={attr} onSelect={setSelectedAttr} compact />
            ))}
          </div>
        </div>

        {/* Achievement Badges */}
        <div className="rpg-card" style={{ padding: 14 }}>
          <div className="card-header" style={{ marginBottom: 8 }}>
            <strong style={{ fontSize: 13.5, display: 'flex', alignItems: 'center', gap: 6 }}>
              <Award size={15} color="var(--gold)" /> Badges
            </strong>
            <Link to="/achievements" style={{ fontSize: 12 }}>Gallery</Link>
          </div>
          {unlockedBadges.length === 0 ? (
            <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
              No badges earned yet. Complete real quests to unlock trophies.
            </div>
          ) : (
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
              {unlockedBadges.map((b) => (
                <span key={b.code} className="badge badge-gold">{b.name}</span>
              ))}
            </div>
          )}
        </div>
      </aside>

      {selectedAttr && (
        <div className="modal-backdrop" onClick={() => setSelectedAttr(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>{selectedAttr.displayName}</h3>
              <span className="badge badge-cyan">{selectedAttr.status}</span>
            </div>
            <div className="stat-value mono" style={{ marginBottom: 10, color: selectedAttr.currentScore === null ? 'var(--text-muted)' : 'var(--gold-bright)' }}>
              {selectedAttr.currentScore === null ? 'UNKNOWN' : `${selectedAttr.currentScore} / 100`}
            </div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', display: 'grid', gap: 8, marginBottom: 14 }}>
              <div><strong>Assessment Method:</strong> {selectedAttr.assessmentMethod}</div>
              <div><strong>Current Weakness:</strong> {selectedAttr.currentWeakness}</div>
              <div><strong>Next Milestone:</strong> {selectedAttr.nextMilestone}</div>
              <div>
                <strong>Verified Evidence:</strong>{' '}
                {selectedAttr.evidence?.length ? selectedAttr.evidence.join(' | ') : 'None submitted yet'}
              </div>
              {selectedAttr.improvementHistory?.length > 0 && (
                <div>
                  <strong>History:</strong>
                  <ul style={{ margin: '4px 0 0', paddingLeft: 18 }}>
                    {selectedAttr.improvementHistory.slice(-4).map((h, i) => (
                      <li key={i}>{h.fromScore ?? 'UNKNOWN'} → {h.toScore} ({h.method})</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 10 }}>
              <Link to="/attributes" className="btn btn-primary btn-sm" onClick={() => setSelectedAttr(null)}>
                <Sparkles size={14} /> Assess Attribute
              </Link>
              <button className="btn btn-sm" onClick={() => setSelectedAttr(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
