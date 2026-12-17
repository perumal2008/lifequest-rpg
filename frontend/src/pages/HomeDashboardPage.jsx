import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Award, Bot, Flame, Play, RefreshCw, Shield, Sparkles, Swords, Target } from 'lucide-react';
import AppShell from '../components/AppShell';
import MissionCard from '../components/MissionCard';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { enqueueOfflineAction } from '../services/offlineQueue';
import { storage } from '../services/storage';
import { triggerInstantDeviceNotification } from '../services/notifications';

export default function HomeDashboardPage() {
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();

  const [stats, setStats] = useState(null);
  const [profileView, setProfileView] = useState(null);
  const [missions, setMissions] = useState([]);
  const [attributes, setAttributes] = useState([]);
  const [skillProgress, setSkillProgress] = useState(null);
  const [achievements, setAchievements] = useState([]);
  const [xpHistory, setXpHistory] = useState([]);
  const [dailyReportModal, setDailyReportModal] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadDashboard = async () => {
    setLoading(true);
    try {
      const [sRes, pRes, mRes, aRes, skRes, achRes, xpRes] = await Promise.all([
        apiClient.get('/player/stats'),
        apiClient.get('/player/profile'),
        apiClient.get('/missions?size=20'),
        apiClient.get('/player/attributes'),
        apiClient.get('/skills/progress'),
        apiClient.get('/achievements'),
        apiClient.get('/xp/history?size=6'),
      ]);
      const payload = {
        stats: sRes.data.data,
        profileView: pRes.data.data,
        missions: mRes.data.data.content || [],
        attributes: aRes.data.data || [],
        skillProgress: skRes.data.data,
        achievements: achRes.data.data || [],
        xpHistory: xpRes.data.data.content || [],
      };
      setStats(payload.stats);
      setProfileView(payload.profileView);
      setMissions(payload.missions);
      setAttributes(payload.attributes);
      setSkillProgress(payload.skillProgress);
      setAchievements(payload.achievements);
      setXpHistory(payload.xpHistory);
      await storage.setJson('cached_dashboard', payload);
    } catch (err) {
      const cached = await storage.getJson('cached_dashboard', null);
      if (cached) {
        setStats(cached.stats);
        setProfileView(cached.profileView);
        setMissions(cached.missions || []);
        setAttributes(cached.attributes || []);
        setSkillProgress(cached.skillProgress);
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
    try {
      await apiClient.post('/reports/day/start');
      addToast('START DAY calibrated today’s quests from your goals and time budget.', 'success');
      loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleEndDay = async () => {
    try {
      const res = await apiClient.post('/reports/day/end', {});
      setDailyReportModal(res.data.data);
      loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleActivate = async (missionId) => {
    try {
      await apiClient.post(`/missions/${missionId}/activate`);
      addToast('Mission activated!', 'info');
      loadDashboard();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleComplete = async (missionId, body) => {
    if (!isOnline) {
      await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId, ...body });
      await refreshQueueCount();
      addToast('Offline: completion queued safely with idempotency ID. XP will award after server verification.', 'info');
      return;
    }
    const prevLevel = stats?.level || 1;
    const res = await apiClient.post(`/missions/${missionId}/complete`, body);
    const tx = res.data.data?.xpTransaction;
    addToast(`Verified +${tx?.xpAmount || 0} XP recorded to immutable ledger.`, 'success');
    await loadDashboard();
    const sRes = await apiClient.get('/player/stats');
    if (sRes.data.data.level > prevLevel) {
      triggerInstantDeviceNotification('LIFEQUEST Level Up!', `Reached Level ${sRes.data.data.level} (${sRes.data.data.rank})`);
    }
  };

  const upcoming = missions.filter((m) => m.status === 'ACTIVE' || m.status === 'AVAILABLE').slice(0, 4);
  const bossBattle = missions.find((m) => m.category === 'BOSS_BATTLE' && m.status !== 'COMPLETED' && m.status !== 'CANCELLED');
  const unlockedBadges = achievements.filter((a) => a.unlocked);
  const assessedAttrs = attributes.filter((a) => a.currentScore !== null);

  return (
    <AppShell title="Home Command Dashboard">
      {loading && !stats ? (
        <div className="rpg-card">Loading real progression data from MongoDB...</div>
      ) : (
        <>
          {/* Hero Character Panel */}
          <div className="rpg-card gold-frame" style={{ marginBottom: 18 }}>
            <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 18 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
                <div className="brand-crest" style={{ width: 64, height: 64, borderRadius: 16 }}>
                  {profileView?.profile?.avatarUrl ? (
                    <img src={profileView.profile.avatarUrl} alt="Avatar" style={{ width: '100%', height: '100%', objectFit: 'cover', borderRadius: 15 }} />
                  ) : (
                    <Shield size={30} />
                  )}
                </div>
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                    <h2 className="rpg-title" style={{ fontSize: 22, color: 'var(--gold-400)' }}>
                      {stats?.playerName || 'Player'}
                    </h2>
                    <span className="badge badge-gold">Lv {stats?.level || 1} · {stats?.rank || 'Beginner'}</span>
                    <span className="badge badge-arcane">{stats?.primaryClassDisplay || 'Balanced Specialist'}</span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>
                    Next Level Reward: {stats?.nextLevelReward || 'Mastery Seal'}
                  </div>
                  <div style={{ marginTop: 10, maxWidth: 420 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 4 }}>
                      <span>Level Progress ({stats?.levelProgressPercentage || 0}%)</span>
                      <span className="mono">{stats?.currentLevelXp || 0} / {stats?.xpForNextLevel || 500} XP</span>
                    </div>
                    <div className="xp-bar-track">
                      <div className="xp-bar-fill" style={{ width: `${stats?.levelProgressPercentage || 0}%` }} />
                    </div>
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                <button className="btn btn-primary" onClick={handleStartDay}>
                  <Play size={15} /> START DAY
                </button>
                <Link to="/missions" className="btn btn-cyan">
                  <Target size={15} /> UPDATE
                </Link>
                <button className="btn btn-arcane" onClick={handleEndDay}>
                  END DAY
                </button>
                <button className="btn" onClick={loadDashboard} aria-label="Refresh dashboard">
                  <RefreshCw size={15} />
                </button>
              </div>
            </div>
          </div>

          {/* Real KPI Row */}
          <div className="grid-4" style={{ marginBottom: 18 }}>
            <div className="rpg-card">
              <div className="stat-label">Total Verified XP</div>
              <div className="stat-value mono" style={{ color: 'var(--gold-400)' }}>{stats?.totalXp ?? 0}</div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 6 }}>
                Today: {stats?.dailyXp ?? 0} · Week: {stats?.weeklyXp ?? 0} · Month: {stats?.monthlyXp ?? 0}
              </div>
            </div>
            <div className="rpg-card">
              <div className="stat-label">Mission Record</div>
              <div className="stat-value mono">{stats?.completedMissions ?? 0}</div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 6 }}>
                Pending: {stats?.pendingMissions ?? 0} · Active: {stats?.activeMissionsCount ?? 0}
              </div>
            </div>
            <div className="rpg-card">
              <div className="stat-label">Active Streak</div>
              <div className="stat-value mono" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Flame size={22} color="var(--gold-400)" /> {stats?.currentStreak ?? 0}d
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 6 }}>
                Best Streak: {stats?.bestStreak ?? 0} day(s)
              </div>
            </div>
            <div className="rpg-card">
              <div className="stat-label">Mastery & Badges</div>
              <div className="stat-value mono">
                {skillProgress?.totalUnlocked ?? 0}/{skillProgress?.totalSkills ?? 76}
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 6 }}>
                Skills Unlocked · {unlockedBadges.length}/{achievements.length} Badges
              </div>
            </div>
          </div>

          <div className="grid-2" style={{ marginBottom: 18 }}>
            {/* Current Boss Battle + Upcoming Missions */}
            <div style={{ display: 'grid', gap: 16 }}>
              <div className="rpg-card arcane-frame">
                <div className="card-header">
                  <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Swords size={18} color="var(--gold-400)" /> Active Boss Battle
                  </h3>
                  <Link to="/missions/boss" className="btn btn-sm">All Bosses</Link>
                </div>
                {bossBattle ? (
                  <MissionCard
                    mission={bossBattle}
                    onActivate={handleActivate}
                    onComplete={handleComplete}
                  />
                ) : (
                  <div style={{ fontSize: 13.5, color: 'var(--text-secondary)' }}>
                    No active Boss Battle yet. Summon one in <Link to="/missions/boss">Boss Battles</Link> or run the <code>BOSS BATTLE</code> command.
                  </div>
                )}
              </div>

              <div className="rpg-card">
                <div className="card-header">
                  <h3 style={{ fontSize: 16 }}>Upcoming & Active Missions</h3>
                  <Link to="/missions" className="btn btn-sm">Open Board</Link>
                </div>
                {upcoming.length === 0 ? (
                  <div style={{ fontSize: 13.5, color: 'var(--text-secondary)' }}>
                    No pending missions. Click <strong>START DAY</strong> above to calibrate today’s quests.
                  </div>
                ) : (
                  <div style={{ display: 'grid', gap: 12 }}>
                    {upcoming.map((m) => (
                      <MissionCard
                        key={m.id}
                        mission={m}
                        onActivate={handleActivate}
                        onComplete={handleComplete}
                      />
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Attributes, AI Recommendations & Recent Ledger */}
            <div style={{ display: 'grid', gap: 16 }}>
              <div className="rpg-card">
                <div className="card-header">
                  <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Bot size={18} color="var(--cyan-400)" /> AI Game Master Recommendations
                  </h3>
                  <Link to="/ai" className="btn btn-sm btn-arcane">Open AI GM</Link>
                </div>
                <ul style={{ margin: 0, paddingLeft: 18, color: 'var(--text-secondary)', fontSize: 13.5 }}>
                  {(profileView?.profile?.aiRecommendations || []).map((rec, i) => (
                    <li key={i} style={{ marginBottom: 6 }}>{rec}</li>
                  ))}
                </ul>
              </div>

              <div className="rpg-card">
                <div className="card-header">
                  <h3 style={{ fontSize: 16 }}>Character Attributes ({assessedAttrs.length}/18 Assessed)</h3>
                  <Link to="/attributes" className="btn btn-sm">View All 18</Link>
                </div>
                <div style={{ display: 'grid', gap: 10 }}>
                  {attributes.slice(0, 6).map((attr) => (
                    <div key={attr.attributeKey}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5, marginBottom: 4 }}>
                        <span>{attr.displayName}</span>
                        <span className="mono" style={{ color: attr.currentScore === null ? 'var(--text-muted)' : 'var(--gold-400)' }}>
                          {attr.currentScore === null ? 'UNKNOWN' : `${attr.currentScore}/100`}
                        </span>
                      </div>
                      <div className="xp-bar-track" style={{ height: 6 }}>
                        <div className="xp-bar-fill" style={{ width: `${attr.currentScore ?? 0}%` }} />
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="rpg-card">
                <div className="card-header">
                  <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Sparkles size={16} color="var(--gold-400)" /> Recent Verified Activities
                  </h3>
                  <Link to="/analytics" className="btn btn-sm">Full Ledger</Link>
                </div>
                {xpHistory.length === 0 ? (
                  <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                    0 XP transactions yet. Complete a mission with verifiable evidence to begin your history.
                  </div>
                ) : (
                  <div style={{ display: 'grid', gap: 8 }}>
                    {xpHistory.map((tx) => (
                      <div key={tx.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 13, padding: '8px 10px', borderRadius: 8, background: '#0c111b' }}>
                        <div>
                          <div style={{ fontWeight: 600 }}>{tx.note || tx.activityCategory}</div>
                          <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                            {new Date(tx.completionTimestamp).toLocaleString()}
                          </div>
                        </div>
                        <span className="badge badge-emerald">+{tx.xpAmount} XP</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div className="rpg-card">
                <div className="card-header">
                  <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Award size={16} color="var(--gold-400)" /> Achievement Badges ({unlockedBadges.length})
                  </h3>
                  <Link to="/achievements" className="btn btn-sm">View All</Link>
                </div>
                {unlockedBadges.length === 0 ? (
                  <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>No achievements unlocked yet. Complete verified quests or workouts to earn badges.</div>
                ) : (
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                    {unlockedBadges.map((b) => (
                      <span key={b.code} className="badge badge-gold">{b.name} ({b.rarity})</span>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}

      {dailyReportModal && (
        <div className="modal-backdrop" onClick={() => setDailyReportModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>END DAY Report ({dailyReportModal.logDate})</h3>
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
            <div style={{ fontSize: 13.5, marginBottom: 12 }}>
              <strong>Completed:</strong> {dailyReportModal.completedMissionIds?.length || 0} · <strong>Missed:</strong> {dailyReportModal.missedMissionIds?.length || 0}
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
