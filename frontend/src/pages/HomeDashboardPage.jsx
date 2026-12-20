import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Award,
  BookOpen,
  Brain,
  Calculator,
  CalendarCheck,
  ChevronRight,
  Clock,
  Crown,
  Dumbbell,
  Edit3,
  FileCheck,
  Flame,
  Gauge,
  Globe,
  Heart,
  Languages,
  Lightbulb,
  Puzzle,
  ScrollText,
  Shield,
  Sparkles,
  Target,
  Zap,
} from 'lucide-react';
import CharacterStage3DWrapper from '../components/3d/CharacterStage3DWrapper';
import AppShell from '../components/AppShell';
import DailyProgressWidget from '../components/DailyProgressWidget';
import MissionCard from '../components/MissionCard';
import TodayTimetableWidget from '../components/TodayTimetableWidget';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { triggerInstantDeviceNotification } from '../services/notifications';
import { enqueueOfflineAction } from '../services/offlineQueue';
import { storage } from '../services/storage';

const CORE_ATTRS = [
  { key: 'ACADEMIC_INTELLIGENCE', short: 'Academic Intelligence', icon: Brain },
  { key: 'GENERAL_KNOWLEDGE', short: 'General Knowledge', icon: Globe },
  { key: 'MEMORY', short: 'Memory', icon: Sparkles },
  { key: 'CONCENTRATION', short: 'Concentration', icon: Target },
  { key: 'LOGICAL_REASONING', short: 'Logical Reasoning', icon: Lightbulb },
  { key: 'PROBLEM_SOLVING', short: 'Problem Solving', icon: Puzzle },
  { key: 'GENERAL_STUDIES', short: 'General Studies', icon: BookOpen },
  { key: 'TAMIL_LANGUAGE', short: 'Tamil', icon: Languages },
  { key: 'ENGLISH_LANGUAGE', short: 'English', icon: Languages },
  { key: 'QUANTITATIVE_APTITUDE', short: 'Quantitative Aptitude', icon: Calculator },
  { key: 'DISCIPLINE', short: 'Discipline', icon: Shield },
  { key: 'CONSISTENCY', short: 'Consistency', icon: Clock },
];

