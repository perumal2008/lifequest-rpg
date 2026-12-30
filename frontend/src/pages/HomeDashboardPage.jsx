import React, { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowRight,
  BarChart3,
  BookOpen,
  Bot,
  Brain,
  CalendarCheck,
  CalendarDays,
  CheckCircle2,
  ChevronRight,
  Crown,
  Dumbbell,
  Flame,
  GitBranch,
  Heart,
  HeartPulse,
  Play,
  Shield,
  Sparkles,
  Swords,
  Target,
  TrendingUp,
  Trophy,
  Zap,
} from 'lucide-react';
import CharacterStage3DWrapper from '../components/3d/CharacterStage3DWrapper';
import AppShell from '../components/AppShell';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { getSnapshot, saveSnapshot } from '../services/offlineDb';

const DIFFICULTY_COLORS = {
  EASY: '#22C55E',
  MEDIUM: '#F59E0B',
  HARD: '#EF4444',
  BOSS: '#A855F7',
  ADAPTIVE: '#A855F7',
  EXPERT: '#A855F7',
};

const ATTR_ICONS = {
  STRENGTH: Dumbbell,
  ACADEMIC_INTELLIGENCE: Brain,
  GENERAL_KNOWLEDGE: BookOpen,
  STAMINA: Heart,
  ENDURANCE: HeartPulse,
  AGILITY: Zap,
  DISCIPLINE: Shield,
  CONSISTENCY: Flame,
  COMMUNICATION: Sparkles,
};

function CircularProgressRing({ percent = 0, size = 84, stroke = 7, gradientId = 'lqRingGrad' }) {
  const clamped = Math.max(0, Math.min(100, Math.round(percent)));
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  const offset = c - (clamped / 100) * c;

  return (
    <div className="lq-dual-ring-wrap" style={{ width: size, height: size }}>
      <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} style={{ transform: 'rotate(-90deg)' }}>
        <defs>
          <linearGradient id={gradientId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="var(--cyan-accent)" />
            <stop offset="100%" stopColor="var(--primary-purple)" />
          </linearGradient>
        </defs>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke="var(--glass-border)"
          strokeWidth={stroke}
          opacity={0.45}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={`url(#${gradientId})`}
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={c}
          strokeDashoffset={offset}
          style={{ transition: 'stroke-dashoffset 0.55s ease' }}
        />
      </svg>
      <span className="lq-dual-ring-label" style={{ fontSize: size < 80 ? 15 : 17 }}>{clamped}%</span>
    </div>
  );
}

