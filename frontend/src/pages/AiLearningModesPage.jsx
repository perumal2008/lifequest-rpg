import React, { useState } from 'react';
import { BookOpen, Briefcase, Code2, Cpu, Shield, Sparkles } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const MODES = [
  { key: 'ACADEMIC', label: 'Academic Mode', icon: BookOpen, desc: 'Study plans, exam prep, active recall questions, topic revision.' },
  { key: 'PROGRAMMING', label: 'Programming Mode', icon: Code2, desc: 'Hints-first coding challenges, complexity check, debugging & code evaluation.' },
  { key: 'CYBERSECURITY', label: 'Cybersecurity Mode', icon: Shield, desc: 'Networking, Linux, OWASP, crypto & safe controlled defensive labs.' },
  { key: 'AI_ML', label: 'AI/ML Mode', icon: Cpu, desc: 'Python, math, statistics, ML, deep learning, LLMs, RAG & practical builds.' },
  { key: 'CAREER', label: 'Career Mode', icon: Briefcase, desc: 'Resume review, portfolio analysis, technical & HR mock interviews.' },
  { key: 'PERSONAL_GROWTH', label: 'Personal Growth Mode', icon: Sparkles, desc: 'Habits, focus, time management, psychology & financial literacy.' },
];

export default function AiLearningModesPage() {
  const { addToast } = useToast();
  const [activeMode, setActiveMode] = useState('PROGRAMMING');
  const [topic, setTopic] = useState('');
  const [hintsOnly, setHintsOnly] = useState(true);
  const [challengeOutput, setChallengeOutput] = useState('');
  const [submission, setSubmission] = useState('');
  const [evaluationOutput, setEvaluationOutput] = useState('');
  const [loading, setLoading] = useState(false);

  const generateChallenge = async () => {
    setLoading(true);
    try {
      const res = await apiClient.post('/ai/generate-challenge', {
        learningMode: activeMode,
        topic: topic || null,
        difficulty: 'MEDIUM',
        hintsOnly,
      });
      setChallengeOutput(res.data.data.challenge);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  const evaluateSubmission = async (e) => {
    e.preventDefault();
    setLoading(true);
    try {
      const res = await apiClient.post('/ai/evaluate-answer', {
        learningMode: activeMode,
        promptOrProblem: challengeOutput || topic || `${activeMode} practice`,
        userSubmission: submission,
        hintsOnly,
      });
      setEvaluationOutput(res.data.data.evaluation);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  const saveMissionsFromMode = async () => {
    try {
      const res = await apiClient.post('/ai/generate-missions', {
        learningMode: activeMode,
        focusTopic: topic || null,
        count: 2,
        saveToBoard: true,
      });
      addToast(`Created ${res.data.data.savedMissions?.length || 0} mission(s) in Mission Board.`, 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="AI Learning Modes">
      <div className="grid-3" style={{ marginBottom: 18 }}>
        {MODES.map((m) => {
          const Icon = m.icon;
          const active = activeMode === m.key;
          return (
            <button
              key={m.key}
              className={`rpg-card ${active ? 'gold-frame' : ''}`}
              style={{ textAlign: 'left' }}
              onClick={() => setActiveMode(m.key)}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <Icon size={20} color={active ? 'var(--gold-400)' : 'var(--cyan-400)'} />
                {active && <span className="badge badge-gold">Active</span>}
              </div>
              <div style={{ fontWeight: 700, marginBottom: 4 }}>{m.label}</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{m.desc}</div>
            </button>
          );
        })}
      </div>

      <div className="grid-2">
        <div className="rpg-card">
          <h3 style={{ fontSize: 16, marginBottom: 12 }}>Generate Mode Challenge / Lab</h3>
          <div className="form-field">
            <label>Topic / Focus Area</label>
            <input className="input" value={topic} onChange={(e) => setTopic(e.target.value)} placeholder="e.g. Sliding Window, OWASP BOLA, RAG chunking, STAR interview" />
          </div>
          <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13, marginBottom: 12 }}>
            <input type="checkbox" checked={hintsOnly} onChange={(e) => setHintsOnly(e.target.checked)} />
            Hints-first learning (withhold full solution initially)
          </label>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button className="btn btn-primary" disabled={loading} onClick={generateChallenge}>Generate Challenge</button>
            <button className="btn btn-cyan" onClick={saveMissionsFromMode}>Generate 2 Quests to Board</button>
          </div>
          {challengeOutput && (
            <pre style={{ marginTop: 14, padding: 12, borderRadius: 10, background: '#0c111b', whiteSpace: 'pre-wrap', fontSize: 13 }}>
              {challengeOutput}
            </pre>
          )}
        </div>

        <div className="rpg-card">
          <h3 style={{ fontSize: 16, marginBottom: 12 }}>Submit Answer or Code for Review</h3>
          <form onSubmit={evaluateSubmission}>
            <div className="form-field">
              <label>Your Code, Answer, or Notes</label>
              <textarea className="textarea" rows={6} value={submission} onChange={(e) => setSubmission(e.target.value)} required minLength={5} placeholder="Paste your code, explanation, or interview response..." />
            </div>
            <button type="submit" className="btn btn-arcane" disabled={loading}>Evaluate Submission</button>
          </form>
          {evaluationOutput && (
            <pre style={{ marginTop: 14, padding: 12, borderRadius: 10, background: '#0c111b', whiteSpace: 'pre-wrap', fontSize: 13 }}>
              {evaluationOutput}
            </pre>
          )}
        </div>
      </div>
    </AppShell>
  );
}
