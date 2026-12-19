import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Award, BookOpen, Bot, Brain, CalendarCheck, ChevronRight, Crown, Dumbbell, FileCheck, Flame, Heart, HeartPulse, ScrollText, Shield, Sparkles, Target, Zap } from 'lucide-react';
import CharacterStage3DWrapper from '../components/3d/CharacterStage3DWrapper';
import AppShell from '../components/AppShell';
import DailyProgressWidget from '../components/DailyProgressWidget';
import LevelBadge from '../components/LevelBadge';
import MissionCard from '../components/MissionCard';
import XPProgressBar from '../components/XPProgressBar';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { triggerInstantDeviceNotification } from '../services/notifications';
import { enqueueOfflineAction } from '../services/offlineQueue';
import { storage } from '../services/storage';

const CORE_ATTR_KEYS = [
  'ACADEMIC_INTELLIGENCE', 'GENERAL_KNOWLEDGE', 'MEMORY', 'CONCENTRATION',
  'LOGICAL_REASONING', 'PROBLEM_SOLVING', 'GENERAL_STUDIES', 'TAMIL_LANGUAGE',
  'ENGLISH_LANGUAGE', 'QUANTITATIVE_APTITUDE', 'DISCIPLINE', 'CONSISTENCY',
];

export default function HomeDashboardPage() {
  const navigate = useNavigate();
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();
  const {
    refreshGameHud,
    showReward,
    characterGender,
    setCharacterGender,
    performanceMode,
    setPerformanceMode,
    reducedMotion,
    characterAction,
  } = useGameUi();

  const [stats, setStats] = useState(null);
  const [profileView, setProfileView] = useState(null);
  const [attributes, setAttributes] = useState([]);
  const [resources, setResources] = useState({});
  const [govJobs, setGovJobs] = useState([]);
  const [missions, setMissions] = useState([]);
  const [achievements, setAchievements] = useState([]);
  const [dailyReportModal, setDailyReportModal] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const loadDashboard = async () => {
    setLoading(true);
    try {
      const [sRes, pRes, aRes, rRes, jRes, mRes, achRes] = await Promise.all([
        apiClient.get('/player/stats'),
        apiClient.get('/player/profile'),
        apiClient.get('/player/attributes'),
        apiClient.get('/rpg-status/resources'),
        apiClient.get('/rpg-status/gov-jobs'),
        apiClient.get('/missions?size=40'),
        apiClient.get('/achievements'),
      ]);
      const payload = {
        stats: sRes.data.data,
        profileView: pRes.data.data,
        attributes: aRes.data.data || [],
        resources: rRes.data.data || {},
        govJobs: jRes.data.data || [],
        missions: mRes.data.data.content || [],
        achievements: achRes.data.data || [],
      };
      setStats(payload.stats);
      setProfileView(payload.profileView);
      setAttributes(payload.attributes);
      setResources(payload.resources);
      setGovJobs(payload.govJobs);
      setMissions(payload.missions);
      setAchievements(payload.achievements);
      await storage.setJson('cached_dashboard', payload);
      refreshGameHud();
    } catch (err) {
      const cached = await storage.getJson('cached_dashboard', null);
      if (cached) {
        setStats(cached.stats);
        setProfileView(cached.profileView);
        setAttributes(cached.attributes || []);
        setResources(cached.resources || {});
        setGovJobs(cached.govJobs || []);
        setMissions(cached.missions || []);
        setAchievements(cached.achievements || []);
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

  const profile = profileView?.profile;
  const attrMap = Object.fromEntries(attributes.map((a) => [a.attributeKey, a]));
  const coreAttrs = CORE_ATTR_KEYS.map((k) => attrMap[k]).filter(Boolean);
  const dailyQuests = missions.filter((m) => m.category === 'DAILY' && m.status !== 'CANCELLED');
  const activeOrPending = missions.filter((m) => m.status === 'ACTIVE' || m.status === 'AVAILABLE');
  const unlockedAchievements = achievements.filter((a) => a.unlocked);

  const resourceBars = [
    { label: 'HP', val: resources.hp, color: '#FF527A', icon: Heart },
    { label: 'MP', val: resources.mp, color: '#28C8FF', icon: Zap },
    { label: 'Stamina', val: resources.stamina, color: '#FF9E44', icon: Flame },
    { label: 'Energy', val: resources.energy, color: '#FFCC61', icon: Sparkles },
    { label: 'Focus', val: resources.focus, color: '#9A50FF', icon: Target },
  ];

  const tnJobs = [...govJobs].sort((a, b) => (a.region === 'TAMIL_NADU' && b.region !== 'TAMIL_NADU' ? -1 : 0)).slice(0, 2);

  return (
    <AppShell title="Character Status Window" hideRightPanel>
      {loading && !stats ? (
        <div className="rpg-card">Synchronizing Hunter System from backend...</div>
      ) : (
        <>
          {/* SOLO LEVELING 3-COLUMN CHARACTER STATUS SCREEN */}
          <div className="hunter-lobby-grid">
            {/* LEFT PANEL: Character Attributes */}
            <section className="rpg-card blue-frame" style={{ padding: 14, display: 'grid', gap: 10, alignContent: 'start' }}>
              <div className="card-header" style={{ marginBottom: 4 }}>
                <h3 className="rpg-title" style={{ fontSize: 14.5, color: 'var(--holo-highlight)' }}>Character Attributes</h3>
                <Link to="/attributes" style={{ fontSize: 12, display: 'inline-flex', alignItems: 'center', gap: 2 }}>
                  More <ChevronRight size={13} />
                </Link>
              </div>
              {coreAttrs.length === 0 ? (
                <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>Loading attributes...</div>
              ) : (
                coreAttrs.map((a) => {
                  const hasScore = typeof a.currentScore === 'number';
                  return (
                    <div key={a.attributeKey} className="hunter-bar-row">
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 12 }}>
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                          <Brain size={12} color="#28C8FF" />
                          {a.displayName}
                        </span>
                        <strong className="mono" style={{ color: hasScore ? 'var(--holo-highlight)' : 'var(--text-muted)' }}>
                          {hasScore ? `${a.currentScore}/100` : 'UNKNOWN'}
                        </strong>
                      </div>
                      <div className="hunter-bar-track">
                        <div
                          className="hunter-bar-fill"
                          style={{
                            width: `${hasScore ? a.currentScore : 0}%`,
                            background: 'linear-gradient(90deg, #087DFF, #28C8FF)',
                            boxShadow: hasScore ? '0 0 8px rgba(40, 200, 255, 0.5)' : 'none',
                          }}
                        />
                      </div>
                    </div>
                  );
                })
              )}
            </section>

            {/* CENTER STAGE: Full-Bleed 3D Character + Level/Rank/XP + Counters */}
            <section className="hunter-center-stage">
              <div className="hunter-stage-hud-overlay">
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                    <Crown size={18} color="#FFCA65" />
                    <h2 className="rpg-title" style={{ fontSize: 21, color: '#F3F7FF', textShadow: '0 2px 10px rgba(3,8,23,0.9)' }}>
                      {stats?.playerName || profile?.playerName || 'Hunter'}
                    </h2>
                  </div>
                  <div style={{ marginTop: 6, display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                    <LevelBadge level={stats?.level || 1} rank={stats?.rank || 'Beginner'} />
                  </div>
                  <div style={{ marginTop: 8 }}>
                    <XPProgressBar
                      current={stats?.currentLevelXp || 0}
                      max={stats?.xpForNextLevel || 500}
                      percentage={stats?.levelProgressPercentage || 0}
                      label={`XP ${stats?.currentLevelXp || 0} / ${stats?.xpForNextLevel || 500}`}
                    />
                  </div>
                  <div className="badge badge-arcane" style={{ marginTop: 8 }}>
                    <Shield size={11} /> {profile?.careerSpecialization && profile.careerSpecialization !== 'UNKNOWN' ? profile.careerSpecialization : (stats?.primaryClassDisplay || 'Aspirant')}
                  </div>
                </div>

                <Link to="/achievements" className="rpg-card" style={{ padding: 10, textDecoration: 'none', background: 'rgba(5, 20, 43, 0.72)' }}>
                  <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Award size={14} color="#FFCA65" /> Achievements
                  </div>
                  <div className="stat-value mono" style={{ fontSize: 20, marginTop: 2 }}>{unlockedAchievements.length}</div>
                </Link>

                <Link to="/missions" className="rpg-card" style={{ padding: 10, textDecoration: 'none', background: 'rgba(5, 20, 43, 0.72)' }}>
                  <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 6 }}>
                    <ScrollText size={14} color="#36C8FF" /> Active Quests
                  </div>
                  <div className="stat-value mono" style={{ fontSize: 20, marginTop: 2 }}>{activeOrPending.length}</div>
                </Link>
              </div>

              <div className="hunter-stage-backdrop-wrap">
                <div className="mmorpg-stage-viewport" style={{ width: '100%', border: 'none', background: 'transparent' }}>
                  <CharacterStage3DWrapper
                    gender={characterGender}
                    playerName={stats?.playerName || profile?.playerName || 'Player'}
                    playerClass={stats?.primaryClass || profile?.primaryClass}
                    level={stats?.level || 1}
                    action={characterAction}
                    performanceMode={performanceMode}
                    reducedMotion={reducedMotion}
                    height={435}
                  />
                  <div className="mmorpg-stage-hint" style={{ maxWidth: 'calc(100% - 14px)', whiteSpace: 'nowrap' }}>
                    {performanceMode === 'high' ? 'Drag to Rotate' : 'Hunter Stage'}
                  </div>
                </div>
              </div>

              <div className="hunter-stage-controls-bar">
                <div className="mmorpg-char-switch" aria-label="Character selection">
                  <button type="button" className={characterGender === 'male' ? 'active' : ''} onClick={() => setCharacterGender('male', true)}>
                    Male
                  </button>
                  <button type="button" className={characterGender === 'female' ? 'active' : ''} onClick={() => setCharacterGender('female', true)}>
                    Female
                  </button>
                </div>
                <select
                  className="input"
                  aria-label="3D quality"
                  style={{ width: 'auto', minWidth: 132, padding: '5px 8px', fontSize: 11.5 }}
                  value={performanceMode}
                  onChange={(e) => setPerformanceMode(e.target.value)}
                >
                  <option value="balanced">Hunter Art + Portal</option>
                  <option value="high">3D Orbit Rig</option>
                  <option value="static">2D Crest</option>
                </select>
              </div>
            </section>

            {/* RIGHT PANEL: Player Resources & Quick Actions */}
            <section style={{ display: 'grid', gap: 12, alignContent: 'start' }}>
              <div className="rpg-card arcane-frame" style={{ padding: 14, display: 'grid', gap: 10 }}>
                <div className="card-header" style={{ marginBottom: 2 }}>
                  <h3 className="rpg-title" style={{ fontSize: 14.5, color: 'var(--holo-highlight)' }}>Player Resources</h3>
                  <Link to="/physical" style={{ fontSize: 12 }}>Check-In</Link>
                </div>
                {resourceBars.map((bar) => {
                  const Icon = bar.icon;
                  return (
                    <div key={bar.label} className="hunter-bar-row">
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 12 }}>
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                          <Icon size={13} color={bar.color} /> {bar.label}
                        </span>
                        <strong className="mono" style={{ color: typeof bar.val === 'number' ? bar.color : 'var(--text-muted)' }}>
                          {typeof bar.val === 'number' ? `${bar.val}/100` : 'UNKNOWN'}
                        </strong>
                      </div>
                      <div className="hunter-bar-track">
                        <div
                          className="hunter-bar-fill"
                          style={{
                            width: `${typeof bar.val === 'number' ? bar.val : 0}%`,
                            background: bar.color,
                            boxShadow: typeof bar.val === 'number' ? `0 0 8px ${bar.color}88` : 'none',
                          }}
                        />
                      </div>
                    </div>
                  );
                })}
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingTop: 6, borderTop: '1px solid var(--border-subtle)', fontSize: 12 }}>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: 'var(--text-secondary)' }}>
                    Physical Condition
                  </span>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                    <svg width="36" height="16" viewBox="0 0 36 16" aria-hidden="true">
                      <polyline
                        fill="none"
                        stroke="#31E6AC"
                        strokeWidth="1.8"
                        points="0,9 8,9 12,2 16,14 20,6 24,9 36,9"
                      />
                    </svg>
                    <strong style={{ color: typeof resources.hp === 'number' ? '#31E6AC' : 'var(--text-muted)' }}>
                      {typeof resources.hp === 'number' ? (resources.hp >= 65 ? 'Good' : 'Recovering') : 'Unassessed'}
                    </strong>
                  </span>
                </div>
              </div>

              <div className="rpg-card blue-frame" style={{ padding: 14 }}>
                <h3 className="rpg-title" style={{ fontSize: 14, color: 'var(--holo-highlight)', marginBottom: 10 }}>Quick Actions</h3>
                <div className="hunter-quick-actions">
                  <button type="button" className="btn btn-sm btn-cyan" onClick={handleStartDay} disabled={busy}>
                    <CalendarCheck size={14} /> Start Day
                  </button>
                  <button type="button" className="btn btn-sm" onClick={() => navigate('/career')}>
                    <FileCheck size={14} /> Take Mock Test
                  </button>
                  <button type="button" className="btn btn-sm" onClick={() => navigate('/physical')}>
                    <Dumbbell size={14} /> Workout
                  </button>
                  <button type="button" className="btn btn-sm" onClick={() => navigate('/skills')}>
                    <BookOpen size={14} /> View Syllabus
                  </button>
                </div>
                <button
                  type="button"
                  className="btn btn-arcane btn-sm"
                  style={{ width: '100%', marginTop: 8 }}
                  onClick={() => navigate('/ai')}
                >
                  <Bot size={14} /> OPEN THE SYSTEM
                </button>
              </div>
            </section>

            {/* FAR-RIGHT PROMOTIONAL FANTASY PANEL */}
            <aside className="hunter-promo-panel desktop-only" aria-label="Motivational Citadel Panel">
              <div className="hunter-promo-quote">
                Dream Big...
                <br />
                Prepare Hard...
                <br />
                Achieve Greater...
              </div>
              <div className="hunter-promo-violet">
                Your Journey Towards a Government Job Continues...
              </div>
            </aside>
          </div>

          {/* BOTTOM 3-COLUMN DOCK */}
          <div className="hunter-bottom-grid">
            <div className="rpg-card blue-frame" style={{ padding: 14 }}>
              <div className="card-header" style={{ marginBottom: 8 }}>
                <strong className="rpg-title" style={{ fontSize: 13.5, color: 'var(--holo-highlight)' }}>
                  Government Job Tracker – Tamil Nadu
                </strong>
                <Link to="/career" style={{ fontSize: 12 }}>View All</Link>
              </div>
              {tnJobs.length === 0 ? (
                <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: 0 }}>
                  No recruitments tracked yet. Add TNPSC, TNUSRB, TRB, MRB, SSC, or UPSC notices in Gov Jobs.
                </p>
              ) : (
                <div style={{ display: 'grid', gap: 8 }}>
                  {tnJobs.map((j) => (
                    <div key={j.id} className="rpg-card" style={{ padding: 10 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                        <strong style={{ fontSize: 12.5 }}>{j.recruitmentName}</strong>
                        <span className="badge badge-emerald">{j.applicationStatus}</span>
                      </div>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', marginTop: 3 }}>
                        {j.board} {j.applicationEndDate ? `· Last Date: ${j.applicationEndDate}` : ''}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="rpg-card gold-frame" style={{ padding: 14 }}>
              <div className="card-header" style={{ marginBottom: 8 }}>
                <strong className="rpg-title" style={{ fontSize: 13.5, color: 'var(--gold-bright)' }}>
                  Recent Achievements
                </strong>
                <Link to="/achievements" style={{ fontSize: 12 }}>View All</Link>
              </div>
              {unlockedAchievements.length === 0 ? (
                <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: 0 }}>
                  No achievements unlocked yet. Complete verified quests or workouts to earn badges.
                </p>
              ) : (
                <div style={{ display: 'grid', gap: 8 }}>
                  {unlockedAchievements.slice(0, 2).map((a) => (
                    <div key={a.code} className="rpg-card" style={{ padding: 10 }}>
                      <strong style={{ fontSize: 12.5, color: 'var(--gold-bright)' }}>{a.name}</strong>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>{a.description}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="rpg-card arcane-frame" style={{ padding: 14 }}>
              <div className="card-header" style={{ marginBottom: 8 }}>
                <strong className="rpg-title" style={{ fontSize: 13.5, color: 'var(--purple)' }}>
                  Upcoming Missions
                </strong>
                <Link to="/missions" style={{ fontSize: 12 }}>View All</Link>
              </div>
              {activeOrPending.length === 0 ? (
                <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: 0 }}>
                  No active quests. Click <strong>Start Day</strong> above to generate daily study & fitness quests.
                </p>
              ) : (
                <div style={{ display: 'grid', gap: 8 }}>
                  {activeOrPending.slice(0, 2).map((m) => (
                    <Link key={m.id} to={`/missions/${m.id}`} className="rpg-card" style={{ padding: 10, display: 'flex', justifyContent: 'space-between', alignItems: 'center', textDecoration: 'none' }}>
                      <span style={{ fontSize: 12.5, color: 'var(--text-primary)' }}>{m.title}</span>
                      <span className="badge badge-emerald">+{m.xpReward} XP</span>
                    </Link>
                  ))}
                </div>
              )}
            </div>
          </div>

          <DailyProgressWidget
            dailyCompleted={dailyQuests.filter((m) => m.status === 'COMPLETED').length}
            dailyTotal={dailyQuests.length}
            dailyXp={stats?.dailyXp ?? 0}
            onStartDay={handleStartDay}
            onEndDay={handleEndDay}
            onRefresh={loadDashboard}
            busy={busy}
          />

          {activeOrPending.length > 0 && (
            <section>
              <div className="card-header">
                <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--blue)', display: 'flex', alignItems: 'center', gap: 8 }}>
                  <Target size={17} /> Active Quest Execution
                </h3>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <span className="badge badge-gold"><Flame size={12} /> Streak {stats?.currentStreak ?? 0}d</span>
                </div>
              </div>
              <div className="grid-2">
                {activeOrPending.slice(0, 4).map((m) => (
                  <MissionCard key={m.id} mission={m} onActivate={handleActivate} onComplete={handleComplete} />
                ))}
              </div>
            </section>
          )}
        </>
      )}

      {dailyReportModal && (
        <div className="modal-backdrop" onClick={() => setDailyReportModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>END DAY Performance Report</h3>
              <button className="btn btn-sm" onClick={() => setDailyReportModal(null)}>Close</button>
            </div>
            <div style={{ display: 'grid', gap: 8, fontSize: 13.5 }}>
              <div><strong>XP Earned Today:</strong> <span className="mono" style={{ color: 'var(--emerald)' }}>+{dailyReportModal.xpEarned} XP</span></div>
              <div><strong>Completed Missions:</strong> {dailyReportModal.completedMissionCount}</div>
              <div><strong>Missed / Remaining Missions:</strong> {dailyReportModal.missedMissionCount}</div>
              <div><strong>Productivity Rating:</strong> {dailyReportModal.productivityRating}/100</div>
              <div><strong>Suggestions:</strong> {dailyReportModal.improvementSuggestions}</div>
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