export default function HomeDashboardPage() {
  const navigate = useNavigate();
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();
  const {
    refreshGameHud,
    setHudStats,
    setHudProfile,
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
  const [todaySchedule, setTodaySchedule] = useState(null);
  const [topThree, setTopThree] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [dailyReportModal, setDailyReportModal] = useState(null);

  const loadDashboard = async () => {
    const toList = (val) => (Array.isArray(val) ? val : Array.isArray(val?.content) ? val.content : []);
    try {
      // STAGE 1 (Critical): Single round-trip bootstrap for identity, level, XP, and today's timetable
      const bootRes = await apiClient.get('/player/dashboard-bootstrap');
      const boot = bootRes.data?.data;
      if (boot?.stats) {
        setStats(boot.stats);
        setProfileView(boot.profileView || null);
        setHudStats(boot.stats);
        if (boot.profileView) setHudProfile(boot.profileView);
        if (boot.schedule) {
          setTodaySchedule(boot.schedule);
          setTopThree(boot.schedule.todayReview?.topThree || null);
        }
        setLoading(false); // Interactive immediately — do not block on secondary widgets!
      } else {
        const [sRes, pRes] = await Promise.all([apiClient.get('/player/stats'), apiClient.get('/player/profile')]);
        setStats(sRes.data?.data || null);
        setProfileView(pRes.data?.data || null);
        setLoading(false);
      }

      // STAGE 2 (Parallel core gameplay panels)
      const [mRes, aRes, rRes] = await Promise.allSettled([
        apiClient.get('/missions?size=80'),
        apiClient.get('/player/attributes'),
        apiClient.get('/rpg-status/resources'),
      ]);
      const nextMissions = mRes.status === 'fulfilled' ? toList(mRes.value.data?.data) : [];
      const nextAttrs = aRes.status === 'fulfilled' ? toList(aRes.value.data?.data) : [];
      const nextRes = rRes.status === 'fulfilled' ? (rRes.value.data?.data || {}) : {};
      setMissions(nextMissions);
      setAttributes(nextAttrs);
      setResources(nextRes);

      // STAGE 3 (Non-blocking secondary feeds)
      const [gjRes, achRes] = await Promise.allSettled([
        apiClient.get('/rpg-status/gov-jobs'),
        apiClient.get('/achievements'),
      ]);
      const nextJobs = gjRes.status === 'fulfilled' ? toList(gjRes.value.data?.data) : [];
      const nextAch = achRes.status === 'fulfilled' ? toList(achRes.value.data?.data) : [];
      setGovJobs(nextJobs);
      setAchievements(nextAch);

      await storage.setJson('cached_dashboard', {
        stats: boot?.stats || null,
        profileView: boot?.profileView || null,
        attributes: nextAttrs,
        resources: nextRes,
        govJobs: nextJobs,
        missions: nextMissions,
        achievements: nextAch,
        schedule: boot?.schedule || null,
      });
    } catch (err) {
      const cached = await storage.getJson('cached_dashboard', null);
      if (cached) {
        setStats(cached.stats);
        setProfileView(cached.profileView);
        setAttributes(toList(cached.attributes));
        setResources(cached.resources || {});
        setGovJobs(toList(cached.govJobs));
        setMissions(toList(cached.missions));
        setAchievements(toList(cached.achievements));
        if (cached.schedule) setTodaySchedule(cached.schedule);
      } else {
        addToast(extractErrorMessage(err), 'error');
      }
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleStartDay = async () => {
    setBusy(true);
    try {
      await apiClient.post('/reports/day/start', {});
      addToast('Daily quests initialized. Complete with real evidence to earn XP.', 'success');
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
      addToast('Daily END DAY report persisted.', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleActivate = async (missionId) => {
    try {
      await apiClient.post(`/missions/${missionId}/activate`);
      addToast('Quest activated and tracked in your HUD.', 'success');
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

  const safeMissions = Array.isArray(missions) ? missions : [];
  const safeAttributes = Array.isArray(attributes) ? attributes : [];
  const safeAchievements = Array.isArray(achievements) ? achievements : [];
  const safeGovJobs = Array.isArray(govJobs) ? govJobs : [];
  const profile = profileView?.profile;
  const attrMap = Object.fromEntries(safeAttributes.map((a) => [a.attributeKey, a]));
  const dailyQuests = safeMissions.filter((m) => m.category === 'DAILY' && m.status !== 'CANCELLED');
  const activeOrPending = safeMissions.filter((m) => m.status === 'ACTIVE' || m.status === 'AVAILABLE');
  const unlockedAchievements = safeAchievements.filter((a) => a.unlocked);
  const tnJobs = [...safeGovJobs].sort((a, b) => (a.region === 'TAMIL_NADU' && b.region !== 'TAMIL_NADU' ? -1 : 0));

  const level = stats?.level || 1;
  const currentXp = stats?.currentLevelXp || 0;
  const xpForNext = stats?.xpForNextLevel || 500;
  const xpRemaining = Math.max(0, xpForNext - currentXp);
  const xpPercent = Math.round(stats?.levelProgressPercentage || 0);

  const resourceBars = [
    { label: 'HP', val: resources.hp, iconColor: '#FF5B9F', barColor: '#38E5A9', icon: Heart },
    { label: 'MP', val: resources.mp, iconColor: '#FFD34F', barColor: '#34C5FF', icon: Zap },
    { label: 'Stamina', val: resources.stamina, iconColor: '#FFA640', barColor: '#FFA640', icon: Gauge },
    { label: 'Energy', val: resources.energy, iconColor: '#FFD34F', barColor: '#FFD34F', icon: Flame },
    { label: 'Focus', val: resources.focus, iconColor: '#A86CFF', barColor: '#A86CFF', icon: Target },
  ];

  const artSrc = characterGender === 'female' ? '/art/hunter-female.jpg' : '/art/hunter-male.jpg';
  const playerName = stats?.playerName || profile?.playerName || 'Player';
  const specialization =
    profile?.careerSpecialization && profile.careerSpecialization !== 'UNKNOWN'
      ? profile.careerSpecialization
      : (stats?.primaryClassDisplay || 'Aspirant');

  return (
    <AppShell title="Character Status Window" hideRightPanel>
      {loading && !stats ? (
        <div className="lq-ref-panel">Synchronizing Hunter System from backend...</div>
      ) : (
        <>
          <div className="lq-ref-canvas">
            {/* LEFT + CENTER + BOTTOM MAIN COLUMN */}
            <div className="lq-ref-main-col">
              <div className="lq-ref-upper-grid">
                {/* 1. CHARACTER ATTRIBUTES PANEL */}
                <section className="lq-ref-panel" style={{ display: 'grid', gap: 9, alignContent: 'start' }}>
                  <div className="lq-ref-panel-head">
                    <h3 className="lq-ref-panel-title">Character Attributes</h3>
                    <Link to="/attributes" className="lq-ref-panel-link">
                      More <ChevronRight size={13} />
                    </Link>
                  </div>
                  {CORE_ATTRS.map(({ key, short, icon: Icon }) => {
                    const attr = attrMap[key];
                    const hasScore = typeof attr?.currentScore === 'number';
                    return (
                      <div key={key} className="lq-ref-bar-row">
                        <div className="lq-ref-bar-icon"><Icon size={14} /></div>
                        <div>
                          <div className="lq-ref-bar-meta">
                            <span style={{ color: '#E8F6FF', fontWeight: 500 }}>{short}</span>
                            <strong className="mono" style={{ fontSize: 11.5, color: hasScore ? '#D5F8FF' : '#7C98BA' }}>
                              {hasScore ? `${attr.currentScore}/100` : 'UNKNOWN'}
                            </strong>
                          </div>
                          <div className="lq-ref-bar-track">
                            <div
                              className="lq-ref-bar-fill"
                              style={{
                                width: `${hasScore ? attr.currentScore : 0}%`,
                                background: 'linear-gradient(90deg, #087DFF, #24CEFF)',
                                boxShadow: hasScore ? '0 0 8px rgba(36, 206, 255, 0.55)' : 'none',
                              }}
                            />
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </section>

                {/* 2. CENTRAL CHARACTER STAGE (Open moonlit stage + platform) */}
                <section className="lq-ref-stage">
                  {/* Top-Left Player Info Overlay */}
                  <div className="lq-ref-hud-left">
                    <div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                        <Crown size={19} color="#FFD36A" />
                        <h2
                          style={{
                            margin: 0,
                            fontSize: 22,
                            fontWeight: 700,
                            color: '#F4FAFF',
                            textShadow: '0 2px 12px rgba(0, 8, 27, 0.95)',
                          }}
                        >
                          {playerName}
                        </h2>
                        <Link to="/profile" title="Edit Profile" style={{ color: '#91AAC8', display: 'inline-flex' }}>
                          <Edit3 size={13} />
                        </Link>
                      </div>
                      <div style={{ marginTop: 2, fontSize: 17, fontWeight: 700, color: '#F1F8FF', fontFamily: 'var(--font-display)' }}>
                        Level <span style={{ color: '#FFFFFF', fontFamily: 'var(--font-hud)', fontSize: 16 }}>{level}</span>
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 4 }}>
                        <span
                          style={{
                            width: 24,
                            height: 24,
                            borderRadius: 6,
                            display: 'grid',
                            placeItems: 'center',
                            background: 'linear-gradient(145deg, rgba(163, 78, 255, 0.45), rgba(48, 11, 118, 0.85))',
                            border: '1px solid #A34EFF',
                            color: '#CF9AFF',
                          }}
                        >
                          <Shield size={13} />
                        </span>
                        <span style={{ fontSize: 13.5, fontWeight: 600, color: '#D5E5FA' }}>
                          Rank: <strong style={{ color: '#FFD36A' }}>{stats?.rank || 'Beginner'}</strong>
                        </span>
                      </div>
                      <div style={{ marginTop: 8 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                          <div className="lq-ref-bar-track" style={{ flex: 1, height: 6 }}>
                            <div
                              className="lq-ref-bar-fill"
                              style={{
                                width: `${xpPercent}%`,
                                background: 'linear-gradient(90deg, #087DFF, #24CEFF)',
                                boxShadow: '0 0 8px rgba(36, 206, 255, 0.6)',
                              }}
                            />
                          </div>
                          <span className="mono" style={{ fontSize: 11.5, color: '#D5F8FF' }}>{xpPercent}%</span>
                        </div>
                        <div className="mono" style={{ fontSize: 11.5, color: '#C5D9F0', marginTop: 4 }}>
                          XP {currentXp.toLocaleString()} / {xpForNext.toLocaleString()}
                        </div>
                      </div>
                      <div
                        style={{
                          marginTop: 7,
                          display: 'inline-flex',
                          alignItems: 'center',
                          gap: 5,
                          padding: '4px 10px',
                          borderRadius: 8,
                          border: '1px solid rgba(163, 78, 255, 0.72)',
                          background: 'linear-gradient(90deg, rgba(121, 47, 255, 0.38), rgba(48, 11, 118, 0.56))',
                          color: '#F1F8FF',
                          fontSize: 12,
                          fontWeight: 600,
                        }}
                      >
                        <Shield size={12} color="#CF9AFF" /> {specialization}
                      </div>
                    </div>

                    <Link to="/achievements" className="lq-ref-counter-card">
                      <Award size={26} color="#FFD36A" />
                      <div>
                        <div style={{ fontSize: 11.5, color: '#C5D9F0' }}>Achievements</div>
                        <div className="mono" style={{ fontSize: 19, fontWeight: 700, lineHeight: 1.1 }}>{unlockedAchievements.length}</div>
                      </div>
                    </Link>

                    <Link to="/missions" className="lq-ref-counter-card">
                      <ScrollText size={26} color="#E6C38E" />
                      <div>
                        <div style={{ fontSize: 11.5, color: '#C5D9F0' }}>Active Quests</div>
                        <div className="mono" style={{ fontSize: 19, fontWeight: 700, lineHeight: 1.1 }}>{activeOrPending.length}</div>
                      </div>
                    </Link>
                  </div>

                  {/* Full-Body Character & Glowing Holographic Platform */}
                  <div className="lq-ref-stage-hero">
                    {performanceMode === 'high' ? (
                      <div style={{ width: '100%', height: '100%' }}>
                        <CharacterStage3DWrapper
                          gender={characterGender}
                          playerName={playerName}
                          playerClass={stats?.primaryClass || profile?.primaryClass}
                          level={level}
                          action={characterAction}
                          performanceMode="high"
                          reducedMotion={reducedMotion}
                          height={510}
                        />
                      </div>
                    ) : (
                      <>
                        <div className="lq-ref-platform" />
                        <img
                          src={artSrc}
                          alt={`${playerName} (${characterGender === 'female' ? 'Female' : 'Male'} Hunter)`}
                          className="lq-ref-stage-char"
                        />
                      </>
                    )}
                  </div>

                  {/* Minimal Bottom Character Toggle */}
                  <div className="lq-ref-stage-switch">
                    <button
                      type="button"
                      className={`lq-ref-mini-pill ${characterGender === 'male' ? 'active' : ''}`}
                      onClick={() => setCharacterGender('male', true)}
                    >
                      Male
                    </button>
                    <button
                      type="button"
                      className={`lq-ref-mini-pill ${characterGender === 'female' ? 'active' : ''}`}
                      onClick={() => setCharacterGender('female', true)}
                    >
                      Female
                    </button>
                    <button
                      type="button"
                      className={`lq-ref-mini-pill ${performanceMode === 'high' ? 'active' : ''}`}
                      onClick={() => setPerformanceMode(performanceMode === 'high' ? 'balanced' : 'high')}
                      title="Toggle between layered 2D Hunter art and interactive 3D orbit rig"
                    >
                      {performanceMode === 'high' ? '2D Art' : '3D Rig'}
                    </button>
                  </div>
                </section>

                {/* 3. RIGHT PANEL: Player Resources + 2x2 Quick Actions */}
                <section style={{ display: 'grid', gap: 12, alignContent: 'space-between' }}>
                  <div className="lq-ref-panel" style={{ display: 'grid', gap: 11 }}>
                    <div className="lq-ref-panel-head" style={{ marginBottom: 4 }}>
                      <h3 className="lq-ref-panel-title">Player Resources</h3>
                      <Link to="/physical" className="lq-ref-panel-link">Check-In</Link>
                    </div>
                    {resourceBars.map(({ label, val, iconColor, barColor, icon: Icon }) => (
                      <div key={label} className="lq-ref-bar-row">
                        <div className="lq-ref-bar-icon" style={{ color: iconColor, filter: `drop-shadow(0 0 5px ${iconColor}88)` }}>
                          <Icon size={16} />
                        </div>
                        <div>
                          <div className="lq-ref-bar-meta">
                            <span style={{ color: '#EAF6FF', fontWeight: 600 }}>{label}</span>
                            <strong className="mono" style={{ fontSize: 11.5, color: typeof val === 'number' ? '#EAF6FF' : '#7C98BA' }}>
                              {typeof val === 'number' ? `${val} / 100` : 'UNKNOWN'}
                            </strong>
                          </div>
                          <div className="lq-ref-bar-track">
                            <div
                              className="lq-ref-bar-fill"
                              style={{
                                width: `${typeof val === 'number' ? val : 0}%`,
                                background: barColor,
                                boxShadow: typeof val === 'number' ? `0 0 8px ${barColor}99` : 'none',
                              }}
                            />
                          </div>
                        </div>
                      </div>
                    ))}
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingTop: 10, borderTop: '1px solid rgba(18, 181, 255, 0.25)', fontSize: 13 }}>
                      <span style={{ color: '#C5D9F0' }}>Physical Condition</span>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
                        <svg width="38" height="18" viewBox="0 0 38 18" aria-hidden="true">
                          <polyline
                            fill="none"
                            stroke="#38E5A9"
                            strokeWidth="2"
                            points="0,10 8,10 12,2 17,16 21,6 25,10 38,10"
                          />
                        </svg>
                        <strong style={{ color: typeof resources.hp === 'number' ? '#38E5A9' : '#7C98BA', fontSize: 13.5 }}>
                          {typeof resources.hp === 'number' ? (resources.hp >= 65 ? 'Good' : 'Recovering') : 'Unassessed'}
                        </strong>
                      </span>
                    </div>
                  </div>

                  <div className="lq-ref-panel">
                    <div className="lq-ref-panel-head" style={{ marginBottom: 10 }}>
                      <h3 className="lq-ref-panel-title">Quick Actions</h3>
                    </div>
                    <div className="lq-ref-qa-grid">
                      <button type="button" className="lq-ref-qa-btn" onClick={handleStartDay} disabled={busy}>
                        <CalendarCheck size={24} />
                        <span>Start Day</span>
                      </button>
                      <button type="button" className="lq-ref-qa-btn" onClick={() => navigate('/career')}>
                        <FileCheck size={24} />
                        <span>Take Mock Test</span>
                      </button>
                      <button type="button" className="lq-ref-qa-btn" onClick={() => navigate('/physical')}>
                        <Dumbbell size={24} />
                        <span>Workout</span>
                      </button>
                      <button type="button" className="lq-ref-qa-btn" onClick={() => navigate('/syllabus')}>
                        <BookOpen size={24} />
                        <span>View Syllabus</span>
                      </button>
                    </div>
                  </div>
                </section>
              </div>

              {/* BOTTOM 3-PANEL DOCK */}
              <div className="lq-ref-bottom-grid">
                {/* Government Job Tracker */}
                <div className="lq-ref-panel">
                  <div className="lq-ref-panel-head" style={{ marginBottom: 8 }}>
                    <h3 className="lq-ref-panel-title" style={{ fontSize: 15 }}>Government Job Tracker – Tamil Nadu</h3>
                    <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                      <Link to="/reading-quests" className="lq-ref-panel-link" style={{ color: '#24CEFF' }}>Reading Quests</Link>
                      <Link to="/career" className="lq-ref-panel-link">View All <ChevronRight size={13} /></Link>
                    </div>
                  </div>
                  {tnJobs.length === 0 ? (
                    <p style={{ fontSize: 12.5, color: '#9FC0E3', margin: 0 }}>
                      No verified recruitments tracked yet. Add TNPSC, TNUSRB, TRB, MRB, SSC, or UPSC notices in Government Jobs.
                    </p>
                  ) : (
                    (() => {
                      const j = tnJobs[0];
                      return (
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                          <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                            <div
                              style={{
                                width: 42,
                                height: 42,
                                borderRadius: '50%',
                                flexShrink: 0,
                                display: 'grid',
                                placeItems: 'center',
                                border: '1.5px solid #38E5A9',
                                background: 'rgba(0, 143, 115, 0.2)',
                                color: '#38E5A9',
                                fontSize: 10.5,
                                fontWeight: 700,
                              }}
                            >
                              {String(j.board || 'TN').slice(0, 5)}
                            </div>
                            <div style={{ minWidth: 0 }}>
                              <div style={{ fontWeight: 700, fontSize: 13.5, color: '#FFD36A' }}>{j.recruitmentName}</div>
                              <div style={{ fontSize: 11.5, color: '#C5D9F0' }}>
                                {j.applicationStartDate && j.applicationEndDate
                                  ? `Apply: ${j.applicationStartDate} – ${j.applicationEndDate}`
                                  : (j.board || 'Details pending verification')}
                              </div>
                              <div style={{ fontSize: 11, color: '#91AAC8' }}>
                                {j.qualification ? `Qualification: ${j.qualification}` : 'Check official notification for criteria'}
                              </div>
                            </div>
                          </div>
                          <span className="badge badge-emerald" style={{ flexShrink: 0 }}>{j.applicationStatus || 'Tracked'}</span>
                        </div>
                      );
                    })()
                  )}
                </div>

                {/* Recent Achievements */}
                <div className="lq-ref-panel">
                  <div className="lq-ref-panel-head" style={{ marginBottom: 8 }}>
                    <h3 className="lq-ref-panel-title" style={{ fontSize: 15 }}>Recent Achievements</h3>
                    <Link to="/achievements" className="lq-ref-panel-link">View All <ChevronRight size={13} /></Link>
                  </div>
                  {unlockedAchievements.length === 0 ? (
                    <p style={{ fontSize: 12.5, color: '#9FC0E3', margin: 0 }}>
                      No achievements unlocked yet. Complete verified quests or workouts to earn badges.
                    </p>
                  ) : (
                    (() => {
                      const a = unlockedAchievements[0];
                      return (
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                          <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                            <Award size={32} color="#FFD36A" style={{ flexShrink: 0 }} />
                            <div style={{ minWidth: 0 }}>
                              <div style={{ fontWeight: 700, fontSize: 13, color: '#F1F8FF' }}>{a.name}</div>
                              <div style={{ fontSize: 11.5, color: '#91AAC8' }}>{a.description}</div>
                            </div>
                          </div>
                          {a.xpReward ? <strong className="mono" style={{ fontSize: 12.5, color: '#FFD36A', flexShrink: 0 }}>+{a.xpReward} XP</strong> : null}
                        </div>
                      );
                    })()
                  )}
                </div>

                {/* Upcoming Missions */}
                <div className="lq-ref-panel">
                  <div className="lq-ref-panel-head" style={{ marginBottom: 8 }}>
                    <h3 className="lq-ref-panel-title" style={{ fontSize: 15 }}>Upcoming Missions</h3>
                    <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                      <Link to="/schedule" className="lq-ref-panel-link" style={{ color: '#24CEFF' }}>Schedule</Link>
                      <Link to="/missions" className="lq-ref-panel-link">View All <ChevronRight size={13} /></Link>
                    </div>
                  </div>
                  {(topThree?.govExamTask || topThree?.academicOrTechTask || topThree?.personalDevTask) && (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 6, fontSize: 11 }}>
                      {topThree.govExamTask && <span className={`badge ${topThree.govDone ? 'badge-emerald' : 'badge-cyan'}`}>Gov: {topThree.govExamTask}</span>}
                      {topThree.academicOrTechTask && <span className={`badge ${topThree.academicDone ? 'badge-emerald' : ''}`}>Acad: {topThree.academicOrTechTask}</span>}
                      {topThree.personalDevTask && <span className={`badge ${topThree.personalDone ? 'badge-emerald' : 'badge-gold'}`}>Self: {topThree.personalDevTask}</span>}
                    </div>
                  )}
                  {activeOrPending.length === 0 ? (
                    <p style={{ fontSize: 12.5, color: '#9FC0E3', margin: 0 }}>
                      No active quests. Click <strong>Start Day</strong> to generate daily missions.
                    </p>
                  ) : (
                    <div style={{ display: 'grid', gap: 7 }}>
                      {activeOrPending.slice(0, 2).map((m) => (
                        <Link
                          key={m.id}
                          to={`/missions/${m.id}`}
                          style={{
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                            gap: 8,
                            fontSize: 12.5,
                            color: '#EAF6FF',
                            textDecoration: 'none',
                            padding: '3px 0',
                          }}
                        >
                          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 7, minWidth: 0, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                            <Target size={14} color="#24CEFF" style={{ flexShrink: 0 }} />
                            <span style={{ overflow: 'hidden', textOverflow: 'ellipsis' }}>{m.title}</span>
                          </span>
                          <strong className="mono" style={{ fontSize: 12, color: '#FFD36A', flexShrink: 0 }}>+{m.xpReward} XP</strong>
                        </Link>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>

            {/* 4. FAR-RIGHT CITADEL TOWER COLUMN */}
            <aside className="lq-ref-right-tower" aria-label="Next Level and Motivation">
              <div className="lq-ref-next-level">
                <div>
                  <div style={{ fontSize: 11.5, color: '#E2D0FF', fontFamily: 'var(--font-display)', fontWeight: 600 }}>Next Level in</div>
                  <div className="mono" style={{ fontSize: 18, fontWeight: 700, color: '#FFFFFF' }}>
                    {xpRemaining.toLocaleString()} <span style={{ fontSize: 11, color: '#CF9AFF' }}>XP</span>
                  </div>
                </div>
                <div className="lq-ref-lv-crest">
                  Lv.{level + 1}
                </div>
              </div>

              <div className="lq-ref-castle-card">
                <div className="lq-ref-quote-text">
                  Dream Big...
                  <br />
                  Prepare Hard...
                  <br />
                  Achieve Greater...
                </div>
              </div>

              <div className="lq-ref-violet-msg">
                Your Journey
                <br />
                Towards a
                <br />
                Government Job
                <br />
                Continues...
              </div>
            </aside>
          </div>

          {/* Below-the-fold Daily Campaign & Execution */}
          <div style={{ marginTop: 18, display: 'grid', gap: 14 }}>
            <DailyProgressWidget
              dailyCompleted={dailyQuests.filter((m) => m.status === 'COMPLETED').length}
              dailyTotal={dailyQuests.length}
              dailyXp={stats?.dailyXp ?? 0}
              onStartDay={handleStartDay}
              onEndDay={handleEndDay}
              onRefresh={loadDashboard}
              busy={busy}
            />

            <TodayTimetableWidget initialSchedule={todaySchedule} />

            {activeOrPending.length > 0 && (
              <section>
                <div className="card-header">
                  <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--blue)', display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Target size={17} /> Active Quest Execution
                  </h3>
                  <span className="badge badge-gold"><Flame size={12} /> Streak {stats?.currentStreak ?? 0}d</span>
                </div>
                <div className="grid-2">
                  {activeOrPending.slice(0, 4).map((m) => (
                    <MissionCard key={m.id} mission={m} onActivate={handleActivate} onComplete={handleComplete} />
                  ))}
                </div>
              </section>
            )}
          </div>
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
              <div><strong>XP Earned Today:</strong> <span className="mono" style={{ color: 'var(--emerald)' }}>+{dailyReportModal.xpEarned ?? 0} XP</span></div>
              <div><strong>Completed Missions:</strong> {dailyReportModal.completedMissionIds?.length ?? 0}</div>
              <div><strong>Missed / Remaining Missions:</strong> {dailyReportModal.missedMissionIds?.length ?? 0}</div>
              <div><strong>Productivity Rating:</strong> {dailyReportModal.productivityRating ?? 0}/100</div>
              <div>
                <strong>Suggestions:</strong>{' '}
                {Array.isArray(dailyReportModal.improvementSuggestions) && dailyReportModal.improvementSuggestions.length > 0
                  ? dailyReportModal.improvementSuggestions.join(' · ')
                  : (dailyReportModal.summaryNotes || 'Keep maintaining consistent verified progress.')}
              </div>
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
