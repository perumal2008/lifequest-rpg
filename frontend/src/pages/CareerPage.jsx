import React, { useEffect, useState } from 'react';
import { Briefcase, MessageSquare, Target } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function CareerPage() {
  const { addToast } = useToast();
  const [profile, setProfile] = useState(null);
  const [attributes, setAttributes] = useState([]);
  const [interviewPrompt, setInterviewPrompt] = useState('');
  const [answerDraft, setAnswerDraft] = useState('');
  const [evaluation, setEvaluation] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    Promise.all([apiClient.get('/player/profile'), apiClient.get('/player/attributes')])
      .then(([pRes, aRes]) => {
        setProfile(pRes.data.data.profile);
        setAttributes(aRes.data.data || []);
      })
      .catch((err) => addToast(extractErrorMessage(err), 'error'));
  }, []);

  const careerAttrs = attributes.filter((a) =>
    ['CAREER_READINESS', 'COMMUNICATION', 'PROGRAMMING_SKILLS', 'FULL_STACK_DEVELOPMENT', 'CYBERSECURITY', 'AI_AND_MACHINE_LEARNING'].includes(a.attributeKey)
  );

  const generateMockInterview = async () => {
    setBusy(true);
    try {
      const res = await apiClient.post('/ai/generate-challenge', {
        learningMode: 'CAREER',
        topic: profile?.careerSpecialization !== 'UNKNOWN' ? profile?.careerSpecialization : 'Software Engineering & Technical Interview',
        difficulty: 'MEDIUM',
        hintsOnly: false,
      });
      setInterviewPrompt(res.data.data.challenge);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const evaluateInterview = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await apiClient.post('/ai/evaluate-answer', {
        learningMode: 'CAREER',
        promptOrProblem: interviewPrompt || 'Technical and HR Mock Interview',
        userSubmission: answerDraft,
        hintsOnly: false,
      });
      setEvaluation(res.data.data.evaluation);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <AppShell title="Career Development Forge">
      <div className="grid-2" style={{ marginBottom: 18 }}>
        <div className="rpg-card gold-frame">
          <h3 style={{ fontSize: 16, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Briefcase size={18} color="var(--gold-400)" /> Placement & Career Target
          </h3>
          <div style={{ fontSize: 13.5, display: 'grid', gap: 6 }}>
            <div><strong>Class:</strong> {profile?.primaryClass}</div>
            <div><strong>Career Specialization:</strong> {profile?.careerSpecialization || 'UNKNOWN'}</div>
            <div><strong>Career Goals:</strong> {profile?.careerGoals?.length ? profile.careerGoals.join(', ') : 'UNKNOWN — set in Profile'}</div>
          </div>
          <div style={{ marginTop: 14, display: 'flex', gap: 8 }}>
            <button
              className="btn btn-primary btn-sm"
              onClick={async () => {
                try {
                  await apiClient.post('/ai/generate-missions', { learningMode: 'CAREER', count: 2, saveToBoard: true });
                  addToast('Added 2 Career Readiness quests to Mission Board.', 'success');
                } catch (err) {
                  addToast(extractErrorMessage(err), 'error');
                }
              }}
            >
              <Target size={14} /> Generate Career Quests
            </button>
          </div>
        </div>

        <div className="rpg-card">
          <h3 style={{ fontSize: 16, marginBottom: 10 }}>Verified Career-Critical Attributes</h3>
          <div style={{ display: 'grid', gap: 8 }}>
            {careerAttrs.map((a) => (
              <div key={a.attributeKey}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5 }}>
                  <span>{a.displayName}</span>
                  <span className="mono">{a.currentScore === null ? 'UNKNOWN' : `${a.currentScore}/100`}</span>
                </div>
                <div className="xp-bar-track" style={{ height: 6, marginTop: 4 }}>
                  <div className="xp-bar-fill" style={{ width: `${a.currentScore ?? 0}%` }} />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="rpg-card arcane-frame">
        <div className="card-header">
          <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
            <MessageSquare size={18} color="var(--cyan-400)" /> Mock Interview & Portfolio Simulator
          </h3>
          <button className="btn btn-sm btn-cyan" disabled={busy} onClick={generateMockInterview}>
            Start Mock Interview
          </button>
        </div>
        {interviewPrompt && (
          <pre style={{ padding: 12, borderRadius: 10, background: '#0c111b', whiteSpace: 'pre-wrap', fontSize: 13 }}>
            {interviewPrompt}
          </pre>
        )}
        <form onSubmit={evaluateInterview} style={{ marginTop: 12 }}>
          <div className="form-field">
            <label>Your Structured Answer (STAR / Technical Explanation)</label>
            <textarea className="textarea" rows={4} value={answerDraft} onChange={(e) => setAnswerDraft(e.target.value)} required minLength={5} />
          </div>
          <button type="submit" className="btn btn-arcane" disabled={busy}>Critique Response</button>
        </form>
        {evaluation && (
          <pre style={{ marginTop: 12, padding: 12, borderRadius: 10, background: '#0c111b', whiteSpace: 'pre-wrap', fontSize: 13 }}>
            {evaluation}
          </pre>
        )}
      </div>
    </AppShell>
  );
}