export default function HomeDashboardPage() {
  const navigate = useNavigate();
  const { isOnline } = useOffline();
  const { theme } = useTheme();
  const { addToast } = useToast();
  const {
    refreshGameHud,
    setHudStats,
    setHudProfile,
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
  const [missions, setMissions] = useState([]);
  const [achievements, setAchievements] = useState([]);
  const [todaySchedule, setTodaySchedule] = useState(null);
  const [skillsProgress, setSkillsProgress] = useState(null);
  const [customTrees, setCustomTrees] = useState([]);
  const [analytics, setAnalytics] = useState(null);
  const [weeklyReport, setWeeklyReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [isCachedView, setIsCachedView] = useState(false);
  const [cachedAt, setCachedAt] = useState(null);

  const loadDashboard = async () => {
    const toList = (val) => (Array.isArray(val) ? val : Array.isArray(val?.content) ? val.content : []);
    const applyCachedSnapshot = (cached) => {
      if (!cached?.data) return false;
      const d = cached.data;
      setStats(d.stats);
      setProfileView(d.profileView);
      setAttributes(toList(d.attributes));
      setMissions(toList(d.missions));
      setAchievements(toList(d.achievements));
      setSkillsProgress(d.skillsProgress || null);
      setCustomTrees(toList(d.customTrees));
      setAnalytics(d.analytics || null);
      setWeeklyReport(d.weeklyReport || null);
      if (d.schedule) setTodaySchedule(d.schedule);
      setIsCachedView(true);
      setCachedAt(cached.cachedAt || null);
      setLoading(false);
      return true;
    };

    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      const cached = await getSnapshot('dashboard');
      if (applyCachedSnapshot(cached)) return;
    }

    try {
      const bootRes = await apiClient.get('/player/dashboard-bootstrap');
      const boot = bootRes.data?.data;
      if (boot?.stats) {
        setStats(boot.stats);
        setProfileView(boot.profileView || null);
        setHudStats(boot.stats);
        if (boot.profileView) setHudProfile(boot.profileView);
        if (boot.schedule) setTodaySchedule(boot.schedule);
        setLoading(false);
      } else {
        const [sRes, pRes] = await Promise.all([apiClient.get('/player/stats'), apiClient.get('/player/profile')]);
        setStats(sRes.data?.data || null);
        setProfileView(pRes.data?.data || null);
        setLoading(false);
      }

      const [mRes, aRes, skRes, ctRes, achRes, anRes, wkRes] = await Promise.allSettled([
        apiClient.get('/missions?size=80'),
        apiClient.get('/player/attributes'),
        apiClient.get('/skills/progress'),
        apiClient.get('/skill-trees?includeArchived=false'),
        apiClient.get('/achievements'),
        apiClient.get('/reports/analytics'),
        apiClient.get('/reports/weekly'),
      ]);

      const nextMissions = mRes.status === 'fulfilled' ? toList(mRes.value.data?.data) : [];
      const nextAttrs = aRes.status === 'fulfilled' ? toList(aRes.value.data?.data) : [];
      const nextSkillsProg = skRes.status === 'fulfilled' ? (skRes.value.data?.data || null) : null;
      const nextTrees = ctRes.status === 'fulfilled' ? toList(ctRes.value.data?.data?.trees) : [];
      const nextAch = achRes.status === 'fulfilled' ? toList(achRes.value.data?.data) : [];
      const nextAnalytics = anRes.status === 'fulfilled' ? (anRes.value.data?.data || null) : null;
      const nextWeekly = wkRes.status === 'fulfilled' ? (wkRes.value.data?.data || null) : null;

      setMissions(nextMissions);
      setAttributes(nextAttrs);
      setSkillsProgress(nextSkillsProg);
      setCustomTrees(nextTrees);
      setAchievements(nextAch);
      setAnalytics(nextAnalytics);
      setWeeklyReport(nextWeekly);
      setIsCachedView(false);
      setCachedAt(null);

      await saveSnapshot('dashboard', {
        stats: boot?.stats || null,
        profileView: boot?.profileView || null,
        attributes: nextAttrs,
        missions: nextMissions,
        achievements: nextAch,
        skillsProgress: nextSkillsProg,
        customTrees: nextTrees,
        analytics: nextAnalytics,
        weeklyReport: nextWeekly,
        schedule: boot?.schedule || null,
      });
    } catch (err) {
      const cached = await getSnapshot('dashboard');
      if (!applyCachedSnapshot(cached)) {
        addToast(extractErrorMessage(err), 'error');
        setLoading(false);
      }
    }
  };

  useEffect(() => {
    loadDashboard();
    const onRetry = () => loadDashboard();
    const onSyncComplete = () => loadDashboard();
    window.addEventListener('lifequest:retry-connection', onRetry);
    window.addEventListener('lifequest:sync-complete', onSyncComplete);
    return () => {
      window.removeEventListener('lifequest:retry-connection', onRetry);
      window.removeEventListener('lifequest:sync-complete', onSyncComplete);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleActivate = async (missionId) => {
    setBusy(true);
    try {
      await apiClient.post(`/missions/${missionId}/activate`);
      addToast('Quest activated in your HUD.', 'success');
      await loadDashboard();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const level = stats?.level || 1;
  const currentXp = stats?.currentLevelXp ?? 0;
  const xpForNext = stats?.xpForNextLevel || 500;
  const xpPercent = Math.min(100, Math.round(stats?.levelProgressPercentage ?? ((currentXp / Math.max(1, xpForNext)) * 100)));
  const remainingXp = Math.max(0, xpForNext - currentXp);
  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Hunter';
  const themeCharSrc = `/assets/themes/${theme === 'light' || theme === 'green' || theme === 'fire' ? theme : 'dark'}/character.png`;
  const artSrc = characterGender === 'female' ? '/art/hunter-female.jpg' : themeCharSrc;

  // Prioritize assessed attributes (numeric score) first, without inventing fake numbers
  const topAttributes = useMemo(() => {
    const sorted = [...attributes].sort((a, b) => {
      const aHas = typeof a.currentScore === 'number' ? 1 : 0;
      const bHas = typeof b.currentScore === 'number' ? 1 : 0;
      if (aHas !== bHas) return bHas - aHas;
      return (b.currentScore ?? 0) - (a.currentScore ?? 0);
    });
    return sorted.slice(0, 5);
  }, [attributes]);

  // Today's Progress from real schedule or missions
  const schedProgress = todaySchedule?.dailyProgress;
  const hasScheduleQuests = (schedProgress?.questCount || 0) > 0;
  const completedToday = hasScheduleQuests
    ? (schedProgress.completedCount || 0)
    : missions.filter((m) => m.status === 'COMPLETED').length;
  const pendingToday = hasScheduleQuests
    ? Math.max(0, (schedProgress.questCount || 0) - (schedProgress.completedCount || 0) - (schedProgress.missedCount || 0))
    : missions.filter((m) => m.status === 'AVAILABLE' || m.status === 'ACTIVE' || m.status === 'PENDING').length;
  const missedToday = hasScheduleQuests ? (schedProgress.missedCount || 0) : 0;
  const todayPercent = hasScheduleQuests
    ? (schedProgress.completionPercent ?? 0)
    : (completedToday + pendingToday > 0 ? Math.round((completedToday / (completedToday + pendingToday)) * 100) : 0);

  // Recommended Missions (backend MissionStatus uses AVAILABLE & ACTIVE)
  const recommendedMissions = useMemo(
    () =>
      missions
        .filter((m) => m.status === 'ACTIVE' || m.status === 'AVAILABLE' || m.status === 'PENDING' || m.status === 'IN_PROGRESS')
        .sort((a, b) => (a.status === 'ACTIVE' ? -1 : 1) - (b.status === 'ACTIVE' ? -1 : 1))
        .slice(0, 4),
    [missions]
  );

  // Skill Tree summary: pick custom tree with progress if available, otherwise standard Skill Catalog progress
  const skillSummary = useMemo(() => {
    const customStats = customTrees.map((t) => {
      const nodes = (t.branches || []).flatMap((b) => b.nodes || []);
      const done = nodes.filter((n) => n.status === 'COMPLETED' || n.status === 'MASTERED').length;
      return { name: t.name, done, total: nodes.length };
    });
    const activeCustom = customStats.find((c) => c.done > 0) || customStats[0] || null;
    const stdDone = skillsProgress?.totalUnlocked || 0;
    const stdTotal = skillsProgress?.totalSkills || 76;

    if (activeCustom && (activeCustom.done > 0 || stdDone === 0) && activeCustom.total > 0) {
      return {
        name: activeCustom.name,
        done: activeCustom.done,
        total: activeCustom.total,
        percent: Math.round((activeCustom.done / activeCustom.total) * 100),
      };
    }
    return {
      name: 'Core Hunter Skill Trees',
      done: stdDone,
      total: stdTotal,
      percent: stdTotal > 0 ? Math.round((stdDone / stdTotal) * 100) : 0,
    };
  }, [customTrees, skillsProgress]);

  // Weekly Stats mapped accurately to WeeklyReport.java fields (missionsCompleted, xpEarned, workoutsCompleted, completionRate)
  const xpTrend = Array.isArray(analytics?.xpTrend14Days) ? analytics.xpTrend14Days.slice(-7) : [];
  const weeklyXpTotal = weeklyReport?.xpEarned ?? xpTrend.reduce((sum, d) => sum + (d.xp || 0), 0);
  const weeklyQuestsCount = weeklyReport?.missionsCompleted ?? stats?.completedMissions ?? 0;
  const weeklyWorkoutsCount = weeklyReport?.workoutsCompleted ?? analytics?.workoutsCompleted ?? 0;
  const weeklySuccessRate = Math.round(weeklyReport?.completionRate ?? todayPercent);

  const sparkPoints = useMemo(() => {
    const pts = xpTrend.length > 0 ? xpTrend.map((d) => d.xp || 0) : [0, 0, 0, 0, 0, 0, 0];
    const maxVal = Math.max(10, ...pts);
    return pts
      .map((val, idx) => {
        const x = pts.length === 1 ? 140 : Math.round((idx / (pts.length - 1)) * 280);
        const y = Math.round(54 - (val / maxVal) * 42);
        return `${x},${y}`;
      })
      .join(' ');
  }, [xpTrend]);

  // Daily Intelligence Report derived honestly from backend reports & schedule
  const goingWell = [];
  if (completedToday > 0) goingWell.push(`Completed ${completedToday} quest/schedule task${completedToday > 1 ? 's' : ''} today.`);
  if ((stats?.currentStreak || 0) > 0) goingWell.push(`Active ${stats.currentStreak}-day consistency streak maintained.`);
  if (weeklyReport?.biggestImprovement) goingWell.push(`Strongest domain: ${weeklyReport.biggestImprovement}.`);
  if (weeklyWorkoutsCount > 0) goingWell.push(`${weeklyWorkoutsCount} physical training session${weeklyWorkoutsCount > 1 ? 's' : ''} logged this week.`);

  const needsImprovement = [];
  if (pendingToday > 0) needsImprovement.push(`${pendingToday} pending task${pendingToday > 1 ? 's' : ''} waiting for completion.`);
  if (missedToday > 0) needsImprovement.push(`${missedToday} scheduled block${missedToday > 1 ? 's' : ''} missed today.`);
  if (weeklyReport?.weakestArea) needsImprovement.push(`Needs attention: ${weeklyReport.weakestArea}.`);
  if (topAttributes.every((a) => typeof a.currentScore !== 'number')) {
    needsImprovement.push('Complete an attribute baseline assessment to unlock stat scores.');
  }

  const topPriority = pendingToday > 0
    ? recommendedMissions[0]?.title || 'Complete your next active quest'
    : (weeklyReport?.nextWeekRecommendations?.[0] || 'Review your daily schedule and plan your next study block.');

  const nextActionRoute = pendingToday > 0 ? '/missions' : '/schedule';
  const nextActionLabel = pendingToday > 0 ? 'Open Quests' : 'Open Schedule';

  return (
    <AppShell title="Hunter Dashboard" hideRightPanel>
      {loading && !stats ? (
        <PageLoading
          title="Synchronizing Hunter System…"
          subtitle="Loading character stats, attributes, missions, and active quests."
          cards={4}
        />
      ) : !stats ? (
        <div style={{ maxWidth: 680, margin: '24px auto' }}>
          <ConnectionError onRetry={loadDashboard} retrying={loading} />
        </div>
      ) : (
        <div className="lq-dual-dashboard">
          {isCachedView && (
            <div className="lq-cached-banner" role="status">
              <span>Cached offline view</span>
              {cachedAt && <span>· Saved {new Date(cachedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>}
            </div>
          )}
          {/* TOP HERO ROW: Left Integrated Character + Character Level + Attributes + Today's Progress */}
          <section className="lq-rpg-stage" aria-label="Hunter Character Showcase">
            {/* 1. Left Integrated Character Showcase */}
            <div className="lq-rpg-center-hero">
              <div className="lq-rpg-hero-aura" aria-hidden="true" />
              <div className="lq-rpg-energy-ring" aria-hidden="true" />
              <div className="lq-rpg-char-figure lq-char-awakening">
                {performanceMode === 'high' ? (
                  <div style={{ width: '100%', height: 235 }}>
                    <CharacterStage3DWrapper
                      gender={characterGender}
                      playerName={playerName}
                      playerClass={stats?.primaryClass || profileView?.profile?.primaryClass}
                      level={level}
                      action={characterAction}
                      performanceMode="high"
                      reducedMotion={reducedMotion}
                    />
                  </div>
                ) : (
                  <img src={artSrc} alt={`${playerName} Hunter Avatar`} />
                )}
              </div>

              <div className="lq-rpg-char-controls">
                <strong style={{ fontFamily: 'var(--font-display)', fontSize: 13.5, color: 'var(--text-primary)' }}>
                  {playerName}
                </strong>
                <button
                  type="button"
                  className="btn btn-sm"
                  style={{ padding: '2px 8px', fontSize: 11 }}
                  onClick={() => setCharacterGender(characterGender === 'male' ? 'female' : 'male')}
                  title="Switch character model"
                >
                  {characterGender === 'male' ? '♂' : '♀'}
                </button>
                <button
                  type="button"
                  className="btn btn-sm"
                  style={{ padding: '2px 8px', fontSize: 11 }}
                  onClick={() => setPerformanceMode(performanceMode === 'high' ? 'balanced' : 'high')}
                  title="Toggle 2D Portrait / 3D Model"
                >
                  {performanceMode === 'high' ? '2D' : '3D'}
                </button>
              </div>
            </div>

            {/* 2. Character Level & XP Card */}
            <div className="lq-dual-card" style={{ justifyContent: 'center' }}>
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <Crown size={16} color="var(--primary-purple)" /> Character Level
                </span>
                <span className="badge badge-arcane">{stats?.rank || 'E-Rank'}</span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12, margin: '4px 0' }}>
                <div
                  style={{
                    width: 52,
                    height: 52,
                    borderRadius: 12,
                    display: 'grid',
                    placeItems: 'center',
                    background: 'linear-gradient(135deg, rgba(147, 51, 234, 0.34), rgba(34, 211, 238, 0.24))',
                    border: '1px solid var(--glass-highlight-border)',
                    boxShadow: 'var(--shadow-purple)',
                    flexShrink: 0,
                  }}
                >
                  <img src="/assets/crystal-emblem.svg" alt="Hunter Rank Emblem" style={{ width: 34, height: 34, display: 'block' }} />
                </div>
                <div>
                  <div style={{ fontFamily: 'var(--font-hud)', fontSize: 28, fontWeight: 800, lineHeight: 1 }}>
                    Lv. {level}
                  </div>
                  <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', marginTop: 4 }}>
                    Next level in {remainingXp.toLocaleString()} XP
                  </div>
                </div>
              </div>
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11.5, marginBottom: 5 }}>
                  <span className="mono">XP {currentXp.toLocaleString()} / {xpForNext.toLocaleString()}</span>
                  <strong className="mono">{xpPercent}%</strong>
                </div>
                <div className="lq-dual-xp-track">
                  <div className="lq-dual-xp-fill" style={{ width: `${xpPercent}%` }} />
                </div>
              </div>
            </div>

            {/* 3. Character Attributes Card */}
            <div className="lq-dual-card">
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <Sparkles size={15} color="var(--cyan-accent)" /> Attributes
                </span>
                <Link to="/attributes" style={{ fontSize: 12, fontWeight: 600 }}>
                  More <ChevronRight size={13} style={{ verticalAlign: 'middle' }} />
                </Link>
              </div>
              {topAttributes.length === 0 ? (
                <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                  No attribute assessments yet. <Link to="/attributes">Assess now</Link>
                </div>
              ) : (
                <div style={{ display: 'grid', gap: 7 }}>
                  {topAttributes.map((attr) => {
                    const Icon = ATTR_ICONS[attr.attributeKey] || Target;
                    const hasScore = typeof attr.currentScore === 'number';
                    return (
                      <Link
                        key={attr.attributeKey || attr.displayName}
                        to={attr.attributeKey ? `/attributes?detail=${attr.attributeKey}` : '/attributes'}
                        style={{ textDecoration: 'none', display: 'block' }}
                      >
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 12, marginBottom: 2, gap: 6 }}>
                          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: 'var(--text-primary)' }}>
                            <Icon size={13} color="var(--text-accent-cyan)" />
                            {attr.displayName}
                          </span>
                          {hasScore ? (
                            <strong className="mono" style={{ fontSize: 12, color: 'var(--text-primary)' }}>{attr.currentScore}</strong>
                          ) : (
                            <span style={{ fontSize: 11, color: 'var(--text-muted)', whiteSpace: 'nowrap' }}>Unassessed</span>
                          )}
                        </div>
                        <div className="attr-bar-track">
                          <div className="attr-bar-fill" style={{ width: `${hasScore ? Math.min(100, attr.currentScore) : 0}%` }} />
                        </div>
                      </Link>
                    );
                  })}
                </div>
              )}
            </div>

            {/* 4. Today's Progress Card */}
            <div className="lq-dual-card" style={{ justifyContent: 'center' }}>
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <CalendarCheck size={16} color="var(--cyan-accent)" /> Today&apos;s Progress
                </span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                <CircularProgressRing percent={todayPercent} size={86} stroke={7} gradientId="todayRingGrad" />
                <div style={{ display: 'grid', gap: 7, fontSize: 12.5 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <CheckCircle2 size={14} color="#22C55E" />
                    <span>{completedToday} Completed</span>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Target size={14} color="var(--cyan-accent)" />
                    <span>{pendingToday} Pending</span>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <AlertTriangle size={14} color="#EF4444" />
                    <span>{missedToday} Missed</span>
                  </div>
                </div>
              </div>
            </div>
          </section>

          {/* MIDDLE ROW: Daily Intelligence Report + Recommended Missions */}
          <div className="lq-dual-mid-row">
            <section className="lq-dual-card ai-holo-panel">
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <Bot size={17} color="var(--primary-purple)" /> Daily Intelligence Report
                </span>
                <Link to="/ai" style={{ fontSize: 12, fontWeight: 600 }}>Open AI Mentor</Link>
              </div>

              <div className="grid-2" style={{ gap: 14 }}>
                <div>
                  <div style={{ fontSize: 12.5, fontWeight: 700, color: '#22C55E', marginBottom: 6 }}>
                    What&apos;s Going Well?
                  </div>
                  {goingWell.length === 0 ? (
                    <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                      Complete a daily activity or quest to generate live highlights.
                    </div>
                  ) : (
                    <ul style={{ margin: 0, paddingLeft: 16, display: 'grid', gap: 5, fontSize: 12.5, color: 'var(--text-secondary)' }}>
                      {goingWell.map((item, i) => <li key={i}>{item}</li>)}
                    </ul>
                  )}
                </div>

                <div>
                  <div style={{ fontSize: 12.5, fontWeight: 700, color: '#F59E0B', marginBottom: 6 }}>
                    What Needs Improvement?
                  </div>
                  {needsImprovement.length === 0 ? (
                    <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                      All tracked daily targets are on schedule.
                    </div>
                  ) : (
                    <ul style={{ margin: 0, paddingLeft: 16, display: 'grid', gap: 5, fontSize: 12.5, color: 'var(--text-secondary)' }}>
                      {needsImprovement.map((item, i) => <li key={i}>{item}</li>)}
                    </ul>
                  )}
                </div>
              </div>

              <div
                style={{
                  marginTop: 'auto',
                  padding: '10px 12px',
                  borderRadius: 12,
                  background: 'var(--glass-secondary)',
                  border: '1px solid var(--glass-border)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 12,
                  flexWrap: 'wrap',
                }}
              >
                <div>
                  <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--gold)', textTransform: 'uppercase' }}>
                    Top Priority
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-primary)', fontWeight: 600 }}>
                    {topPriority}
                  </div>
                </div>
                <button
                  type="button"
                  className="lq-btn-rpg-primary"
                  onClick={() => navigate(nextActionRoute)}
                >
                  <span>{nextActionLabel}</span>
                  <ArrowRight size={14} />
                </button>
              </div>
            </section>

            <section className="lq-dual-card">
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <Swords size={17} color="var(--primary-purple)" /> Recommended Missions
                </span>
                <Link to="/missions" style={{ fontSize: 12, fontWeight: 600 }}>View All</Link>
              </div>

              {recommendedMissions.length === 0 ? (
                <div style={{ fontSize: 12.5, color: 'var(--text-muted)', padding: '12px 0' }}>
                  No active or available quests right now.{' '}
                  <Link to="/missions">Generate skill-linked quests</Link>.
                </div>
              ) : (
                <div style={{ display: 'grid', gap: 10 }}>
                  {recommendedMissions.map((m) => {
                    const diffKey = (m.difficulty || 'MEDIUM').toUpperCase();
                    const diffColor = DIFFICULTY_COLORS[diffKey] || '#F59E0B';
                    const isAvailable = m.status === 'AVAILABLE' || m.status === 'PENDING';
                    return (
                      <div key={m.id} className="lq-dual-mission-row">
                        <div style={{ minWidth: 0 }}>
                          <div style={{ fontWeight: 700, fontSize: 13.5, color: 'var(--text-primary)' }}>
                            {m.title}
                          </div>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
                            {m.category && (
                              <span className="badge badge-cyan" style={{ fontSize: 10.5 }}>
                                {m.category}
                              </span>
                            )}
                            <span className="lq-diff-badge" style={{ background: diffColor }}>
                              {diffKey}
                            </span>
                          </div>
                        </div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexShrink: 0 }}>
                          <span className="mono" style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--text-accent-cyan)' }}>
                            +{m.xpReward || 0} XP
                          </span>
                          {isAvailable ? (
                            <button
                              type="button"
                              className="lq-btn-rpg-primary"
                              disabled={busy || !isOnline}
                              onClick={() => handleActivate(m.id)}
                            >
                              <Play size={12} /> Add
                            </button>
                          ) : (
                            <button
                              type="button"
                              className="lq-btn-rpg-primary"
                              onClick={() => navigate('/missions')}
                            >
                              View
                            </button>
                          )}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>
          </div>

          {/* BOTTOM ROW: Skill Tree Progress + Weekly Stats + Quick Access (Exact 3-Card Reference Row) */}
          <div className="lq-dual-bot-row">
            <section className="lq-dual-card">
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <GitBranch size={16} color="var(--primary-purple)" /> Skill Tree Progress
                </span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                <CircularProgressRing percent={skillSummary.percent} size={84} stroke={7} gradientId="skillRingGrad" />
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div style={{ fontWeight: 700, fontSize: 14.5, color: 'var(--text-primary)' }}>
                    {skillSummary.name}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)', margin: '3px 0 8px' }}>
                    {skillSummary.done} / {skillSummary.total} Skills Unlocked
                  </div>
                  <button
                    type="button"
                    className="lq-btn-rpg-primary"
                    onClick={() => navigate('/skills')}
                  >
                    <span>View Tree</span>
                    <ArrowRight size={13} />
                  </button>
                </div>
              </div>
            </section>

            <section className="lq-dual-card">
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <BarChart3 size={16} color="var(--cyan-accent)" /> Weekly Stats
                </span>
                <Link to="/analytics" style={{ fontSize: 12, fontWeight: 600 }}>Details</Link>
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, minmax(0, 1fr))', gap: 6, textAlign: 'center' }}>
                <div>
                  <div className="mono" style={{ fontSize: 17, fontWeight: 800 }}>{weeklyQuestsCount}</div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Quests</div>
                </div>
                <div>
                  <div className="mono" style={{ fontSize: 17, fontWeight: 800, color: 'var(--text-accent-cyan)' }}>{weeklyXpTotal}</div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>XP</div>
                </div>
                <div>
                  <div className="mono" style={{ fontSize: 17, fontWeight: 800 }}>{weeklyWorkoutsCount}</div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Workouts</div>
                </div>
                <div>
                  <div className="mono" style={{ fontSize: 17, fontWeight: 800, color: '#22C55E' }}>{weeklySuccessRate}%</div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Success</div>
                </div>
              </div>
              <svg viewBox="0 0 280 60" style={{ width: '100%', height: 56, overflow: 'visible' }} aria-label="Weekly XP trend">
                <polyline
                  fill="none"
                  stroke="var(--cyan-accent)"
                  strokeWidth="2.5"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  points={sparkPoints}
                />
              </svg>
            </section>

            <section className="lq-dual-card">
              <div className="lq-dual-card-head">
                <span className="lq-dual-card-title">
                  <TrendingUp size={16} color="var(--gold)" /> Quick Access
                </span>
              </div>
              <div className="lq-dual-quick-grid">
                <button type="button" className="lq-dual-quick-btn" onClick={() => navigate('/schedule')}>
                  <CalendarDays size={22} color="var(--cyan-accent)" />
                  <span>View Schedule</span>
                </button>
                <button type="button" className="lq-dual-quick-btn" onClick={() => navigate('/physical')}>
                  <Dumbbell size={22} color="#22C55E" />
                  <span>Start Workout</span>
                </button>
                <button type="button" className="lq-dual-quick-btn" onClick={() => navigate('/ai')}>
                  <Bot size={22} color="var(--primary-purple)" />
                  <span>Open AI Mentor</span>
                </button>
                <button type="button" className="lq-dual-quick-btn" onClick={() => navigate('/achievements')}>
                  <Trophy size={22} color="var(--gold)" />
                  <span>View Achievements</span>
                </button>
              </div>
            </section>
          </div>
        </div>
      )}
    </AppShell>
  );
}
