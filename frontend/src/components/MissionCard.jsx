import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  CalendarClock,
  CheckCircle2,
  Clock,
  Compass,
  Cpu,
  ExternalLink,
  Flame,
  Play,
  ShieldAlert,
  Sparkles,
  Swords,
  Target,
  XCircle,
} from 'lucide-react';

const CATEGORY_VISUALS = {
  MAIN: { frame: 'gold-frame', icon: Compass, color: 'var(--gold)' },
  DAILY: { frame: 'blue-frame', icon: Flame, color: 'var(--blue)' },
  WEEKLY: { frame: 'emerald-frame', icon: Target, color: 'var(--emerald)' },
  MONTHLY: { frame: 'arcane-frame', icon: Sparkles, color: 'var(--purple)' },
  SIDE_QUEST: { frame: 'arcane-frame', icon: Sparkles, color: 'var(--arcane-400)' },
  BOSS_BATTLE: { frame: 'boss-frame', icon: Swords, color: 'var(--red)' },
};

export default function MissionCard({
  mission,
  onActivate,
  onComplete,
  onPostpone,
  onCancel,
  onResume,
}) {
  const [showCompleteModal, setShowCompleteModal] = useState(false);
  const [evidence, setEvidence] = useState('');
  const [learningOutcome, setLearningOutcome] = useState('');
  const [durationMinutes, setDurationMinutes] = useState(mission.expectedDurationMinutes || 30);
  const [submitting, setSubmitting] = useState(false);
  const [localError, setLocalError] = useState('');

  const catVis = CATEGORY_VISUALS[mission.category] || { frame: '', icon: Target, color: 'var(--gold)' };
  const CatIcon = catVis.icon;
  const isCompleted = mission.status === 'COMPLETED';
  const progressPct = isCompleted ? 100 : mission.status === 'ACTIVE' ? 50 : 0;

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
      <div className={`rpg-card ${catVis.frame}`}>
        <div className="card-header">
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, alignItems: 'center' }}>
            <CatIcon size={16} color={catVis.color} />
            <span className={`badge ${statusBadgeClass}`}>{mission.status}</span>
            <span className="badge badge-arcane">{mission.category}</span>
            <span className="badge">{mission.difficulty}</span>
            {mission.aiGenerated && (
              <span className="badge badge-cyan"><Cpu size={11} /> AI</span>
            )}
          </div>
          <span className="badge badge-gold">+{mission.xpReward} XP</span>
        </div>

        {(mission.skillTreeCategory || mission.skillCode) && (
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 8 }}>
            {mission.skillTreeCategory && (
              <span className="badge badge-cyan">
                Tree: {mission.skillTreeDisplayName || mission.skillTreeCategory.replaceAll('_', ' ')}
              </span>
            )}
            {mission.skillCode && <span className="badge">Skill: {mission.skillCode}</span>}
          </div>
        )}

        <Link to={`/missions/${mission.id}`} style={{ color: 'inherit', textDecoration: 'none' }}>
          <h3 style={{ fontSize: 16.5, marginBottom: 6, display: 'flex', alignItems: 'center', gap: 6 }}>
            {mission.title}
            <ExternalLink size={13} color="var(--text-muted)" />
          </h3>
        </Link>
        <p style={{ color: 'var(--text-secondary)', fontSize: 13, margin: '0 0 10px' }}>
          {mission.description}
        </p>

        <div style={{ marginBottom: 10 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11.5, marginBottom: 3 }}>
            <span style={{ color: 'var(--text-muted)' }}>Progress</span>
            <span className="mono">{isCompleted ? '1 / 1 completed' : mission.status === 'ACTIVE' ? 'In Progress' : '0 / 1'}</span>
          </div>
          <div className="attr-bar-track">
            <div className={`attr-bar-fill ${isCompleted ? 'high' : ''}`} style={{ width: `${progressPct}%` }} />
          </div>
        </div>

        <div style={{ fontSize: 12, color: 'var(--text-muted)', display: 'grid', gap: 4, marginBottom: 12 }}>
          <div><strong>Objective:</strong> {mission.objective}</div>
          <div><strong>Proof:</strong> {mission.evidenceRequirements}</div>
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            {mission.expectedDurationMinutes && (
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                <Clock size={12} /> {mission.expectedDurationMinutes}m
              </span>
            )}
            {mission.dueDate && (
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                <CalendarClock size={12} /> Due {new Date(mission.dueDate).toLocaleDateString()}
              </span>
            )}
          </div>
        </div>

        {!isCompleted && mission.status !== 'CANCELLED' && (
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 7 }}>
            {mission.status === 'AVAILABLE' && onActivate && (
              <button className="btn btn-sm btn-cyan" onClick={() => onActivate(mission.id)}>
                <Play size={13} /> START QUEST
              </button>
            )}
            {mission.status === 'ACTIVE' && onComplete && (
              <button className="btn btn-sm btn-primary" onClick={() => setShowCompleteModal(true)}>
                <CheckCircle2 size={13} /> CONTINUE QUEST
              </button>
            )}
            {mission.status === 'POSTPONED' && onResume && (
              <button className="btn btn-sm btn-cyan" onClick={() => onResume(mission.id)}>
                <Play size={13} /> RESUME
              </button>
            )}
            <Link to={`/missions/${mission.id}`} className="btn btn-sm">Details</Link>
            {onPostpone && mission.status !== 'POSTPONED' && (
              <button className="btn btn-sm" onClick={() => onPostpone(mission.id)}>PAUSE</button>
            )}
            {onCancel && mission.status !== 'ACTIVE' && mission.status !== 'POSTPONED' && (
              <button className="btn btn-sm btn-danger" onClick={() => onCancel(mission.id)}>
                <XCircle size={13} /> REJECT
              </button>
            )}
          </div>
        )}
      </div>

      {showCompleteModal && (
        <div className="modal-backdrop" onClick={() => setShowCompleteModal(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>
                Verify Quest Completion
              </h3>
              <span className="badge badge-gold">+{mission.xpReward} XP</span>
            </div>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 0 }}>
              <strong>{mission.title}</strong> — Passive watching or planning never earns XP. Provide verifiable proof.
            </p>
            {localError && <div className="alert alert-error">{localError}</div>}
            <form onSubmit={handleCompleteSubmit}>
              <div className="form-field">
                <label>Completion Evidence (links, commits, solved count, notes)</label>
                <textarea className="textarea" value={evidence} onChange={(e) => setEvidence(e.target.value)} required />
              </div>
              <div className="form-field">
                <label>Learning Outcome / Deliverable Summary</label>
                <input className="input" value={learningOutcome} onChange={(e) => setLearningOutcome(e.target.value)} required />
              </div>
              <div className="form-field">
                <label>Actual Minutes Spent</label>
                <input className="input" type="number" min={1} max={600} value={durationMinutes} onChange={(e) => setDurationMinutes(e.target.value)} />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn" onClick={() => setShowCompleteModal(false)}>Close</button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  <ShieldAlert size={14} /> {submitting ? 'Verifying...' : 'Verify & Claim XP'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}
