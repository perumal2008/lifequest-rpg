import React, { useEffect, useState } from 'react';
import { CheckCircle2, ShieldCheck, User } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function PlayerProfilePage() {
  const { addToast } = useToast();
  const [data, setData] = useState(null);
  const [form, setForm] = useState({});
  const [saving, setSaving] = useState(false);
  const [confirmClaim, setConfirmClaim] = useState(null);
  const [claimEvidence, setClaimEvidence] = useState('');

  const load = async () => {
    try {
      const res = await apiClient.get('/player/profile');
      setData(res.data.data);
      const p = res.data.data.profile;
      setForm({
        playerName: p.playerName || '',
        avatarUrl: p.avatarUrl || '',
        education: p.education || '',
        institution: p.institution || '',
        degreeSpecialization: p.degreeSpecialization || '',
        currentSemester: p.currentSemester || '',
        preferredStudyHours: p.preferredStudyHours || '',
        availableDailyMinutes: p.availableDailyMinutes || '',
        careerSpecialization: p.careerSpecialization || '',
        primaryClass: p.primaryClass || 'BALANCED_SPECIALIST',
        technicalInterests: (p.technicalInterests || []).join(', '),
        academicGoals: (p.academicGoals || []).join(', '),
        careerGoals: (p.careerGoals || []).join(', '),
        learningGoals: (p.learningGoals || []).join(', '),
        fitnessGoals: (p.fitnessGoals || []).join(', '),
      });
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const splitCsv = (s) => (s || '').split(',').map((x) => x.trim()).filter(Boolean);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await apiClient.put('/player/profile', {
        playerName: form.playerName,
        avatarUrl: form.avatarUrl,
        education: form.education,
        institution: form.institution,
        degreeSpecialization: form.degreeSpecialization,
        currentSemester: form.currentSemester,
        preferredStudyHours: form.preferredStudyHours,
        availableDailyMinutes: form.availableDailyMinutes ? Number(form.availableDailyMinutes) : null,
        careerSpecialization: form.careerSpecialization,
        primaryClass: form.primaryClass,
        technicalInterests: splitCsv(form.technicalInterests),
        academicGoals: splitCsv(form.academicGoals),
        careerGoals: splitCsv(form.careerGoals),
        learningGoals: splitCsv(form.learningGoals),
        fitnessGoals: splitCsv(form.fitnessGoals),
      });
      addToast('Player profile updated cleanly.', 'success');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleConfirmClaim = async (e) => {
    e.preventDefault();
    try {
      await apiClient.post(`/player/claims/${confirmClaim.id}/confirm`, { evidence: claimEvidence });
      addToast('Historical claim verified and archived.', 'success');
      setConfirmClaim(null);
      setClaimEvidence('');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const profile = data?.profile;

  return (
    <AppShell title="Player Profile">
      {!profile ? (
        <div className="rpg-card">Loading player profile...</div>
      ) : (
        <div className="grid-2">
          <div className="rpg-card gold-frame">
            <div className="card-header">
              <h2 className="rpg-title" style={{ fontSize: 19, color: 'var(--gold-400)', display: 'flex', alignItems: 'center', gap: 8 }}>
                <User size={19} /> Identity & Preferences
              </h2>
              <span className="badge badge-gold">Lv {profile.level} · {profile.rank}</span>
            </div>

            <form onSubmit={handleSave}>
              <div className="form-field"><label>Player Name</label><input className="input" value={form.playerName} onChange={(e) => setForm({ ...form, playerName: e.target.value })} required /></div>
              <div className="form-field"><label>Avatar Image URL (optional)</label><input className="input" value={form.avatarUrl} onChange={(e) => setForm({ ...form, avatarUrl: e.target.value })} placeholder="https://..." /></div>
              <div className="grid-2">
                <div className="form-field"><label>Education</label><input className="input" value={form.education} onChange={(e) => setForm({ ...form, education: e.target.value })} /></div>
                <div className="form-field"><label>Institution</label><input className="input" value={form.institution} onChange={(e) => setForm({ ...form, institution: e.target.value })} /></div>
                <div className="form-field"><label>Degree & Specialization</label><input className="input" value={form.degreeSpecialization} onChange={(e) => setForm({ ...form, degreeSpecialization: e.target.value })} /></div>
                <div className="form-field"><label>Semester / Stage</label><input className="input" value={form.currentSemester} onChange={(e) => setForm({ ...form, currentSemester: e.target.value })} /></div>
                <div className="form-field">
                  <label>Primary Class</label>
                  <select className="select" value={form.primaryClass} onChange={(e) => setForm({ ...form, primaryClass: e.target.value })}>
                    <option value="CYBERSECURITY_APPRENTICE">Cybersecurity Apprentice</option>
                    <option value="FULL_STACK_DEVELOPER">Full-Stack Developer</option>
                    <option value="AI_ENGINEER_IN_TRAINING">AI Engineer in Training</option>
                    <option value="SOFTWARE_ENGINEER">Software Engineer</option>
                    <option value="SCHOLAR">Scholar</option>
                    <option value="PRODUCTIVITY_STRATEGIST">Productivity Strategist</option>
                    <option value="BALANCED_SPECIALIST">Balanced Specialist</option>
                  </select>
                </div>
                <div className="form-field"><label>Available Daily Minutes</label><input className="input" type="number" min={10} max={720} value={form.availableDailyMinutes} onChange={(e) => setForm({ ...form, availableDailyMinutes: e.target.value })} /></div>
              </div>
              <div className="form-field"><label>Career Specialization</label><input className="input" value={form.careerSpecialization} onChange={(e) => setForm({ ...form, careerSpecialization: e.target.value })} /></div>
              <div className="form-field"><label>Preferred Study Hours</label><input className="input" value={form.preferredStudyHours} onChange={(e) => setForm({ ...form, preferredStudyHours: e.target.value })} /></div>
              <div className="form-field"><label>Technical Interests</label><input className="input" value={form.technicalInterests} onChange={(e) => setForm({ ...form, technicalInterests: e.target.value })} /></div>
              <div className="form-field"><label>Academic Goals</label><input className="input" value={form.academicGoals} onChange={(e) => setForm({ ...form, academicGoals: e.target.value })} /></div>
              <div className="form-field"><label>Career Goals</label><input className="input" value={form.careerGoals} onChange={(e) => setForm({ ...form, careerGoals: e.target.value })} /></div>
              <div className="form-field"><label>Learning Goals</label><input className="input" value={form.learningGoals} onChange={(e) => setForm({ ...form, learningGoals: e.target.value })} /></div>
              <div className="form-field"><label>Fitness Goals</label><input className="input" value={form.fitnessGoals} onChange={(e) => setForm({ ...form, fitnessGoals: e.target.value })} /></div>
              <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Profile'}</button>
            </form>
          </div>

          <div style={{ display: 'grid', gap: 16 }}>
            <div className="rpg-card">
              <h3 style={{ fontSize: 16, marginBottom: 10 }}>Honest Assessment Summary</h3>
              <div className="badge badge-cyan" style={{ marginBottom: 10 }}>{profile.assessmentStatus}</div>
              <div style={{ fontSize: 13.5, marginBottom: 10 }}>
                <strong>Strengths:</strong>
                <ul>{(profile.strengths || []).map((s, i) => <li key={i}>{s}</li>)}</ul>
              </div>
              <div style={{ fontSize: 13.5 }}>
                <strong>Weaknesses / Gaps:</strong>
                <ul>{(profile.weaknesses || []).map((w, i) => <li key={i}>{w}</li>)}</ul>
              </div>
            </div>

            <div className="rpg-card">
              <h3 style={{ fontSize: 16, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
                <ShieldCheck size={18} color="var(--emerald-400)" /> Verified Historical Achievements ({profile.verifiedAchievements?.length || 0})
              </h3>
              {(profile.verifiedAchievements || []).length === 0 ? (
                <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>None confirmed yet.</div>
              ) : (
                profile.verifiedAchievements.map((c) => (
                  <div key={c.id} style={{ padding: 10, borderRadius: 8, background: '#0c111b', marginBottom: 8 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                      <strong>{c.title}</strong>
                      <span className="badge badge-emerald">VERIFIED</span>
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>Evidence: {c.evidence}</div>
                  </div>
                ))
              )}
            </div>

            <div className="rpg-card">
              <h3 style={{ fontSize: 16, marginBottom: 10 }}>User-Reported Claims (Unverified · 0 XP)</h3>
              {(profile.userReportedAchievements || []).length === 0 ? (
                <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>No pending unverified historical claims.</div>
              ) : (
                profile.userReportedAchievements.map((c) => (
                  <div key={c.id} style={{ padding: 10, borderRadius: 8, background: '#0c111b', marginBottom: 8 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                      <div>
                        <strong>{c.title}</strong>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{c.description || 'Pending verification'}</div>
                      </div>
                      <button className="btn btn-sm btn-cyan" onClick={() => setConfirmClaim(c)}>
                        <CheckCircle2 size={13} /> Confirm with Evidence
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {confirmClaim && (
        <div className="modal-backdrop" onClick={() => setConfirmClaim(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ color: 'var(--gold-400)', marginBottom: 8 }}>Verify Historical Claim</h3>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>{confirmClaim.title}</p>
            <form onSubmit={handleConfirmClaim}>
              <div className="form-field">
                <label>Verifiable Evidence (certificate link, repo URL, grade record, project artifact)</label>
                <textarea className="textarea" value={claimEvidence} onChange={(e) => setClaimEvidence(e.target.value)} required minLength={8} />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
                <button type="button" className="btn" onClick={() => setConfirmClaim(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Confirm Verification</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
