import React, { useState } from 'react';
import {
  CalendarClock,
  CheckCircle2,
  Clock,
  Cpu,
  Play,
  ShieldAlert,
  Swords,
  XCircle,
} from 'lucide-react';

export default function MissionCard({
  mission,
  onActivate,
  onComplete,
  onPostpone,
  onCancel,
}) {
  const [showCompleteModal, setShowCompleteModal] = useState(false);
  const [evidence, setEvidence] = useState('');
  const [learningOutcome, setLearningOutcome] = useState('');
  const [durationMinutes, setDurationMinutes] = useState(mission.expectedDurationMinutes || 30);
  const [submitting, setSubmitting] = useState(false);
  const [localError, setLocalError] = useState('');

  const statusBadgeClass = {
    AVAILABLE: 'badge-cyan',
    ACTIVE: 'badge-gold',
    COMPLETED: 'badge-emerald',
    POSTPONED: 'badge-arcane',
    FAILED: 'badge-crimson',
    CANCELLED: 'badge-crimson',
  }[mission.status] || 'badge';

  const handleCompleteSubmit = async (e) => {
    e.preventDefault();
    setLocalError('');
    if (evidence.trim().length < 10 || learningOutcome.trim().length < 5) {
      setLocalError('Provide concrete completion evidence (10+ chars) and learning outcome (5+ chars).');
      return;
    }
    setSubmitting(true);
    try {
      await onComplete(mission.id, {
        evidence: evidence.trim(),
        learningOutcome: learningOutcome.trim(),
        durationMinutesSpent: Number(durationMinutes) || 30,
      });
      setShowCompleteModal(false);
      setEvidence('');
      setLearningOutcome('');
    } catch (err) {
      setLocalError(err.message || 'Could not record completion');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <div className={`rpg-card ${mission.category === 'BOSS_BATTLE' ? 'gold-frame' : ''}`}>
        <div className="card-header">
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
            <span className={`badge ${statusBadgeClass}`}>{mission.status}</span>
            <span className="badge badge-arcane">{mission.category}</span>
            <span className="badge">{mission.difficulty}</span>
            {mission.aiGenerated && (
              <span className="badge badge-cyan">
                <Cpu size={11} /> AI
              </span>
            )}
          </div>
          <span className="badge badge-gold">+{mission.xpReward} XP</span>
        </div>

        <h3 style={{ fontSize: 17, marginBottom: 6, display: 'flex', alignItems: 'center', gap: 8 }}>
          {mission.category === 'BOSS_BATTLE' && <Swords size={18} color="var(--gold-400)" />}
          {mission.title}
        </h3>
        <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, margin: '0 0 10px' }}>
          {mission.description}
        </p>

        <div style={{ fontSize: 12.5, color: 'var(--text-muted)', display: 'grid', gap: 4, marginBottom: 12 }}>
          <div><strong>Objective:</strong> {mission.objective}</div>
          <div><strong>Evidence Required:</strong> {mission.evidenceRequirements}</div>
          {mission.expectedDurationMinutes && (
            <div style={{ display: 'flex', alignItems: 'center', gap: 5 }}>
              <Clock size={12} /> Est. {mission.expectedDurationMinutes} min
              {mission.dueDate && (
                <span style={{ marginLeft: 8, display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                  <CalendarClock size={12} /> Due {new Date(mission.dueDate).toLocaleDateString()}
                </span>
              )}
            </div>
          )}
          {mission.aiRationale && (
            <div style={{ color: 'var(--cyan-400)' }}><strong>AI Rationale:</strong> {mission.aiRationale}</div>
          )}
        </div>

        {mission.status !== 'COMPLETED' && mission.status !== 'CANCELLED' && (
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            {mission.status === 'AVAILABLE' && onActivate && (
              <button className="btn btn-sm btn-cyan" onClick={() => onActivate(mission.id)}>
                <Play size={14} /> Activate
              </button>
            )}
            {onComplete && (
              <button className="btn btn-sm btn-primary" onClick={() => setShowCompleteModal(true)}>
                <CheckCircle2 size={14} /> Submit Evidence
              </button>
            )}
            {onPostpone && mission.status !== 'POSTPONED' && (
              <button className="btn btn-sm" onClick={() => onPostpone(mission.id)}>
                Postpone
              </button>
            )}
            {onCancel && (
              <button className="btn btn-sm btn-danger" onClick={() => onCancel(mission.id)}>
                <XCircle size={14} /> Cancel
              </button>
            )}
          </div>
        )}
      </div>

      {showCompleteModal && (
        <div className="modal-backdrop" onClick={() => setShowCompleteModal(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>
                Verify Mission Completion
              </h3>
              <span className="badge badge-gold">+{mission.xpReward} XP</span>
            </div>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 0 }}>
              <strong>{mission.title}</strong> — Passive watching or planning alone never earns XP. Provide concrete evidence below.
            </p>
            {localError && <div className="alert alert-error">{localError}</div>}
            <form onSubmit={handleCompleteSubmit}>
              <div className="form-field">
                <label>Completion Evidence (links, commits, solved count, notes)</label>
                <textarea
                  className="textarea"
                  value={evidence}
                  onChange={(e) => setEvidence(e.target.value)}
                  placeholder="Describe exact output produced or paste commit/note summary..."
                  required
                />
              </div>
              <div className="form-field">
                <label>Learning Outcome / Deliverable Summary</label>
                <input
                  className="input"
                  value={learningOutcome}
                  onChange={(e) => setLearningOutcome(e.target.value)}
                  placeholder="What concrete concept or feature did you prove?"
                  required
                />
              </div>
              <div className="form-field">
                <label>Actual Minutes Spent</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={600}
                  value={durationMinutes}
                  onChange={(e) => setDurationMinutes(e.target.value)}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn" onClick={() => setShowCompleteModal(false)}>
                  Close
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  <ShieldAlert size={15} /> {submitting ? 'Verifying...' : 'Verify & Record XP'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}
