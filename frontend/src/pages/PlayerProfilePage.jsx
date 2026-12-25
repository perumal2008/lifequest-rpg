import React, { useEffect, useState } from 'react';
import { Award, CheckCircle2, ChevronDown, ChevronUp, GitBranch, History, ShieldCheck, Sliders, User } from 'lucide-react';
import { Link } from 'react-router-dom';
import AchievementBadge from '../components/AchievementBadge';
import AppShell from '../components/AppShell';
import AttributeBar from '../components/AttributeBar';
import CharacterStage3DWrapper from '../components/3d/CharacterStage3DWrapper';
import LevelBadge from '../components/LevelBadge';
import XPProgressBar from '../components/XPProgressBar';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function PlayerProfilePage() {
  const { addToast } = useToast();
  const { refreshGameHud, characterGender, setCharacterGender, performanceMode, reducedMotion, characterAction } = useGameUi();
  const [tab, setTab] = useState('OVERVIEW');
  const [data, setData] = useState(null);
  const [attributes, setAttributes] = useState([]);
  const [skills, setSkills] = useState([]);
  const [achievements, setAchievements] = useState([]);
  const [xpHistory, setXpHistory] = useState([]);
  const [selectedAttr, setSelectedAttr] = useState(null);
  const [expandedGroup, setExpandedGroup] = useState('Technical & Academic');

  const [form, setForm] = useState({});
  const [saving, setSaving] = useState(false);
  const [confirmClaim, setConfirmClaim] = useState(null);
  const [claimEvidence, setClaimEvidence] = useState('');

  const load = async () => {
    try {
      const [pRes, aRes, sRes, achRes, xRes] = await Promise.all([
        apiClient.get('/player/profile'),
        apiClient.get('/player/attributes'),
        apiClient.get('/skills'),
        apiClient.get('/achievements'),
        apiClient.get('/xp/history?size=25'),
      ]);
      setData(pRes.data.data);
      setAttributes(aRes.data.data || []);
      setSkills(sRes.data.data || []);
      setAchievements(achRes.data.data || []);
      setXpHistory(xRes.data.data.content || []);

      const p = pRes.data.data.profile;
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

  const findDuplicateInCsv = (label, raw) => {
    const items = splitCsv(raw);
    const seen = new Set();
    for (const item of items) {
      const key = item.toLowerCase();
      if (seen.has(key)) return { label, item };
      seen.add(key);
    }
    return null;
  };

  const handleSave = async (e) => {
    e.preventDefault();
    const fields = [
      ['Technical Interests', form.technicalInterests],
      ['Academic Goals', form.academicGoals],
      ['Career Goals', form.careerGoals],
      ['Learning Goals', form.learningGoals],
      ['Fitness Goals', form.fitnessGoals],
    ];
    for (const [label, val] of fields) {
      const dup = findDuplicateInCsv(label, val);
      if (dup) {
        addToast(`${dup.label}: "${dup.item}" is already added.`, 'error');
        return;
      }
    }
    setSaving(true);
    try {
      await apiClient.put('/player/profile', {
        ...form,
        availableDailyMinutes: form.availableDailyMinutes ? Number(form.availableDailyMinutes) : null,
        technicalInterests: splitCsv(form.technicalInterests),
        academicGoals: splitCsv(form.academicGoals),
        careerGoals: splitCsv(form.careerGoals),
        learningGoals: splitCsv(form.learningGoals),
        fitnessGoals: splitCsv(form.fitnessGoals),
      });
      addToast('Character sheet updated.', 'success');
      await load();
      refreshGameHud();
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
      addToast('Historical claim verified with proof.', 'success');
      setConfirmClaim(null);
      setClaimEvidence('');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const profile = data?.profile;
  const unlockedSkills = skills.filter((s) => s.status === 'UNLOCKED');
  const unlockedAchievements = achievements.filter((a) => a.unlocked);

  const attrGroups = {
    'Technical & Academic': attributes.filter((a) => ['ACADEMIC_INTELLIGENCE', 'PROGRAMMING_SKILLS', 'PROBLEM_SOLVING', 'CYBERSECURITY', 'AI_AND_MACHINE_LEARNING', 'FULL_STACK_DEVELOPMENT'].includes(a.attributeKey)),
    'Cognitive & Execution': attributes.filter((a) => ['COMMUNICATION', 'CREATIVITY', 'CRITICAL_THINKING', 'CONSISTENCY', 'DISCIPLINE', 'CONCENTRATION'].includes(a.attributeKey)),
    'Life, Fitness & Career': attributes.filter((a) => ['TIME_MANAGEMENT', 'FINANCIAL_KNOWLEDGE', 'GENERAL_KNOWLEDGE', 'PHYSICAL_FITNESS', 'EMOTIONAL_INTELLIGENCE', 'CAREER_READINESS'].includes(a.attributeKey)),
  };

  return (
    <AppShell title="Character Status Screen" hideRightPanel>
      {!profile ? (
        <div className="rpg-card">Loading RPG character status...</div>
      ) : (
        <div className="grid-profile-split">
          {/* LEFT: Full 3D MMORPG Character Identity Pedestal */}
          <div style={{ display: 'grid', gap: 14, alignContent: 'start' }}>
            <div className="mmorpg-lobby-stage" style={{ textAlign: 'center', padding: 18 }}>
              <div className="mmorpg-stage-viewport" style={{ marginBottom: 14 }}>
                <CharacterStage3DWrapper
                  gender={characterGender}
                  playerName={profile.playerName}
                  playerClass={profile.primaryClass}
                  level={profile.level}
                  action={characterAction}
                  performanceMode={performanceMode}
                  reducedMotion={reducedMotion}
                  height={310}
                />
                <div className="mmorpg-stage-hint">Drag to rotate · Scroll to zoom</div>
              </div>
              <div className="mmorpg-char-switch" style={{ marginBottom: 12 }}>
                <button
                  type="button"
                  className={characterGender === 'male' ? 'active' : ''}
                  onClick={() => setCharacterGender('male', true)}
                >
                  Male · Vanguard
                </button>
                <button
                  type="button"
                  className={characterGender === 'female' ? 'active' : ''}
                  onClick={() => setCharacterGender('female', true)}
                >
                  Female · Valkyrie
                </button>
              </div>
              <h2 className="rpg-title" style={{ fontSize: 22, color: 'var(--gold-bright)', marginBottom: 6 }}>
                {profile.playerName}
              </h2>
              <div style={{ display: 'flex', justifyContent: 'center', gap: 6, flexWrap: 'wrap', marginBottom: 10 }}>
                <LevelBadge level={profile.level} rank={profile.rank} />
                <span className="badge badge-arcane">{data.primaryClassDisplay}</span>
              </div>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginBottom: 14 }}>
                Title: <strong>{unlockedAchievements[0]?.name || 'Initiate Adventurer'}</strong>
              </div>
              <XPProgressBar
                current={profile.currentLevelXp}
                max={profile.xpForNextLevel}
                percentage={data.levelProgressPercentage}
                label={`Total ${profile.totalXp} XP`}
              />
              <div className="grid-2" style={{ gridTemplateColumns: '1fr 1fr', gap: 8, marginTop: 14 }}>
                <div className="rpg-card" style={{ padding: 10 }}>
                  <div className="stat-label">Skills</div>
                  <div className="stat-value mono" style={{ fontSize: 18 }}>{unlockedSkills.length}</div>
                </div>
                <div className="rpg-card" style={{ padding: 10 }}>
                  <div className="stat-label">Badges</div>
                  <div className="stat-value mono" style={{ fontSize: 18 }}>{unlockedAchievements.length}</div>
                </div>
              </div>
              <div style={{ marginTop: 12, display: 'flex', flexWrap: 'wrap', gap: 6, justifyContent: 'center' }}>
                <Link to="/inventory" className="btn btn-sm btn-cyan">Equipment & Vault</Link>
                <Link to="/privacy" className="btn btn-sm">Data Export</Link>
              </div>
            </div>
          </div>

          {/* RIGHT: 5 Character Status Tabs */}
          <div style={{ display: 'grid', gap: 14, alignContent: 'start' }}>
            <div className="tabs">
              {[
                ['OVERVIEW', '1. Overview', User],
                ['ATTRIBUTES', `2. Attributes (${attributes.length || 37})`, Sliders],
                ['SKILLS', '3. Skills', GitBranch],
                ['ACHIEVEMENTS', '4. Achievements', Award],
                ['HISTORY', '5. Progress History', History],
              ].map(([key, label, Icon]) => (
                <button key={key} className={`tab-btn ${tab === key ? 'active' : ''}`} onClick={() => setTab(key)}>
                  <Icon size={13} style={{ marginRight: 5 }} />{label}
                </button>
              ))}
            </div>

            {tab === 'OVERVIEW' && (
              <div style={{ display: 'grid', gap: 16 }}>
                <div className="rpg-card">
                  <h3 style={{ fontSize: 16, marginBottom: 12 }}>Character Profile & Specialization</h3>
                  <form onSubmit={handleSave}>
                    <div className="grid-2">
                      <div className="form-field"><label>Player Name</label><input className="input" value={form.playerName} onChange={(e) => setForm({ ...form, playerName: e.target.value })} required /></div>
                      <div className="form-field">
                        <label>Primary RPG Class</label>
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
                      <div className="form-field"><label>Education</label><input className="input" value={form.education} onChange={(e) => setForm({ ...form, education: e.target.value })} /></div>
                      <div className="form-field"><label>Institution</label><input className="input" value={form.institution} onChange={(e) => setForm({ ...form, institution: e.target.value })} /></div>
                      <div className="form-field"><label>Degree & Specialization</label><input className="input" value={form.degreeSpecialization} onChange={(e) => setForm({ ...form, degreeSpecialization: e.target.value })} /></div>
                      <div className="form-field"><label>Career Specialization</label><input className="input" value={form.careerSpecialization} onChange={(e) => setForm({ ...form, careerSpecialization: e.target.value })} /></div>
                      <div className="form-field"><label>Available Daily Minutes</label><input className="input" type="number" min={10} max={720} value={form.availableDailyMinutes} onChange={(e) => setForm({ ...form, availableDailyMinutes: e.target.value })} /></div>
                      <div className="form-field"><label>Preferred Study Hours</label><input className="input" value={form.preferredStudyHours} onChange={(e) => setForm({ ...form, preferredStudyHours: e.target.value })} /></div>
                    </div>
                    <div className="form-field"><label>Technical Interests</label><input className="input" value={form.technicalInterests} onChange={(e) => setForm({ ...form, technicalInterests: e.target.value })} /></div>
                    <div className="form-field"><label>Academic Goals</label><input className="input" value={form.academicGoals} onChange={(e) => setForm({ ...form, academicGoals: e.target.value })} /></div>
                    <div className="form-field"><label>Career Goals</label><input className="input" value={form.careerGoals} onChange={(e) => setForm({ ...form, careerGoals: e.target.value })} /></div>
                    <div className="form-field"><label>Fitness Goals</label><input className="input" value={form.fitnessGoals} onChange={(e) => setForm({ ...form, fitnessGoals: e.target.value })} /></div>
                    <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Character Profile'}</button>
                  </form>
                </div>

                {/* Historical Claims Verification */}
                <div className="rpg-card">
                  <h3 style={{ fontSize: 16, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
                    <ShieldCheck size={17} color="var(--emerald)" /> Historical Claims ({profile.verifiedAchievements?.length || 0} Verified · {profile.userReportedAchievements?.length || 0} Pending)
                  </h3>
                  {(profile.userReportedAchievements || []).map((c) => (
                    <div key={c.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, padding: 10, borderRadius: 8, background: 'var(--glass-secondary)', marginBottom: 8 }}>
                      <div>
                        <strong>{c.title}</strong>
                        <div className="badge" style={{ marginLeft: 8 }}>USER_REPORTED (0 XP)</div>
                      </div>
                      <button className="btn btn-sm btn-cyan" onClick={() => setConfirmClaim(c)}>
                        <CheckCircle2 size={13} /> Verify
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tab === 'ATTRIBUTES' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div className="card-header">
                  <span style={{ fontSize: 13, color: 'var(--text-secondary)' }}>Click any attribute to inspect evidence, weakness & next milestone.</span>
                  <Link to="/attributes" className="btn btn-sm btn-primary">Assess Attributes</Link>
                </div>
                {Object.entries(attrGroups).map(([groupName, list]) => {
                  const open = expandedGroup === groupName;
                  return (
                    <div key={groupName} className="rpg-card" style={{ padding: 14 }}>
                      <button
                        type="button"
                        onClick={() => setExpandedGroup(open ? '' : groupName)}
                        style={{ width: '100%', display: 'flex', justifyContent: 'space-between', alignItems: 'center', background: 'transparent', border: 'none', padding: 0, fontSize: 15, fontWeight: 700 }}
                      >
                        <span>{groupName} ({list.filter((a) => a.currentScore !== null).length}/{list.length})</span>
                        {open ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                      </button>
                      {open && (
                        <div className="grid-2" style={{ marginTop: 12, gap: 8 }}>
                          {list.map((attr) => (
                            <AttributeBar key={attr.attributeKey} attribute={attr} onSelect={setSelectedAttr} compact={false} />
                          ))}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}

            {tab === 'SKILLS' && (
              <div className="rpg-card">
                <div className="card-header">
                  <h3 style={{ fontSize: 16 }}>Unlocked Skills ({unlockedSkills.length}/{skills.length})</h3>
                  <Link to="/skills" className="btn btn-sm btn-primary">Open Skill Tree</Link>
                </div>
                {unlockedSkills.length === 0 ? (
                  <div style={{ color: 'var(--text-muted)', fontSize: 13 }}>No skills unlocked yet. Visit Skill Tree to submit practical evidence.</div>
                ) : (
                  <div className="grid-2">
                    {unlockedSkills.map((s) => (
                      <div key={s.code} className="rpg-card emerald-frame" style={{ padding: 12 }}>
                        <strong>{s.name}</strong>
                        <div className="badge badge-emerald" style={{ marginLeft: 8 }}>{s.treeDisplayName}</div>
                        <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>Evidence: {s.completionEvidence}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {tab === 'ACHIEVEMENTS' && (
              <div className="grid-2">
                {achievements.map((a) => <AchievementBadge key={a.code} achievement={a} />)}
              </div>
            )}

            {tab === 'HISTORY' && (
              <div className="rpg-card">
                <h3 style={{ fontSize: 16, marginBottom: 12 }}>Verified Progression Ledger</h3>
                <div className="table-wrap">
                  <table className="rpg-table">
                    <thead><tr><th>Date</th><th>Category</th><th>XP</th><th>Evidence</th></tr></thead>
                    <tbody>
                      {xpHistory.length === 0 ? (
                        <tr><td colSpan="4" style={{ color: 'var(--text-muted)' }}>No verified XP history yet.</td></tr>
                      ) : xpHistory.map((tx) => (
                        <tr key={tx.id}>
                          <td className="mono">{new Date(tx.completionTimestamp).toLocaleString()}</td>
                          <td><span className="badge">{tx.activityCategory}</span></td>
                          <td className="mono" style={{ color: 'var(--emerald)' }}>+{tx.xpAmount}</td>
                          <td>{tx.completionEvidence}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {selectedAttr && (
        <div className="modal-backdrop" onClick={() => setSelectedAttr(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>{selectedAttr.displayName}</h3>
              <button className="btn btn-sm" onClick={() => setSelectedAttr(null)}>Close</button>
            </div>
            <div className="stat-value mono" style={{ marginBottom: 8 }}>
              {selectedAttr.currentScore === null ? 'UNKNOWN' : `${selectedAttr.currentScore}/100`}
            </div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', display: 'grid', gap: 6 }}>
              <div><strong>Evidence:</strong> {selectedAttr.evidence?.length ? selectedAttr.evidence.join(' | ') : 'None yet'}</div>
              <div><strong>Weakness:</strong> {selectedAttr.currentWeakness}</div>
              <div><strong>Next Milestone:</strong> {selectedAttr.nextMilestone}</div>
            </div>
          </div>
        </div>
      )}

      {confirmClaim && (
        <div className="modal-backdrop" onClick={() => setConfirmClaim(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ color: 'var(--gold-bright)', marginBottom: 8 }}>Verify Claim</h3>
            <p style={{ fontSize: 13 }}>{confirmClaim.title}</p>
            <form onSubmit={handleConfirmClaim}>
              <div className="form-field">
                <label>Verifiable Evidence (min 8 chars)</label>
                <textarea className="textarea" value={claimEvidence} onChange={(e) => setClaimEvidence(e.target.value)} required minLength={8} />
              </div>
              <button type="submit" className="btn btn-primary">Confirm Verification</button>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
