import React, { useState } from 'react';
import { CalendarClock, CheckCircle2, Clock, Play, ShieldAlert, Swords, XCircle } from 'lucide-react';

export default function QuestDetailPanel({ mission, onActivate, onComplete, onPostpone, onResume, onCancel }) {
  const [evidence, setEvidence] = useState('');
  const [learningOutcome, setLearningOutcome] = useState('');
  const [durationMinutesSpent, setDurationMinutesSpent] = useState(mission?.expectedDurationMinutes || 30);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  if (!mission) return null;

  const isCompleted = mission.status === 'COMPLETED';
  const progressPct = isCompleted ? 100 : mission.status === 'ACTIVE' ? 50 : 0;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (evidence.trim().length < 10 || learningOutcome.trim().length < 5) {
      setError('Provide concrete completion evidence (10+ chars) and learning outcome (5+ chars).');
      return;
    }
    setSubmitting(true);
    try {
      await onComplete(mission.id, {
        evidence: evidence.trim(),
        learningOutcome: learningOutcome.trim(),
        durationMinutesSpent: Number(durationMinutesSpent) || 30,
      });
      setEvidence('');
      setLearningOutcome('');
    } catch (err) {
      setError(err.message || 'Verification failed');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ display: 'grid', gap: 16 }}>
      <div className={`rpg-card ${mission.category === 'BOSS_BATTLE' ? 'boss-frame' : 'gold-frame'}`}>
        <div className="card-header">
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            <span className="badge badge-arcane">{mission.category}</span>
            <span className="badge">{mission.difficulty}</span>
            <span className={`badge ${isCompleted ? 'badge-emerald' : 'badge-gold'}`}>{mission.status}</span>
          </div>
          <span className="badge badge-gold">+{mission.xpReward} XP</span>
        </div>

        {(mission.skillTreeCategory || mission.skillCode) && (
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 10 }}>
            {mission.skillTreeCategory && <span className="badge badge-cyan">Skill Tree: {mission.skillTreeCategory.replaceAll('_', ' ')}</span>}
            {mission.skillCode && <span className="badge">Skill: {mission.skillCode}</span>}
          </div>
        )}

        <h2 className="rpg-title" style={{ fontSize: 22, color: 'var(--gold-bright)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
          {mission.category === 'BOSS_BATTLE' && <Swords size={20} color="var(--red)" />}
          {mission.title}
        </h2>
        <p style={{ color: 'var(--text-secondary)', margin: '0 0 14px' }}>{mission.description}</p>

        <div style={{ marginBottom: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 4 }}>
            <span>Quest Progress</span>
            <span className="mono">{progressPct}%</span>
          </div>
          <div className="xp-bar-track">
            <div className="xp-bar-fill" style={{ width: `${progressPct}%` }} />
          </div>
        </div>

        <div style={{ display: 'grid', gap: 8, fontSize: 13.5, color: 'var(--text-secondary)' }}>
          <div><strong>Objective:</strong> {mission.objective}</div>
          <div><strong>Completion Criteria:</strong> {mission.completionCriteria}</div>
          <div><strong>Evidence Required:</strong> {mission.evidenceRequirements}</div>
          <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap', fontSize: 12.5, color: 'var(--text-muted)' }}>
            {mission.expectedDurationMinutes && <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}><Clock size={13} /> {mission.expectedDurationMinutes} min</span>}
            {mission.dueDate && <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}><CalendarClock size={13} /> Due {new Date(mission.dueDate).toLocaleDateString()}</span>}
          </div>
        </div>

        {mission.requiredTasks?.length > 0 && (
          <div style={{ marginTop: 14 }}>
            <strong style={{ fontSize: 13 }}>Required Tasks:</strong>
            <ul style={{ margin: '6px 0 0', paddingLeft: 18, color: 'var(--text-secondary)', fontSize: 13 }}>
              {mission.requiredTasks.map((t, i) => <li key={i}>{t}</li>)}
            </ul>
          </div>
        )}

        {!isCompleted && mission.status !== 'CANCELLED' && (
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 16 }}>
            {mission.status === 'AVAILABLE' && onActivate && (
              <button className="btn btn-cyan btn-sm" onClick={() => onActivate(mission.id)}>
                <Play size={14} /> Accept / Start Quest
              </button>
            )}
            {mission.status === 'ACTIVE' && onPostpone && (
              <button className="btn btn-sm" onClick={() => onPostpone(mission.id)}>Pause Quest</button>
            )}
            {mission.status === 'POSTPONED' && onResume && (
              <button className="btn btn-cyan btn-sm" onClick={() => onResume(mission.id)}>
                <Play size={14} /> Resume Quest
              </button>
            )}
            {onCancel && mission.status === 'AVAILABLE' && (
              <button className="btn btn-danger btn-sm" onClick={() => onCancel(mission.id)}>
                <XCircle size={14} /> Dismiss Quest
              </button>
            )}
          </div>
        )}
      </div>

      {!isCompleted && mission.status === 'ACTIVE' && onComplete && (
        <div className="rpg-card arcane-frame">
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--arcane-400)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
            <CheckCircle2 size={17} /> Submit Completion Evidence
          </h3>
          {error && <div className="alert alert-error">{error}</div>}
          <form onSubmit={submit}>
            <div className="form-field">
              <label>Completion Proof (commits, notes, lab output, solved problems)</label>
              <textarea className="textarea" value={evidence} onChange={(e) => setEvidence(e.target.value)} required />
            </div>
            <div className="form-field">
              <label>Learning Outcome / Deliverable Summary</label>
              <input className="input" value={learningOutcome} onChange={(e) => setLearningOutcome(e.target.value)} required />
            </div>
            <div className="form-field">
              <label>Minutes Spent</label>
              <input className="input" type="number" min={1} max={600} value={durationMinutesSpent} onChange={(e) => setDurationMinutesSpent(e.target.value)} />
            </div>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              <ShieldAlert size={15} /> {submitting ? 'Verifying on Backend...' : 'Complete Mission & Claim Verified XP'}
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
