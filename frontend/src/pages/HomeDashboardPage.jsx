import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Award, Bot, Compass, Flame, Plus, Sparkles, Swords, Target } from 'lucide-react';
import AppShell from '../components/AppShell';
import BossBattleCard from '../components/BossBattleCard';
import CharacterStatusCard from '../components/CharacterStatusCard';
import DailyProgressWidget from '../components/DailyProgressWidget';
import MissionCard from '../components/MissionCard';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { triggerInstantDeviceNotification } from '../services/notifications';
import { enqueueOfflineAction } from '../services/offlineQueue';
import { storage } from '../services/storage';

const LONG_TERM_ARCHETYPES = [
  { title: 'Academic Excellence', category: 'STUDY', desc: 'Maintain top GPA mastery with active recall & verified exam prep.' },
  { title: 'Full-Stack Developer', category: 'PROJECT', desc: 'Architect and deploy tested full-stack applications end-to-end.' },
  { title: 'Cybersecurity Specialist', category: 'CYBERSECURITY', desc: 'Master defensive security, OWASP mitigation, and authorized CTF labs.' },
  { title: 'AI Engineer', category: 'PROJECT', desc: 'Build reproducible ML pipelines, RAG systems, and LLM integrations.' },
  { title: 'Career Launch', category: 'CAREER', desc: 'Complete mock interviews, portfolio milestones, and placement readiness.' },
  { title: 'Financial Independence', category: 'STUDY', desc: 'Track budgets, build emergency runway, and master investing fundamentals.' },
];

