import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Compass, Plus, Trash2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const PLAYER_CLASSES = [
  { value: '', label: 'Auto-Recommend from Interests' },
  { value: 'CYBERSECURITY_APPRENTICE', label: 'Cybersecurity Apprentice' },
  { value: 'FULL_STACK_DEVELOPER', label: 'Full-Stack Developer' },
  { value: 'AI_ENGINEER_IN_TRAINING', label: 'AI Engineer in Training' },
  { value: 'SOFTWARE_ENGINEER', label: 'Software Engineer' },
  { value: 'SCHOLAR', label: 'Scholar' },
  { value: 'PRODUCTIVITY_STRATEGIST', label: 'Productivity Strategist' },
  { value: 'BALANCED_SPECIALIST', label: 'Balanced Specialist' },
];

export default function OnboardingPage() {
  const navigate = useNavigate();
  const { markOnboardingComplete } = useAuth();
  const { addToast } = useToast();

  const [form, setForm] = useState({
    education: '',
    institution: '',
    degreeSpecialization: '',
    currentSemester: '',
    academicGoals: '',
    careerGoals: '',
    technicalInterests: '',
    learningGoals: '',
    fitnessGoals: '',
    preferredStudyHours: '',
    availableDailyMinutes: '',
    preferredMissionDifficulty: 'ADAPTIVE',
    primaryClass: '',
    careerSpecialization: '',
  });
  const [claims, setClaims] = useState([]);
  const [claimTitle, setClaimTitle] = useState('');
  const [claimDesc, setClaimDesc] = useState('');
  const [saving, setSaving] = useState(false);

  const splitCsv = (val) => val.split(',').map((s) => s.trim()).filter(Boolean);

  const addClaim = () => {
    const trimmed = claimTitle.trim();
    if (!trimmed) return;
    if (claims.some((c) => c.title.trim().toLowerCase() === trimmed.toLowerCase())) {
      addToast(`"${trimmed}" is already added.`, 'error');
      return;
    }
    setClaims((prev) => [...prev, { title: trimmed, category: 'PAST_ACHIEVEMENT', description: claimDesc.trim() }]);
    setClaimTitle('');
    setClaimDesc('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const fields = [
      ['Academic Goals', form.academicGoals],
      ['Career Goals', form.careerGoals],
      ['Technical Interests', form.technicalInterests],
      ['Learning Goals', form.learningGoals],
      ['Fitness Goals', form.fitnessGoals],
    ];
    for (const [label, val] of fields) {
      const seen = new Set();
      for (const item of splitCsv(val)) {
        const key = item.toLowerCase();
        if (seen.has(key)) {
          addToast(`${label}: "${item}" is already added.`, 'error');
          return;
        }
        seen.add(key);
      }
    }
    setSaving(true);
    try {
      const payload = {
        education: form.education || null,
        institution: form.institution || null,
        degreeSpecialization: form.degreeSpecialization || null,
        currentSemester: form.currentSemester || null,
        academicGoals: splitCsv(form.academicGoals),
        careerGoals: splitCsv(form.careerGoals),
        technicalInterests: splitCsv(form.technicalInterests),
        learningGoals: splitCsv(form.learningGoals),
        fitnessGoals: splitCsv(form.fitnessGoals),
        preferredStudyHours: form.preferredStudyHours || null,
        availableDailyMinutes: form.availableDailyMinutes ? Number(form.availableDailyMinutes) : null,
        preferredMissionDifficulty: form.preferredMissionDifficulty,
        primaryClass: form.primaryClass || null,
        careerSpecialization: form.careerSpecialization || null,
        reportedAchievements: claims,
      };
      await apiClient.post('/player/onboarding', payload);
      markOnboardingComplete();
      addToast('Character initialized honestly. Missing details remain UNKNOWN.', 'success');
      navigate('/dashboard', { replace: true });
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', background: 'linear-gradient(180deg, rgba(3,8,23,0.78), rgba(3,8,23,0.92)), url("/art/hunter-backdrop.jpg") center/cover fixed', padding: '28px 18px 60px' }}>
      <div style={{ maxWidth: 880, margin: '0 auto' }}>
        <div className="rpg-card blue-frame" style={{ background: 'rgba(5, 20, 43, 0.84)', backdropFilter: 'blur(18px)' }}>
          <div className="card-header">
            <div>
              <h1 className="rpg-title" style={{ fontSize: 24, color: '#B8E7FF', display: 'flex', alignItems: 'center', gap: 10 }}>
                <Compass size={22} color="#28C8FF" /> Character Assessment & Onboarding
              </h1>
            <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, margin: '6px 0 0' }}>
              All fields below are optional. Omitted details remain marked <strong>UNKNOWN</strong>. Past achievements added here are stored separately as <strong>USER_REPORTED (0 XP)</strong> until confirmed with evidence.
            </p>
          </div>
          <button type="button" className="btn btn-sm" onClick={() => navigate('/dashboard')}>
            Skip for Now
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="grid-2">
            <div className="form-field">
              <label>Education Level</label>
              <input className="input" value={form.education} onChange={(e) => setForm({ ...form, education: e.target.value })} placeholder="e.g. B.Tech / B.Sc / Self-Taught" />
            </div>
            <div className="form-field">
              <label>College / Institution</label>
              <input className="input" value={form.institution} onChange={(e) => setForm({ ...form, institution: e.target.value })} placeholder="Optional" />
            </div>
            <div className="form-field">
              <label>Degree & Specialization</label>
              <input className="input" value={form.degreeSpecialization} onChange={(e) => setForm({ ...form, degreeSpecialization: e.target.value })} placeholder="e.g. Computer Science & Cybersecurity" />
            </div>
            <div className="form-field">
              <label>Current Semester / Stage</label>
              <input className="input" value={form.currentSemester} onChange={(e) => setForm({ ...form, currentSemester: e.target.value })} placeholder="e.g. Semester 5" />
            </div>
            <div className="form-field">
              <label>Technical Interests (comma-separated)</label>
              <input className="input" value={form.technicalInterests} onChange={(e) => setForm({ ...form, technicalInterests: e.target.value })} placeholder="e.g. Spring Boot, React, Cybersecurity, LLMs" />
            </div>
            <div className="form-field">
              <label>Academic Goals (comma-separated)</label>
              <input className="input" value={form.academicGoals} onChange={(e) => setForm({ ...form, academicGoals: e.target.value })} placeholder="e.g. 9.0 CGPA, Master Algorithms" />
            </div>
            <div className="form-field">
              <label>Career Goals (comma-separated)</label>
              <input className="input" value={form.careerGoals} onChange={(e) => setForm({ ...form, careerGoals: e.target.value })} placeholder="e.g. Software Engineer Internship, Security Analyst" />
            </div>
            <div className="form-field">
              <label>Learning Goals (comma-separated)</label>
              <input className="input" value={form.learningGoals} onChange={(e) => setForm({ ...form, learningGoals: e.target.value })} placeholder="e.g. Docker, RAG pipelines" />
            </div>
            <div className="form-field">
              <label>Fitness Goals (comma-separated)</label>
              <input className="input" value={form.fitnessGoals} onChange={(e) => setForm({ ...form, fitnessGoals: e.target.value })} placeholder="e.g. Strength, Endurance, Mobility" />
            </div>
            <div className="form-field">
              <label>Preferred Study Hours</label>
              <input className="input" value={form.preferredStudyHours} onChange={(e) => setForm({ ...form, preferredStudyHours: e.target.value })} placeholder="e.g. 06:00-08:30, 19:00-21:00" />
            </div>
            <div className="form-field">
              <label>Available Daily Minutes</label>
              <input className="input" type="number" min={10} max={720} value={form.availableDailyMinutes} onChange={(e) => setForm({ ...form, availableDailyMinutes: e.target.value })} placeholder="e.g. 120" />
            </div>
            <div className="form-field">
              <label>Preferred Mission Difficulty</label>
              <select className="select" value={form.preferredMissionDifficulty} onChange={(e) => setForm({ ...form, preferredMissionDifficulty: e.target.value })}>
                <option value="ADAPTIVE">Adaptive</option>
                <option value="EASY">Easy</option>
                <option value="MEDIUM">Medium</option>
                <option value="HARD">Hard</option>
              </select>
            </div>
            <div className="form-field">
              <label>Primary RPG Class</label>
              <select className="select" value={form.primaryClass} onChange={(e) => setForm({ ...form, primaryClass: e.target.value })}>
                {PLAYER_CLASSES.map((c) => (
                  <option key={c.value} value={c.value}>{c.label}</option>
                ))}
              </select>
            </div>
            <div className="form-field">
              <label>Career Specialization</label>
              <input className="input" value={form.careerSpecialization} onChange={(e) => setForm({ ...form, careerSpecialization: e.target.value })} placeholder="e.g. Full-Stack & AppSec" />
            </div>
          </div>

          <div className="rpg-card" style={{ margin: '16px 0', background: '#0c111b' }}>
            <h3 style={{ fontSize: 15, marginBottom: 8 }}>Optional Past Achievements (Stored as User-Reported, 0 XP)</h3>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
              <input className="input" style={{ flex: 2, minWidth: 180 }} value={claimTitle} onChange={(e) => setClaimTitle(e.target.value)} placeholder="Achievement title" />
              <input className="input" style={{ flex: 2, minWidth: 180 }} value={claimDesc} onChange={(e) => setClaimDesc(e.target.value)} placeholder="Brief context" />
              <button type="button" className="btn btn-cyan" onClick={addClaim}><Plus size={14} /> Add</button>
            </div>
            {claims.map((c, idx) => (
              <div key={idx} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '6px 10px', borderRadius: 8, background: 'var(--bg-elevated)', marginBottom: 6 }}>
                <span style={{ fontSize: 13 }}>{c.title} — <span className="badge">USER_REPORTED</span></span>
                <button type="button" className="btn btn-sm btn-danger" onClick={() => setClaims(claims.filter((_, i) => i !== idx))}><Trash2 size={13} /></button>
              </div>
            ))}
          </div>

          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Saving Character...' : 'Initialize Character & Enter Dashboard'}
          </button>
        </form>
        </div>
      </div>
    </div>
  );
}
