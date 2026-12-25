import React, { useEffect, useState } from 'react';
import { BookOpen, CheckCircle2, Clock, History, Play, Plus, Settings, Sparkles } from 'lucide-react';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const DEPT_FILTERS = ['ALL', 'TNPSC', 'TNUSRB', 'TRB', 'MRB', 'General'];
const CATEGORY_LABELS = {
  SHORT_NOTIFICATION: 'Short Notification',
  ELIGIBILITY: 'Eligibility Details',
  SYLLABUS: 'Exam Syllabus',
  COMPLETE_NOTIFICATION: 'Complete Notification',
  STUDY_CHAPTER: 'Study Material Chapter',
  TOPIC_NOTES: 'Topic with Notes',
  REVISION: 'Revision Quest',
  EXAM_CHAPTER: 'Exam Prep Chapter',
  COMPREHENSION_QUIZ: 'Comprehension Quiz',
};

const STATUS_BADGE = {
  NOT_STARTED: { label: 'Not Started', cls: '' },
  IN_PROGRESS: { label: 'In Progress', cls: 'badge-cyan' },
  COMPLETED: { label: 'Completed', cls: 'badge-emerald' },
};

export default function ReadingQuestsSection() {
  const { addToast } = useToast();
  const { refreshGameHud, setHudStats, showReward } = useGameUi();

  const [quests, setQuests] = useState([]);
  const [completedCount, setCompletedCount] = useState(0);
  const [readingXpEarned, setReadingXpEarned] = useState(0);
  const [rewardTable, setRewardTable] = useState({});
  const [stats, setStats] = useState(null);
  const [xpHistory, setXpHistory] = useState([]);
  const [filterDept, setFilterDept] = useState('ALL');
  const [expandedId, setExpandedId] = useState(null);
  const [cyanBanner, setCyanBanner] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [showAdminCfg, setShowAdminCfg] = useState(false);
  const [showCustomForm, setShowCustomForm] = useState(false);
  const [customForm, setCustomForm] = useState({
    title: '',
    departmentOrExam: 'TNPSC',
    category: 'SHORT_NOTIFICATION',
    estimatedMinutes: 10,
    readingMaterial: '',
  });
  const [loading, setLoading] = useState(true);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [qRes, hRes] = await Promise.all([
        apiClient.get('/reading-quests'),
        apiClient.get('/reading-quests/xp-history?size=30'),
      ]);
      const data = qRes.data?.data || {};
      setQuests(Array.isArray(data.quests) ? data.quests : []);
      setCompletedCount(data.completedCount || 0);
      setReadingXpEarned(data.readingXpEarned || 0);
      setRewardTable(data.rewardTable || {});
      if (data.stats) {
        setStats(data.stats);
        setHudStats(data.stats);
      }
      setXpHistory(Array.isArray(hRes.data?.data) ? hRes.data.data : []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleStart = async (quest) => {
    setBusyId(quest.id);
    setExpandedId(quest.id);
    try {
      const res = await apiClient.post(`/reading-quests/${quest.id}/start`);
      const updated = res.data?.data;
      if (updated) {
        setQuests((prev) => prev.map((q) => (q.id === updated.id ? updated : q)));
      }
      addToast(`Reading started: "${quest.title}". Mark as Completed after reading to earn +${quest.xpReward} XP.`, 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleComplete = async (quest) => {
    setBusyId(quest.id);
    try {
      const res = await apiClient.post(`/reading-quests/${quest.id}/complete`, {
        note: `Completed reading quest: ${quest.title}`,
      });
      const payload = res.data?.data || {};
      const updated = payload.quest;
      const nextStats = payload.stats;
      const xpAwarded = payload.xpTransaction?.xpAmount || quest.xpReward;
      const leveledUp = Boolean(payload.levelUp);

      // Immediately update local & global HUD state (NO page refresh needed!)
      if (updated) {
        setQuests((prev) => {
          const next = prev.map((q) => (q.id === updated.id ? updated : q));
          setCompletedCount(next.filter((q) => q.status === 'COMPLETED').length);
          setReadingXpEarned(next.filter((q) => q.status === 'COMPLETED').reduce((sum, q) => sum + Number(q.xpReward || 0), 0));
          return next;
        });
      }
      if (nextStats) {
        setStats(nextStats);
        setHudStats(nextStats);
      }

      // Glowing cyan notification banner
      setCyanBanner(`QUEST COMPLETED! +${xpAwarded} XP — ${quest.title}`);
      setTimeout(() => setCyanBanner(null), 5000);

      showReward({
        cyan: true,
        levelUp: leveledUp,
        badge: leveledUp ? `LEVEL UP! REACHED LEVEL ${payload.newLevel}` : `QUEST COMPLETED! +${xpAwarded} XP`,
        title: quest.title,
        subtitle: leveledUp
          ? `Total XP: ${payload.previousTotalXp} → ${payload.newTotalXp} · Ascended to ${nextStats?.rank || 'Higher'} Rank!`
          : `Total XP updated immediately: ${payload.previousTotalXp} → ${payload.newTotalXp}`,
        xp: xpAwarded,
        achievements: payload.newlyUnlockedAchievements || [],
      });

      // Refresh XP History & global HUD in background
      apiClient.get('/reading-quests/xp-history?size=30')
        .then((hRes) => setXpHistory(Array.isArray(hRes.data?.data) ? hRes.data.data : []))
        .catch(() => {});
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleCreateCustom = async (e) => {
    e.preventDefault();
    try {
      await apiClient.post('/reading-quests', {
        ...customForm,
        estimatedMinutes: Number(customForm.estimatedMinutes || 10),
      });
      addToast('Custom reading quest added!', 'success');
      setCustomForm({ title: '', departmentOrExam: 'TNPSC', category: 'SHORT_NOTIFICATION', estimatedMinutes: 10, readingMaterial: '' });
      setShowCustomForm(false);
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleSaveRewards = async (e) => {
    e.preventDefault();
    try {
      const normalized = {};
      Object.entries(rewardTable).forEach(([k, v]) => { normalized[k] = Number(v); });
      const res = await apiClient.put('/reading-quests/rewards', normalized);
      setRewardTable(res.data?.data || normalized);
      addToast('Reading quest reward configuration updated.', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const filtered = filterDept === 'ALL'
    ? quests
    : quests.filter((q) => (q.departmentOrExam || '').toUpperCase() === filterDept.toUpperCase());

  const totalXp = stats?.totalXp ?? 0;
  const level = stats?.level ?? 1;
  const currentLevelXp = stats?.currentLevelXp ?? 0;
  const xpForNext = stats?.xpForNextLevel ?? 500;
  const xpRemaining = Math.max(0, xpForNext - currentLevelXp);
  const progressPct = Math.round(stats?.levelProgressPercentage ?? 0);

  return (
    <div style={{ display: 'grid', gap: 16 }}>
      {/* Glowing Cyan Quest Completed Notification */}
      {cyanBanner && (
        <div
          role="status"
          style={{
            padding: '12px 16px',
            borderRadius: 12,
            border: '1.5px solid #24CEFF',
            background: 'linear-gradient(90deg, rgba(0, 145, 255, 0.28), rgba(0, 29, 66, 0.92))',
            color: 'var(--text-primary)',
            boxShadow: '0 0 24px rgba(36, 206, 255, 0.45)',
            fontFamily: 'var(--font-display)',
            fontWeight: 700,
            fontSize: 15,
            display: 'flex',
            alignItems: 'center',
            gap: 10,
          }}
        >
          <Sparkles size={18} color="#24CEFF" /> {cyanBanner}
        </div>
      )}

      {/* Live Character & Reading Progress HUD */}
      <div className="rpg-card blue-frame">
        <div className="card-header">
          <div>
            <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--holo-highlight)', display: 'flex', alignItems: 'center', gap: 8 }}>
              <BookOpen size={18} color="#24CEFF" /> Government Job Reading Quests
            </h3>
            <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: '4px 0 0' }}>
              Read official notifications, syllabuses, eligibility rules & study chapters. XP is awarded <strong>only</strong> when you explicitly click <strong>Mark as Completed</strong>.
            </p>
          </div>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            <button type="button" className="btn btn-sm btn-cyan" onClick={() => setShowCustomForm(!showCustomForm)}>
              <Plus size={13} /> Custom Quest
            </button>
            <button type="button" className="btn btn-sm" onClick={() => setShowAdminCfg(!showAdminCfg)}>
              <Settings size={13} /> Admin Rewards
            </button>
          </div>
        </div>

        <div className="grid-4" style={{ gap: 10, marginBottom: 12 }}>
          <div className="rpg-card" style={{ padding: 10 }}>
            <div className="stat-label">Completed</div>
            <div className="stat-value mono" style={{ fontSize: 19 }}>{completedCount} / {quests.length}</div>
          </div>
          <div className="rpg-card" style={{ padding: 10 }}>
            <div className="stat-label">Reading XP</div>
            <div className="stat-value mono" style={{ fontSize: 19, color: 'var(--cyan-accent)' }}>+{readingXpEarned} XP</div>
          </div>
          <div className="rpg-card" style={{ padding: 10 }}>
            <div className="stat-label">Total XP / Level</div>
            <div className="stat-value mono" style={{ fontSize: 19, color: '#FFD36A' }}>{totalXp} XP · Lv.{level}</div>
          </div>
          <div className="rpg-card" style={{ padding: 10 }}>
            <div className="stat-label">Next Level In</div>
            <div className="stat-value mono" style={{ fontSize: 19, color: 'var(--text-accent-purple)' }}>{xpRemaining} XP</div>
          </div>
        </div>
        <div className="lq-ref-bar-track" style={{ height: 8 }}>
          <div
            className="lq-ref-bar-fill"
            style={{ width: `${progressPct}%`, background: 'linear-gradient(90deg, #087DFF, #24CEFF)', boxShadow: '0 0 10px rgba(36, 206, 255, 0.6)' }}
          />
        </div>
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11.5, color: 'var(--text-muted)', marginTop: 4 }}>
          <span>Level {level} Progress</span>
          <span className="mono">{currentLevelXp} / {xpForNext} XP ({progressPct}%)</span>
        </div>
      </div>

      {/* Custom Quest Creator */}
      {showCustomForm && (
        <form className="rpg-card" onSubmit={handleCreateCustom}>
          <h4 className="rpg-title" style={{ marginBottom: 10, color: 'var(--cyan-accent)' }}>Add Custom Reading Quest</h4>
          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field"><label>Quest Title</label><input className="input" required minLength={4} value={customForm.title} onChange={(e) => setCustomForm({ ...customForm, title: e.target.value })} placeholder="e.g. Read TNPSC Group II Polity Notes" /></div>
            <div className="form-field">
              <label>Department / Exam</label>
              <select className="input" value={customForm.departmentOrExam} onChange={(e) => setCustomForm({ ...customForm, departmentOrExam: e.target.value })}>
                {['TNPSC', 'TNUSRB', 'TRB', 'MRB', 'General'].map((d) => <option key={d} value={d}>{d}</option>)}
              </select>
            </div>
            <div className="form-field">
              <label>Activity Type (XP Tier)</label>
              <select className="input" value={customForm.category} onChange={(e) => setCustomForm({ ...customForm, category: e.target.value })}>
                {Object.entries(CATEGORY_LABELS).map(([k, lbl]) => (
                  <option key={k} value={k}>{lbl} (+{rewardTable[k] ?? 10} XP)</option>
                ))}
              </select>
            </div>
            <div className="form-field"><label>Est. Minutes</label><input className="input" type="number" min={1} max={240} value={customForm.estimatedMinutes} onChange={(e) => setCustomForm({ ...customForm, estimatedMinutes: e.target.value })} /></div>
          </div>
          <div className="form-field"><label>Reading Material / Checklist</label><textarea className="textarea" rows={2} value={customForm.readingMaterial} onChange={(e) => setCustomForm({ ...customForm, readingMaterial: e.target.value })} placeholder="Outline what to read and summarize..." /></div>
          <button type="submit" className="btn btn-primary btn-sm">Add Reading Quest</button>
        </form>
      )}

      {/* Admin Reward Table Config */}
      {showAdminCfg && (
        <form className="rpg-card arcane-frame" onSubmit={handleSaveRewards}>
          <div className="card-header">
            <h4 className="rpg-title" style={{ color: 'var(--text-accent-purple)' }}>Admin XP Reward Configuration</h4>
            <span className="badge badge-arcane">Admin Role Required</span>
          </div>
          <div className="grid-3" style={{ gap: 10 }}>
            {Object.entries(CATEGORY_LABELS).map(([k, lbl]) => (
              <div className="form-field" key={k}>
                <label>{lbl} (XP)</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={200}
                  value={rewardTable[k] ?? 10}
                  onChange={(e) => setRewardTable({ ...rewardTable, [k]: e.target.value })}
                />
              </div>
            ))}
          </div>
          <button type="submit" className="btn btn-arcane btn-sm">Save Reward Config</button>
        </form>
      )}

      {/* Department Filters */}
      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {DEPT_FILTERS.map((d) => (
          <button
            key={d}
            type="button"
            className={`tab-btn ${filterDept === d ? 'active' : ''}`}
            onClick={() => setFilterDept(d)}
          >
            {d === 'ALL' ? 'All Quests' : d}
          </button>
        ))}
      </div>

      {/* Reading Quests Grid */}
      {loading && quests.length === 0 ? (
        <div className="rpg-card">Loading Government Job Reading Quests...</div>
      ) : (
        <div className="grid-2" style={{ gap: 12 }}>
          {filtered.map((q) => {
            const st = STATUS_BADGE[q.status] || STATUS_BADGE.NOT_STARTED;
            const expanded = expandedId === q.id || q.status === 'IN_PROGRESS';
            const isDone = q.status === 'COMPLETED';
            return (
              <div
                key={q.id}
                className={`rpg-card ${isDone ? 'emerald-frame' : q.status === 'IN_PROGRESS' ? 'blue-frame' : ''}`}
                style={{ display: 'grid', gap: 9, alignContent: 'start' }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start', gap: 8 }}>
                  <div>
                    <strong style={{ fontSize: 14.5, color: 'var(--text-primary)' }}>{q.title}</strong>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 5 }}>
                      <span className="badge badge-arcane">{q.departmentOrExam}</span>
                      <span className={`badge ${st.cls}`}>{st.label}</span>
                      <span className="badge badge-gold">+{q.xpReward} XP</span>
                      <span className="badge"><Clock size={10} /> {q.estimatedMinutes} min</span>
                    </div>
                  </div>
                </div>

                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11.5, color: 'var(--text-muted)', marginBottom: 3 }}>
                    <span>{CATEGORY_LABELS[q.category] || q.category}</span>
                    <span className="mono">{q.progressPercent}%</span>
                  </div>
                  <div className="lq-ref-bar-track" style={{ height: 6 }}>
                    <div
                      className="lq-ref-bar-fill"
                      style={{
                        width: `${q.progressPercent}%`,
                        background: isDone ? '#38E5A9' : 'linear-gradient(90deg, #087DFF, #24CEFF)',
                      }}
                    />
                  </div>
                </div>

                {expanded && (
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', padding: '8px 10px', borderRadius: 8, background: 'rgba(0, 14, 36, 0.72)', border: '1px solid rgba(36, 206, 255, 0.2)' }}>
                    <div><strong>Reading Material:</strong> {q.readingMaterial}</div>
                    {q.officialReferenceNote && (
                      <div style={{ marginTop: 4, fontSize: 11.5, color: 'var(--text-muted)' }}>{q.officialReferenceNote}</div>
                    )}
                  </div>
                )}

                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between' }}>
                  {isDone ? (
                    <span style={{ fontSize: 12, color: '#38E5A9', display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                      <CheckCircle2 size={14} /> Completed {q.completedAt ? new Date(q.completedAt).toLocaleDateString() : ''}
                    </span>
                  ) : (
                    <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                      {q.status === 'NOT_STARTED' && (
                        <button
                          type="button"
                          className="btn btn-sm btn-cyan"
                          disabled={busyId === q.id}
                          onClick={() => handleStart(q)}
                        >
                          <Play size={13} /> Start Reading
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-sm btn-emerald"
                        disabled={busyId === q.id}
                        onClick={() => handleComplete(q)}
                      >
                        <CheckCircle2 size={13} /> Mark as Completed (+{q.xpReward} XP)
                      </button>
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* XP History Section */}
      <div className="rpg-card">
        <div className="card-header">
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', display: 'flex', alignItems: 'center', gap: 8 }}>
            <History size={17} /> XP History Ledger
          </h3>
          <span className="badge badge-cyan">{xpHistory.length} Record(s)</span>
        </div>
        {xpHistory.length === 0 ? (
          <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: 0 }}>
            No XP transactions recorded yet. Complete a Reading Quest or mission to log verified XP.
          </p>
        ) : (
          <div className="table-wrap">
            <table className="rpg-table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Quest Name</th>
                  <th>Category</th>
                  <th>XP Earned</th>
                  <th>Previous Total XP</th>
                  <th>New Total XP</th>
                </tr>
              </thead>
              <tbody>
                {xpHistory.map((row) => (
                  <tr key={row.id || row.transactionUid}>
                    <td className="mono" style={{ whiteSpace: 'nowrap', fontSize: 12 }}>
                      {row.date ? new Date(row.date).toLocaleDateString() : '—'}
                    </td>
                    <td>{row.questName}</td>
                    <td><span className="badge badge-arcane">{row.category}</span></td>
                    <td className="mono" style={{ color: 'var(--cyan-accent)', fontWeight: 700 }}>
                      {row.xpEarned >= 0 ? `+${row.xpEarned}` : row.xpEarned} XP
                    </td>
                    <td className="mono">{row.previousTotalXp ?? '—'}</td>
                    <td className="mono" style={{ color: '#38E5A9', fontWeight: 700 }}>{row.newTotalXp ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
