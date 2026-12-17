import React, { useEffect, useState } from 'react';
import { ShieldCheck, Sliders, Sparkles } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function AttributesPage() {
  const { addToast } = useToast();
  const [attributes, setAttributes] = useState([]);
  const [selected, setSelected] = useState(null);
  const [score, setScore] = useState(50);
  const [method, setMethod] = useState('PRACTICAL_CHALLENGE');
  const [evidence, setEvidence] = useState('');
  const [reason, setReason] = useState('');
  const [approveEvidence, setApproveEvidence] = useState('');

  const load = async () => {
    try {
      const res = await apiClient.get('/player/attributes');
      setAttributes(res.data.data || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const submitAssessment = async (e) => {
    e.preventDefault();
    try {
      await apiClient.post(`/player/attributes/${selected.attributeKey}/assess`, {
        score: Number(score),
        assessmentMethod: method,
        evidence,
        reason,
      });
      addToast(`${selected.displayName} calibrated with verified evidence.`, 'success');
      setSelected(null);
      setEvidence('');
      setReason('');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const approveAiRec = async (attr) => {
    if (!approveEvidence || approveEvidence.trim().length < 8) {
      addToast('Evidence (8+ chars) is required to approve an AI recommendation.', 'error');
      return;
    }
    try {
      await apiClient.post(`/player/attributes/${attr.attributeKey}/approve-ai`, { evidence: approveEvidence });
      addToast(`Approved AI rating for ${attr.displayName}.`, 'success');
      setApproveEvidence('');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="Character Attributes (18 Core Stats)">
      <div className="alert alert-info">
        Anti-Inflation Rule: XP never automatically increases attribute ratings. Attributes start as <strong>UNKNOWN</strong> and only update after concrete assessment or project evidence.
      </div>

      <div className="grid-3">
        {attributes.map((attr) => (
          <div key={attr.attributeKey} className="rpg-card">
            <div className="card-header">
              <strong style={{ fontSize: 15 }}>{attr.displayName}</strong>
              <span className={`badge ${attr.status === 'VERIFIED' ? 'badge-emerald' : attr.status === 'ESTIMATED' ? 'badge-cyan' : ''}`}>
                {attr.status}
              </span>
            </div>

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', marginBottom: 8 }}>
              <span className="stat-value mono" style={{ fontSize: 24, color: attr.currentScore === null ? 'var(--text-muted)' : 'var(--gold-400)' }}>
                {attr.currentScore === null ? 'UNKNOWN' : `${attr.currentScore}/100`}
              </span>
              {attr.previousScore !== null && (
                <span className="mono" style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  Prev: {attr.previousScore}
                </span>
              )}
            </div>

            <div className="xp-bar-track" style={{ marginBottom: 12 }}>
              <div className="xp-bar-fill" style={{ width: `${attr.currentScore ?? 0}%` }} />
            </div>

            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', display: 'grid', gap: 4, marginBottom: 12 }}>
              <div><strong>Weakness:</strong> {attr.currentWeakness}</div>
              <div><strong>Next Milestone:</strong> {attr.nextMilestone}</div>
              <div><strong>Method:</strong> {attr.assessmentMethod}</div>
              {attr.evidence?.length > 0 && (
                <div><strong>Latest Evidence:</strong> {attr.evidence[attr.evidence.length - 1]}</div>
              )}
            </div>

            {attr.pendingAiRecommendation && (
              <div className="alert alert-warning" style={{ marginBottom: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 600 }}>
                  <Sparkles size={14} /> AI Suggested: {attr.pendingAiRecommendation.recommendedScore}/100
                </div>
                <div style={{ fontSize: 12 }}>{attr.pendingAiRecommendation.reason}</div>
                <input
                  className="input"
                  style={{ marginTop: 8 }}
                  placeholder="Enter evidence to approve..."
                  value={approveEvidence}
                  onChange={(e) => setApproveEvidence(e.target.value)}
                />
                <button className="btn btn-sm btn-primary" style={{ marginTop: 6 }} onClick={() => approveAiRec(attr)}>
                  Approve with Evidence
                </button>
              </div>
            )}

            <button
              className="btn btn-sm btn-cyan"
              onClick={() => {
                setSelected(attr);
                setScore(attr.currentScore ?? 50);
              }}
            >
              <Sliders size={14} /> Assess with Evidence
            </button>
          </div>
        ))}
      </div>

      {selected && (
        <div className="modal-backdrop" onClick={() => setSelected(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>
                Assess {selected.displayName}
              </h3>
              <button className="btn btn-sm" onClick={() => setSelected(null)}>Close</button>
            </div>
            <form onSubmit={submitAssessment}>
              <div className="form-field">
                <label>New Rating (0–100)</label>
                <input className="input" type="number" min={0} max={100} value={score} onChange={(e) => setScore(e.target.value)} required />
              </div>
              <div className="form-field">
                <label>Assessment Method</label>
                <select className="select" value={method} onChange={(e) => setMethod(e.target.value)}>
                  <option value="PRACTICAL_CHALLENGE">Practical Challenge</option>
                  <option value="PROJECT_EVIDENCE">Completed Project Evidence</option>
                  <option value="ACADEMIC_EXAM">Exam / Assignment Result</option>
                  <option value="ESTIMATED">Initial Honest Estimate</option>
                </select>
              </div>
              <div className="form-field">
                <label>Supporting Evidence (min 8 chars)</label>
                <textarea className="textarea" value={evidence} onChange={(e) => setEvidence(e.target.value)} required minLength={8} placeholder="Describe test score, repository deliverable, or verified performance..." />
              </div>
              <div className="form-field">
                <label>Reason / Reflection</label>
                <input className="input" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Optional summary" />
              </div>
              <button type="submit" className="btn btn-primary">
                <ShieldCheck size={15} /> Save Verified Rating
              </button>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