export default function HomeDashboardPage() {
  const navigate = useNavigate();
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();

  const [stats, setStats] = useState(null);
  const [profileView, setProfileView] = useState(null);
  const [missions, setMissions] = useState([]);
  const [achievements, setAchievements] = useState([]);
  const [xpHistory, setXpHistory] = useState([]);
  const [dailyReportModal, setDailyReportModal] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const loadDashboard = async () => {
    setLoading(true);
    try {
      const [sRes, pRes, mRes, achRes, xpRes] = await Promise.all([
        apiClient.get('/player/stats'),
        apiClient.get('/player/profile'),
        apiClient.get('/missions?size=40'),
        apiClient.get('/achievements'),
        apiClient.get('/xp/history?size=8'),
      ]);
      const payload = {
        stats: sRes.data.data,
        profileView: pRes.data.data,
        missions: mRes.data.data.content || [],
        achievements: achRes.data.data || [],
        xpHistory: xpRes.data.data.content || [],
      };
      setStats(payload.stats);
      setProfileView(payload.profileView);
      setMissions(payload.missions);
      setAchievements(payload.achievements);
      setXpHistory(payload.xpHistory);
      await storage.setJson('cached_dashboard', payload);
      refreshGameHud();
    } catch (err) {
      const cached = await storage.getJson('cached_dashboard', null);
      if (cached) {
        setStats(cached.stats);
        setProfileView(cached.profileView);
        setMissions(cached.missions || []);
        setAchievements(cached.achievements || []);
        setXpHistory(cached.xpHistory || []);
      } else {
        addToast(extractErrorMessage(err), 'error');
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const handleStartDay = async () => {
    setBusy(true);
    try {
      await apiClient.post('/reports/day/start');
      addToast('START DAY calibrated today’s daily quests.', 'success');
      await loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleEndDay = async () => {
    setBusy(true);
    try {
      const res = await apiClient.post('/reports/day/end', {});
      setDailyReportModal(res.data.data);
      await loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleActivate = async (missionId) => {
    try {
      await apiClient.post(`/missions/${missionId}/activate`);
      addToast('Quest accepted and active!', 'info');
      loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleComplete = async (missionId, body) => {
    if (!isOnline) {
      await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId, ...body });
      await refreshQueueCount();
      addToast('Offline: completion queued with idempotency ID. XP awards after backend verification.', 'info');
      return;
    }
    const prevLevel = stats?.level || 1;
    const res = await apiClient.post(`/missions/${missionId}/complete`, body);
    const tx = res.data.data?.xpTransaction;
    const unlockedAch = res.data.data?.newlyUnlockedAchievements || [];
    await loadDashboard();
    const sRes = await apiClient.get('/player/stats');
    const leveledUp = sRes.data.data.level > prevLevel;

    showReward({
      badge: leveledUp ? 'LEVEL UP ASCENSION' : 'QUEST COMPLETED',
      title: leveledUp ? `Reached Level ${sRes.data.data.level}!` : (res.data.data?.mission?.title || 'Verified Completion'),
      subtitle: leveledUp
        ? `You ascended to ${sRes.data.data.rank} rank through genuine verified effort.`
        : 'Recorded permanently in your immutable XP ledger.',
      xp: tx?.xpAmount || 0,
      levelUp: leveledUp,
      achievements: unlockedAch,
    });

    if (leveledUp) {
      triggerInstantDeviceNotification('LIFEQUEST Level Up!', `Reached Level ${sRes.data.data.level} (${sRes.data.data.rank})`);
    }
  };

  const handleSummonBoss = async () => {
    try {
      await apiClient.post('/ai/chat', { message: 'BOSS BATTLE', learningMode: 'GENERAL_GM' });
      addToast('Boss Battle summoned to your Arena!', 'success');
      loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const createMainQuest = async (template) => {
    try {
      await apiClient.post('/missions', {
        title: `Main Quest: ${template.title}`,
        category: 'MAIN',
        description: template.desc,
        difficulty: 'HARD',
        objective: `Achieve verified milestone mastery in ${template.title}`,
        activityCategory: template.category,
        expectedDurationMinutes: 120,
        completionCriteria: 'Verifiable project, assessment, or milestone artifact',
        evidenceRequirements: 'Link, summary, or verified benchmark proof',
      });
      addToast(`Added Main Quest: ${template.title}`, 'success');
      loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const dailyQuests = missions.filter((m) => m.category === 'DAILY' && m.status !== 'CANCELLED');
  const activeOrPending = missions.filter((m) => (m.status === 'ACTIVE' || m.status === 'AVAILABLE')).slice(0, 4);
  const dailyDoneCount = dailyQuests.filter((m) => m.status === 'COMPLETED').length;
  const mainQuests = missions.filter((m) => m.category === 'MAIN' && m.status !== 'CANCELLED');
  const bossBattle = missions.find((m) => m.category === 'BOSS_BATTLE' && m.status !== 'COMPLETED' && m.status !== 'CANCELLED');

  return (
    <AppShell title="Character Command World">
      {loading && !stats ? (
        <div className="rpg-card">Synchronizing character status from MongoDB...</div>
      ) : (
        <>
          {/* 1. Character Showcase (Desktop & Mobile Hero) */}
          <CharacterStatusCard
            stats={stats}
            profileView={profileView}
            achievements={achievements}
            onUpdated={loadDashboard}
          />

          {/* 2. Mobile Portrait Quick Stats + OPEN THE SYSTEM CTA */}
          <div className="mobile-only" style={{ display: 'grid', gap: 12 }}>
            <div className="grid-2" style={{ gridTemplateColumns: 'repeat(2, 1fr)', gap: 10 }}>
              <div className="rpg-card" style={{ padding: 12 }}>
                <div className="stat-label">Total XP</div>
                <div className="stat-value mono" style={{ fontSize: 20, color: 'var(--gold-bright)' }}>{stats?.totalXp ?? 0}</div>
                <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Today: +{stats?.dailyXp ?? 0} XP</div>
              </div>
              <div className="rpg-card" style={{ padding: 12 }}>
                <div className="stat-label">Streak & Quests</div>
                <div className="stat-value mono" style={{ fontSize: 20, display: 'flex', alignItems: 'center', gap: 6 }}>
                  <Flame size={17} color="var(--gold)" /> {stats?.currentStreak ?? 0}d
                </div>
                <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Completed: {stats?.completedMissions ?? 0}</div>
              </div>
            </div>

            <button
              type="button"
              className="btn btn-arcane"
              style={{ width: '100%', padding: '13px 16px', fontSize: 14, letterSpacing: '0.05em' }}
              onClick={() => navigate('/ai')}
            >
              <Bot size={18} /> OPEN THE SYSTEM
            </button>
          </div>

          {/* 3. Daily Campaign Progress HUD */}
          <DailyProgressWidget
            dailyCompleted={dailyDoneCount}
            dailyTotal={dailyQuests.length}
            dailyXp={stats?.dailyXp ?? 0}
            onStartDay={handleStartDay}
            onEndDay={handleEndDay}
            onRefresh={loadDashboard}
            busy={busy}
          />

          {/* 4. Daily Quests Panel (Horizontal strip on Mobile, 2-col Grid on Desktop) */}
          <section>
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--blue)', display: 'flex', alignItems: 'center', gap: 8 }}>
                <Target size={18} /> Daily Quests & Active Missions
              </h3>
              <Link to="/missions" className="btn btn-sm">Full Quest Board</Link>
            </div>
            {activeOrPending.length === 0 ? (
              <div className="rpg-card">
                <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13.5 }}>
                  No active quests right now. Press <strong>START DAY</strong> above to calibrate realistic quests from your profile.
                </p>
              </div>
            ) : (
              <>
                <div className="desktop-only grid-2">
                  {activeOrPending.map((m) => (
                    <MissionCard key={m.id} mission={m} onActivate={handleActivate} onComplete={handleComplete} />
                  ))}
                </div>
                <div className="mobile-only mobile-quest-scroll">
                  {activeOrPending.map((m) => (
                    <MissionCard key={m.id} mission={m} onActivate={handleActivate} onComplete={handleComplete} />
                  ))}
                </div>
              </>
            )}
          </section>

          {/* 5. Boss Battle Chamber */}
          <BossBattleCard bossMission={bossBattle} onSummonBoss={handleSummonBoss} />

          {/* 6. Main Quest Long-Term Saga Cards */}
          <section>
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--gold-bright)', display: 'flex', alignItems: 'center', gap: 8 }}>
                <Compass size={18} /> Main Quests (Long-Term Arcs)
              </h3>
              <Link to="/missions/main" className="btn btn-sm">All Main Quests</Link>
            </div>
            {mainQuests.length > 0 ? (
              <div className="grid-2">
                {mainQuests.slice(0, 4).map((m) => (
                  <MissionCard key={m.id} mission={m} onActivate={handleActivate} onComplete={handleComplete} />
                ))}
              </div>
            ) : (
              <div className="grid-3">
                {LONG_TERM_ARCHETYPES.map((arc) => (
                  <div key={arc.title} className="rpg-card gold-frame">
                    <div className="badge badge-gold" style={{ marginBottom: 8 }}>MAIN ARC</div>
                    <h4 style={{ fontSize: 15, marginBottom: 6 }}>{arc.title}</h4>
                    <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: '0 0 12px' }}>{arc.desc}</p>
                    <button className="btn btn-sm btn-primary" onClick={() => createMainQuest(arc)}>
                      <Plus size={13} /> Accept Main Quest
                    </button>
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* 7. Recent Verified Activity Feed */}
          <section className="rpg-card">
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                <Sparkles size={17} color="var(--gold)" /> Recent Verified Chronicles
              </h3>
              <Link to="/analytics" className="btn btn-sm">Full Ledger</Link>
            </div>
            {xpHistory.length === 0 ? (
              <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                No verified actions recorded yet. Complete your first quest or skill verification to start your chronicle.
              </div>
            ) : (
              <div style={{ display: 'grid', gap: 8 }}>
                {xpHistory.map((tx) => (
                  <div key={tx.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: '9px 12px', borderRadius: 10, background: '#090B10', border: '1px solid var(--border-subtle)' }}>
                    <div>
                      <div style={{ fontWeight: 600, fontSize: 13.5 }}>{tx.note || tx.activityCategory}</div>
                      <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                        {new Date(tx.completionTimestamp).toLocaleString()} · {tx.activityCategory}
                      </div>
                    </div>
                    <span className="badge badge-emerald">+{tx.xpAmount} XP</span>
                  </div>
                ))}
              </div>
            )}
          </section>
        </>
      )}

      {dailyReportModal && (
        <div className="modal-backdrop" onClick={() => setDailyReportModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>END DAY Chronicle ({dailyReportModal.logDate})</h3>
              <button className="btn btn-sm" onClick={() => setDailyReportModal(null)}>Close</button>
            </div>
            <div className="grid-2" style={{ marginBottom: 14 }}>
              <div className="rpg-card" style={{ padding: 12 }}>
                <div className="stat-label">Verified XP Today</div>
                <div className="stat-value mono">{dailyReportModal.xpEarned} / {dailyReportModal.dailyXpTarget}</div>
              </div>
              <div className="rpg-card" style={{ padding: 12 }}>
                <div className="stat-label">Productivity Rating</div>
                <div className="stat-value mono">{dailyReportModal.productivityRating}/10</div>
              </div>
            </div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              <strong>Suggestions:</strong>
              <ul>{(dailyReportModal.improvementSuggestions || []).map((s, i) => <li key={i}>{s}</li>)}</ul>
              <strong>Tomorrow Priorities:</strong>
              <ul>{(dailyReportModal.tomorrowPriorities || []).map((p, i) => <li key={i}>{p}</li>)}</ul>
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
