import React, { useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  Award,
  Calendar,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  Dumbbell,
  Flame,
  Pause,
  Play,
  SkipForward,
  Timer,
  TrendingUp,
} from 'lucide-react';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const SECTOR_BY_FOCUS = {
  PUSH: 'PUSH',
  PULL_BACK: 'PULL',
  LOWER_BODY: 'LEGS',
  CORE: 'CORE',
  FULL_BODY: 'FULL_BODY',
  CARDIO_CORE: 'CARDIO',
  ACTIVE_RECOVERY: 'RECOVERY',
  REST: 'REST',
};

export default function TodayTrainingSection() {
  const { addToast } = useToast();
  const { refreshGameHud, setHudStats, showReward } = useGameUi();

  const [subTab, setSubTab] = useState('TODAY');
  const [data, setData] = useState(null);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [expandedCode, setExpandedCode] = useState(null);
  const [setInputs, setSetInputs] = useState({});
  const [restSecondsLeft, setRestSecondsLeft] = useState(0);
  const [rpe, setRpe] = useState(6);
  const [sessionNotes, setSessionNotes] = useState('');
  const [resistanceInputs, setResistanceInputs] = useState({});
  const [rotationDraft, setRotationDraft] = useState([]);
  const [busy, setBusy] = useState(false);

  const [assessment, setAssessment] = useState({
    equipmentPreference: 'NO_EQUIPMENT',
    availableEquipment: [],
    hasSafePullupBar: false,
    hasStableChair: false,
    hasMat: false,
    availableDaysPerWeek: 4,
    availableMinutesPerDay: 30,
    trainingGoals: 'Strength, stamina, endurance & mobility at home',
    limitations: '',
    baselinePushups: '',
    baselineSquats: '',
    baselinePlankSeconds: '',
    baselineWalkMinutes: '',
  });

  const load = async () => {
    setLoading(true);
    try {
      const [dRes, hRes] = await Promise.all([
        apiClient.get('/training/dashboard'),
        apiClient.get('/training/history'),
      ]);
      const d = dRes.data?.data || {};
      setData(d);
      setHistory(Array.isArray(hRes.data?.data) ? hRes.data.data : []);
      setRotationDraft((d.weeklyCalendar || []).map((day) => ({
        day: day.day,
        sector: day.sector || SECTOR_BY_FOCUS[day.focusType] || 'REST',
        startTime: day.startTime || '',
      })));
      if (d.progressState) {
        const persistedEquipment = d.progressState.availableEquipment;
        const savedEquipment = Array.isArray(persistedEquipment) && persistedEquipment.length > 0
          ? persistedEquipment
          : [
            d.progressState.hasSafePullupBar && 'PULLUP_BAR',
            d.progressState.hasStableChair && 'STABLE_CHAIR',
            d.progressState.hasMat && 'MAT',
          ].filter(Boolean);
        setAssessment({
          equipmentPreference: savedEquipment.length && !persistedEquipment?.length
            ? 'MINIMAL'
            : (d.progressState.equipmentPreference || 'NO_EQUIPMENT'),
          availableEquipment: savedEquipment,
          hasSafePullupBar: Boolean(d.progressState.hasSafePullupBar),
          hasStableChair: Boolean(d.progressState.hasStableChair),
          hasMat: Boolean(d.progressState.hasMat),
          availableDaysPerWeek: d.progressState.availableDaysPerWeek || 4,
          availableMinutesPerDay: d.progressState.availableMinutesPerDay || 30,
          trainingGoals: d.progressState.trainingGoals || '',
          limitations: d.progressState.limitations === 'None reported' ? '' : (d.progressState.limitations || ''),
          baselinePushups: d.progressState.baselinePushups ?? '',
          baselineSquats: d.progressState.baselineSquats ?? '',
          baselinePlankSeconds: d.progressState.baselinePlankSeconds ?? '',
          baselineWalkMinutes: d.progressState.baselineWalkMinutes ?? '',
        });
      }
      if (d.stats) setHudStats(d.stats);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (restSecondsLeft <= 0) return undefined;
    const t = setTimeout(() => setRestSecondsLeft((s) => Math.max(0, s - 1)), 1000);
    return () => clearTimeout(t);
  }, [restSecondsLeft]);

  const handleWarmup = async () => {
    const sid = data?.todaySession?.id;
    if (!sid) return;
    setBusy(true);
    try {
      await apiClient.post(`/training/sessions/${sid}/warmup`);
      const noXpRecovery = ['REST', 'ACTIVE_RECOVERY'].includes(data?.todaySession?.focusType);
      addToast(noXpRecovery
        ? 'Recovery warm-up logged; no XP is awarded for recovery.'
        : 'Warm-up logged. Workout XP is awarded only after a valid full session is completed.', 'info');
      await load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handlePauseResume = async () => {
    const sid = data?.todaySession?.id;
    if (!sid || busy) return;
    const action = data.todaySession.status === 'PAUSED' ? 'resume' : 'pause';
    setBusy(true);
    try {
      await apiClient.post(`/training/sessions/${sid}/${action}`);
      addToast(action === 'pause' ? 'Workout paused; your progress is saved.' : 'Workout resumed.', 'success');
      await load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleSelectSector = async (sector, difficultyTier = data?.todaySession?.difficultyTier) => {
    const status = data?.todaySession?.status;
    if (status === 'IN_PROGRESS' || status === 'COMPLETED' || busy) return;
    setBusy(true);
    try {
      await apiClient.put('/training/today/selection', { sector, difficultyTier });
      addToast(`Today's training selection saved: ${sector}${difficultyTier ? ` · ${difficultyTier}` : ''}.`, 'success');
      await load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleLogSet = async (ex) => {
    const sid = data?.todaySession?.id;
    const raw = setInputs[ex.exerciseCode];
    const value = Number(raw || ex.targetMinReps || 1);
    if (!sid || value <= 0) {
      addToast('Enter actual completed reps/seconds (> 0).', 'error');
      return;
    }
    setBusy(true);
    try {
      const res = await apiClient.post(`/training/sessions/${sid}/exercises/${ex.exerciseCode}/set`, {
        value,
        resistance: resistanceInputs[ex.exerciseCode] || '',
      });
      const payload = res.data?.data || {};
      if (ex.restSeconds > 0) setRestSecondsLeft(ex.restSeconds);
      if (payload.newPersonalRecord) {
        showReward({
          cyan: true,
          badge: 'VERIFIED PERSONAL RECORD · XP PENDING',
          title: `${ex.name}: ${value} ${ex.unit}`,
          subtitle: 'The record is saved. Any workout XP is awarded only after valid session completion.',
          xp: 0,
        });
      } else {
        addToast(`Set recorded (${value} ${ex.unit}). Workout XP is pending full session completion.`, 'info');
      }
      setSetInputs((prev) => ({ ...prev, [ex.exerciseCode]: '' }));
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleSkip = async (ex) => {
    const sid = data?.todaySession?.id;
    if (!sid || busy) return;
    setBusy(true);
    try {
      await apiClient.post(`/training/sessions/${sid}/exercises/${ex.exerciseCode}/skip`);
      addToast(`Skipped ${ex.name} (0 XP).`, 'info');
      await load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleCompleteWorkout = async () => {
    const sid = data?.todaySession?.id;
    if (!sid) return;
    setBusy(true);
    try {
      const res = await apiClient.post(`/training/sessions/${sid}/complete`, {
        perceivedEffort: Number(rpe),
        notes: sessionNotes,
      });
      const payload = res.data?.data || {};
      if (payload.stats) setHudStats(payload.stats);
      showReward({
        cyan: true,
        badge: `WORKOUT COMPLETED! +${payload.xpAwarded || 0} XP`,
        title: payload.session?.sessionTitle || 'Training Complete',
        subtitle: payload.advancements?.length
          ? payload.advancements.join(' · ')
          : 'Great consistency! Recorded to XP history and muscle tracker.',
        xp: payload.xpAwarded || 0,
        achievements: payload.newlyUnlockedAchievements || [],
      });
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleSaveAssessment = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const numOrNull = (v) => (v === '' || v === null || v === undefined ? null : Number(v));
      const res = await apiClient.post('/training/assessment', {
        ...assessment,
        availableDaysPerWeek: Number(assessment.availableDaysPerWeek),
        availableMinutesPerDay: Number(assessment.availableMinutesPerDay),
        baselinePushups: numOrNull(assessment.baselinePushups),
        baselineSquats: numOrNull(assessment.baselineSquats),
        baselinePlankSeconds: numOrNull(assessment.baselinePlankSeconds),
        baselineWalkMinutes: numOrNull(assessment.baselineWalkMinutes),
      });
      const xp = res.data?.data?.xpAwarded || 0;
      if (xp > 0) {
        showReward({
          cyan: true,
          badge: `ASSESSMENT COMPLETE! +${xp} XP`,
          title: `Stage: ${res.data?.data?.progressState?.trainingStage}`,
          subtitle: 'Home training plan & overload ladders calibrated safely to your baseline.',
          xp,
        });
      } else {
        addToast('Home fitness baseline updated and plan recalibrated.', 'success');
      }
      setSubTab('TODAY');
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleSaveRotation = async () => {
    if (busy) return;
    setBusy(true);
    try {
      const rotation = Object.fromEntries(rotationDraft.map((day) => [
        day.day,
        { sector: day.sector, startTime: day.startTime || '' },
      ]));
      const res = await apiClient.put('/training/rotation', { rotation });
      const payload = res.data?.data || {};
      setData((previous) => ({ ...previous, ...payload }));
      setRotationDraft((payload.weeklyCalendar || []).map((day) => ({
        day: day.day,
        sector: day.sector || 'REST',
        startTime: day.startTime || '',
      })));
      addToast('Weekly workout rotation saved and added to your Schedule where a time is set.', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const toggleEquipment = (equipment) => {
    setAssessment((previous) => {
      const selected = previous.availableEquipment.includes(equipment)
        ? previous.availableEquipment.filter((item) => item !== equipment)
        : [...previous.availableEquipment, equipment];
      return {
        ...previous,
        equipmentPreference: selected.length === 0
          ? 'NO_EQUIPMENT'
          : previous.equipmentPreference === 'NO_EQUIPMENT' ? 'MINIMAL' : previous.equipmentPreference,
        availableEquipment: selected,
        hasSafePullupBar: selected.includes('PULLUP_BAR'),
        hasStableChair: selected.includes('STABLE_CHAIR'),
        hasMat: selected.includes('MAT'),
      };
    });
  };

  if (loading && !data) {
    return <div className="rpg-card">Loading Today's Home Training System...</div>;
  }

  const today = data?.todaySession;
  const state = data?.progressState || {};
  const ladders = data?.ladders || {};
  const prs = data?.personalRecords || [];
  const calendar = data?.weeklyCalendar || [];
  const selectedSector = today
    ? today.selectedSector || SECTOR_BY_FOCUS[today.focusType] || ''
    : state.selectedStrengthSector || '';
  const selectedTier = today?.difficultyTier || state.selectedDifficultyTier || 'BEGINNER';
  const sectorSelectionLocked = ['IN_PROGRESS', 'PAUSED', 'COMPLETED'].includes(today?.status);
  const isRestDay = today?.focusType === 'REST';
  const isRecoverySession = ['REST', 'ACTIVE_RECOVERY'].includes(today?.focusType);
  const completedExerciseExists = (today?.exercises || []).some((exercise) => exercise.completed);
  const allExercisesResolved = (today?.exercises || []).length > 0
    && (today?.exercises || []).every((exercise) => exercise.completed || exercise.skipped);

  return (
    <div style={{ display: 'grid', gap: 14 }}>
      {/* Sub-navigation */}
      <div className="tabs">
        <button className={`tab-btn ${subTab === 'TODAY' ? 'active' : ''}`} onClick={() => setSubTab('TODAY')}>
          <Dumbbell size={14} /> Today's Training
        </button>
        <button className={`tab-btn ${subTab === 'WEEKLY' ? 'active' : ''}`} onClick={() => setSubTab('WEEKLY')}>
          <Calendar size={14} /> Weekly Plan & Muscles
        </button>
        <button className={`tab-btn ${subTab === 'OVERLOAD' ? 'active' : ''}`} onClick={() => setSubTab('OVERLOAD')}>
          <TrendingUp size={14} /> Assessment & Overload
        </button>
        <button className={`tab-btn ${subTab === 'RECORDS' ? 'active' : ''}`} onClick={() => setSubTab('RECORDS')}>
          <Award size={14} /> Personal Records & History
        </button>
      </div>

      {/* Live Rest Timer Banner */}
      {restSecondsLeft > 0 && (
        <div
          style={{
            padding: '10px 16px',
            borderRadius: 10,
            border: '1px solid #24CEFF',
            background: 'rgba(0, 60, 120, 0.45)',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
          }}
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8, color: 'var(--text-primary)', fontWeight: 700 }}>
            <Timer size={18} color="#24CEFF" /> Rest Timer: <span className="mono" style={{ fontSize: 18 }}>{restSecondsLeft}s</span>
          </span>
          <button type="button" className="btn btn-sm" onClick={() => setRestSecondsLeft(0)}>Skip Rest</button>
        </div>
      )}

      {/* TAB 1: TODAY'S TRAINING */}
      {subTab === 'TODAY' && today && (
        <div style={{ display: 'grid', gap: 14 }}>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(125px, 1fr))', gap: 8 }}>
            {[
              { label: 'Training Level', value: state.trainingStage || 'FOUNDATION' },
              { label: 'This Week', value: `${data?.weeklyWorkoutCount || 0} sessions` },
              { label: 'This Month', value: `${data?.monthlyWorkoutCount || 0} sessions` },
              { label: 'Verified Workout XP', value: `${data?.totalWorkoutXp || 0} XP` },
            ].map((stat) => (
              <div key={stat.label} className="rpg-card" style={{ padding: '10px 12px' }}>
                <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{stat.label}</div>
                <strong style={{ color: 'var(--text-primary)', fontSize: 14 }}>{stat.value}</strong>
              </div>
            ))}
          </div>
          <div className="rpg-card blue-frame">
            <div className="card-header">
              <div>
                <div style={{ fontSize: 11.5, color: '#66DFFF', fontFamily: 'var(--font-display)', fontWeight: 700, letterSpacing: '0.08em' }}>
                  TODAY'S TRAINING · {today.dayOfWeek} ({today.sessionDate})
                </div>
                <h3 className="rpg-title" style={{ fontSize: 22, color: 'var(--text-primary)', marginTop: 2 }}>
                  {today.sessionTitle}
                </h3>
                <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '4px 0 8px' }}>{today.objective}</p>
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <span className="badge badge-arcane">{today.trainingStage}</span>
                  <span className="badge badge-arcane">{selectedTier}</span>
                  {today.estimatedMinutes > 0 && <span className="badge badge-cyan"><Clock size={11} /> ~{today.estimatedMinutes} min</span>}
                  <span className={today.xpReward > 0 ? 'badge badge-gold' : 'badge'}>{today.xpReward > 0 ? `${today.xpReward} base XP at finish` : 'No XP'}</span>
                  <span className="badge"><Flame size={11} /> Streak {state.trainingStreakDays || 0}d</span>
                  <span className={`badge ${today.status === 'COMPLETED' ? 'badge-emerald' : today.status === 'IN_PROGRESS' ? 'badge-cyan' : ''}`}>
                    {today.status}
                  </span>
                </div>
              </div>
              {!state.baselineCompleted && (
                <button type="button" className="btn btn-sm btn-cyan" onClick={() => setSubTab('OVERLOAD')}>
                  Take Baseline (+15 XP)
                </button>
              )}
            </div>

            {today.recoveryAdjustment && (
              <div className="alert alert-info" style={{ marginBottom: 10 }}>
                <AlertTriangle size={15} /> {today.recoveryAdjustment}
              </div>
            )}

            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
              <strong>Muscle Groups Trained:</strong> {(today.muscleGroups || []).join(' · ')}
            </div>
            <div style={{ marginTop: 12 }}>
              <div style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--text-primary)', marginBottom: 7 }}>
                Today's Strength Sector
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(88px, 1fr))', gap: 7 }}>
                {['PUSH', 'PULL', 'LEGS', 'CORE', 'FULL_BODY', 'CARDIO', 'RECOVERY', 'REST'].map((sector) => (
                  <button
                    key={sector}
                    type="button"
                    className={`btn btn-sm ${selectedSector === sector ? 'btn-cyan' : ''}`}
                    aria-pressed={selectedSector === sector}
                    disabled={busy || sectorSelectionLocked}
                    onClick={() => handleSelectSector(sector)}
                  >
                    {sector}
                  </button>
                ))}
              </div>
              <div className="form-field" style={{ maxWidth: 260, marginTop: 10, marginBottom: 0 }}>
                <label htmlFor="training-difficulty-tier">Training difficulty</label>
                <select
                  id="training-difficulty-tier"
                  className="select"
                  value={selectedTier}
                  disabled={busy || sectorSelectionLocked || !selectedSector}
                  onChange={(event) => handleSelectSector(selectedSector || 'PUSH', event.target.value)}
                >
                  {['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'].map((tier) => (
                    <option key={tier} value={tier}>{tier.charAt(0) + tier.slice(1).toLowerCase()}</option>
                  ))}
                  <option value="IMPOSSIBLE" disabled={!data?.impossibleChallengeUnlocked}>
                    Impossible Challenge{data?.impossibleChallengeUnlocked ? '' : ' (locked)'}
                  </option>
                </select>
                {!data?.impossibleChallengeUnlocked && (
                  <small style={{ color: 'var(--text-muted)' }}>Unlock: Advanced readiness, 12 completed sessions, and no active limitations.</small>
                )}
              </div>
              {sectorSelectionLocked && (
                <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', marginTop: 6 }}>
                  Sector selection is locked once today's session has started.
                </div>
              )}
            </div>
          </div>

          {/* Warm-up Card */}
          {!isRestDay && <div className={`rpg-card ${today.warmupCompleted ? 'emerald-frame' : ''}`}>
            <div className="card-header" style={{ marginBottom: 6 }}>
              <strong className="rpg-title" style={{ fontSize: 15.5, color: 'var(--text-primary)' }}>
                {isRecoverySession ? '1. Gentle Recovery Warm-Up (No XP)' : '1. Mandatory Warm-Up (XP at workout finish)'}
              </strong>
              {today.warmupCompleted ? (
                <span className="badge badge-emerald"><CheckCircle2 size={12} /> Warm-Up Done</span>
              ) : (
                <button type="button" className="btn btn-sm btn-cyan" onClick={handleWarmup} disabled={busy || today.status === 'PAUSED'}>
                  <Play size={13} /> {isRecoverySession ? 'Log Recovery Warm-Up' : 'Complete Warm-Up · XP at Workout Finish'}
                </button>
              )}
            </div>
            <ul style={{ margin: 0, paddingLeft: 18, fontSize: 13, color: 'var(--text-secondary)' }}>
              {(today.warmupSteps || []).map((st, idx) => <li key={idx}>{st}</li>)}
            </ul>
          </div>}

          {/* Exercise Instruction Cards */}
          <div style={{ display: 'grid', gap: 12 }}>
            {(today.exercises || []).map((ex, idx) => {
              const isOpen = expandedCode === ex.exerciseCode || (!expandedCode && idx === 0);
              const doneSets = ex.completedSets?.length || 0;
              return (
                <div
                  key={ex.exerciseCode}
                  className={`rpg-card ${ex.completed ? 'emerald-frame' : ex.skipped ? '' : 'blue-frame'}`}
                >
                  <div className="card-header" style={{ marginBottom: 6 }}>
                    <div>
                      <strong style={{ fontSize: 15.5, color: 'var(--text-primary)' }}>
                        Exercise {idx + 1}: {ex.name}
                      </strong>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
                        <span className="badge badge-cyan">{ex.sets} sets × {ex.targetReps}</span>
                        <span className="badge">Rest {ex.restSeconds}s</span>
                        <span className="badge badge-arcane">Sets: {doneSets}/{ex.sets}</span>
                        {ex.completed && <span className="badge badge-emerald">{ex.exerciseXpAwarded ? 'XP included' : 'Complete · XP pending'}</span>}
                        {ex.skipped && <span className="badge">Skipped</span>}
                      </div>
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm"
                      onClick={() => setExpandedCode(isOpen ? '__NONE__' : ex.exerciseCode)}
                    >
                      {isOpen ? <ChevronUp size={15} /> : <ChevronDown size={15} />} Guide
                    </button>
                  </div>

                  {isOpen && (
                    <div style={{ display: 'grid', gap: 8, fontSize: 12.5, color: 'var(--text-secondary)', padding: '10px 12px', borderRadius: 8, background: 'rgba(0, 14, 36, 0.72)', border: '1px solid rgba(36, 206, 255, 0.18)', marginBottom: 10 }}>
                      <div><strong>Primary Muscles:</strong> {ex.primaryMuscles} · <strong>Supporting:</strong> {ex.supportingMuscles}</div>
                      <div><strong>Starting Position:</strong> {ex.startingPosition}</div>
                      <div>
                        <strong>Step-by-Step:</strong>
                        <ol style={{ margin: '4px 0 0', paddingLeft: 18 }}>
                          {(ex.steps || []).map((s, i) => <li key={i}>{s}</li>)}
                        </ol>
                      </div>
                      <div><strong>Breathing:</strong> {ex.breathing}</div>
                      <div><strong>Easier Alternative:</strong> {ex.beginnerAlt} · <strong>Harder Progression:</strong> {ex.progressionAlt}</div>
                      {ex.previousPerformance && <div><strong>Previous performance:</strong> {ex.previousPerformance}</div>}
                      {ex.tempo && <div><strong>Tempo:</strong> {ex.tempo}</div>}
                      {ex.resistance && <div><strong>Resistance / equipment:</strong> {ex.resistance}</div>}
                      {ex.nextTarget && <div><strong>Next recommended target:</strong> {ex.nextTarget}</div>}
                      <div><strong>Common Mistakes:</strong> {ex.commonMistakes}</div>
                      <div style={{ color: '#FFD36A' }}><strong>Safety:</strong> {ex.safetyNotes} ({ex.equipmentNote})</div>
                    </div>
                  )}

                  {ex.completedSets?.length > 0 && (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 8 }}>
                      {ex.completedSets.map((ls) => (
                        <span key={ls.setNumber} className="badge badge-emerald mono">
                          Set {ls.setNumber}: {ls.value} {ls.unit}{ls.resistance ? ` · ${ls.resistance}` : ''}
                        </span>
                      ))}
                    </div>
                  )}

                  {today.status !== 'COMPLETED' && today.status !== 'PAUSED' && !ex.skipped && !ex.completed && (
                    <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                      <input
                        className="input"
                        type="number"
                        min={1}
                        max={3600}
                        style={{ width: 130 }}
                        placeholder={`Actual ${ex.unit}`}
                        value={setInputs[ex.exerciseCode] ?? ''}
                        onChange={(e) => setSetInputs({ ...setInputs, [ex.exerciseCode]: e.target.value })}
                      />
                      {ex.resistance?.startsWith('Record') && (
                        <input
                          className="input"
                          aria-label={`Resistance for ${ex.name}`}
                          maxLength={80}
                          style={{ width: 190 }}
                          placeholder="Resistance used"
                          value={resistanceInputs[ex.exerciseCode] || ''}
                          onChange={(e) => setResistanceInputs((previous) => ({
                            ...previous,
                            [ex.exerciseCode]: e.target.value,
                          }))}
                        />
                      )}
                      <button type="button" className="btn btn-sm btn-emerald" disabled={busy} onClick={() => handleLogSet(ex)}>
                        <Activity size={13} /> Complete Set {doneSets + 1}
                      </button>
                      <button type="button" className="btn btn-sm" disabled={busy} onClick={() => handleSkip(ex)}>
                        <SkipForward size={13} /> Skip
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>

          {/* Cooldown & Final Completion */}
          {isRestDay ? (
            <div className="rpg-card">
              <h4 className="rpg-title" style={{ fontSize: 15, color: 'var(--text-primary)', marginBottom: 6 }}>Rest & Recovery</h4>
              <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13 }}>
                Rest is part of training. No completion action or XP is needed today.
              </p>
            </div>
          ) : <div className="rpg-card">
            <h4 className="rpg-title" style={{ fontSize: 15, color: 'var(--text-primary)', marginBottom: 6 }}>3. Cooldown & Recovery</h4>
            <ul style={{ margin: '0 0 12px', paddingLeft: 18, fontSize: 13, color: 'var(--text-secondary)' }}>
              {(today.cooldownSteps || []).map((st, idx) => <li key={idx}>{st}</li>)}
            </ul>
            {today.status === 'COMPLETED' ? (
              <div className="alert alert-success">
                <strong>WORKOUT COMPLETED!</strong> Total XP earned this session: <strong>+{today.totalXpEarned} XP</strong> (RPE {today.perceivedEffort}/10). Next session reflects progressive overload rules!
              </div>
            ) : today.status === 'PAUSED' ? (
              <button type="button" className="btn btn-cyan" disabled={busy} onClick={handlePauseResume}>
                <Play size={14} /> Resume Workout
              </button>
            ) : (
              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'end' }}>
                <div className="form-field" style={{ marginBottom: 0, width: 150 }}>
                  <label>Effort (RPE 1–10)</label>
                  <input className="input" type="number" min={1} max={10} value={rpe} onChange={(e) => setRpe(e.target.value)} />
                </div>
                <div className="form-field" style={{ marginBottom: 0, flex: 1, minWidth: 200 }}>
                  <label>Session Notes (Optional)</label>
                  <input className="input" value={sessionNotes} onChange={(e) => setSessionNotes(e.target.value)} placeholder="Form quality, soreness, energy..." />
                </div>
                <button
                  type="button"
                  className="btn btn-primary"
                  disabled={busy || today.status !== 'IN_PROGRESS' || !completedExerciseExists || !allExercisesResolved}
                  onClick={handleCompleteWorkout}
                >
                  <CheckCircle2 size={15} /> {isRecoverySession ? 'Log Recovery Session (No XP)' : 'Complete Workout · Earn XP after validation'}
                </button>
                {today.status === 'IN_PROGRESS' && !allExercisesResolved && (
                  <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                    Complete all prescribed sets or skip remaining exercises to finish.
                  </span>
                )}
                {today.status === 'IN_PROGRESS' && (
                  <button type="button" className="btn" disabled={busy} onClick={handlePauseResume}>
                    <Pause size={14} /> Pause
                  </button>
                )}
              </div>
            )}
          </div>}
        </div>
      )}

      {/* TAB 2: WEEKLY PLAN & MUSCLE TRACKER */}
      {subTab === 'WEEKLY' && (
        <div className="grid-2">
          <div className="rpg-card blue-frame">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--cyan-accent)', marginBottom: 12 }}>Editable Weekly Workout Rotation</h3>
            <p style={{ margin: '0 0 10px', fontSize: 12, color: 'var(--text-secondary)' }}>
              Choose each training sector independently. A time is optional; when set, the session appears in Schedule and is rejected if it conflicts with your existing timetable.
            </p>
            <div style={{ display: 'grid', gap: 8 }}>
              {rotationDraft.map((day) => (
                <div key={day.day} className={`rpg-card ${calendar.find((item) => item.day === day.day)?.isToday === 'true' ? 'emerald-frame' : ''}`} style={{ padding: 10, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(125px, 1fr))', alignItems: 'center', gap: 8 }}>
                  <div>
                    <strong style={{ fontSize: 13 }}>{day.day}{calendar.find((item) => item.day === day.day)?.isToday === 'true' ? ' · TODAY' : ''}</strong>
                  </div>
                  <select
                    className="select"
                    aria-label={`${day.day} workout sector`}
                    value={day.sector}
                    onChange={(event) => setRotationDraft((previous) => previous.map((entry) => (
                      entry.day === day.day ? { ...entry, sector: event.target.value } : entry
                    )))}
                  >
                    {['PUSH', 'PULL', 'LEGS', 'CORE', 'FULL_BODY', 'CARDIO', 'RECOVERY', 'REST'].map((sector) => (
                      <option key={sector} value={sector}>{sector}</option>
                    ))}
                  </select>
                  <input
                    className="input"
                    aria-label={`${day.day} workout time`}
                    type="time"
                    value={day.startTime}
                    disabled={day.sector === 'REST'}
                    onChange={(event) => setRotationDraft((previous) => previous.map((entry) => (
                      entry.day === day.day ? { ...entry, startTime: event.target.value } : entry
                    )))}
                  />
                </div>
              ))}
            </div>
            <button type="button" className="btn btn-primary" onClick={handleSaveRotation} disabled={busy || rotationDraft.length !== 7} style={{ width: '100%', marginTop: 10 }}>
              Save Workout Rotation & Schedule
            </button>
          </div>

          <div className="rpg-card">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', marginBottom: 12 }}>Muscle Group Training History</h3>
            {Object.keys(state.muscleLastTrained || {}).length === 0 ? (
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>Complete your first session to populate muscle-group training history.</p>
            ) : (
              <div style={{ display: 'grid', gap: 8 }}>
                {Object.entries(state.muscleLastTrained).map(([mg, date]) => (
                  <div key={mg} style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 10px', borderRadius: 8, background: 'rgba(0, 14, 36, 0.72)' }}>
                    <strong>{mg}</strong>
                    <span className="mono" style={{ fontSize: 12, color: '#38E5A9' }}>Last trained: {date}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 3: ASSESSMENT & PROGRESSIVE OVERLOAD */}
      {subTab === 'OVERLOAD' && (
        <div className="grid-2">
          <form className="rpg-card blue-frame" onSubmit={handleSaveAssessment}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--cyan-accent)' }}>Home Fitness Baseline Assessment</h3>
              <span className="badge badge-gold">{state.baselineCompleted ? 'Completed' : '+15 XP First Time'}</span>
            </div>
            <div className="form-field">
              <label htmlFor="training-equipment-preference">Equipment preference</label>
              <select
                id="training-equipment-preference"
                className="select"
                value={assessment.equipmentPreference}
                onChange={(event) => {
                  const equipmentPreference = event.target.value;
                  setAssessment((previous) => ({
                    ...previous,
                    equipmentPreference,
                    availableEquipment: equipmentPreference === 'MINIMAL'
                      ? previous.availableEquipment.filter((item) => item !== 'DUMBBELLS')
                      : equipmentPreference === 'NO_EQUIPMENT' ? [] : previous.availableEquipment,
                    hasSafePullupBar: equipmentPreference !== 'NO_EQUIPMENT' && previous.hasSafePullupBar,
                    hasStableChair: equipmentPreference !== 'NO_EQUIPMENT' && previous.hasStableChair,
                    hasMat: equipmentPreference !== 'NO_EQUIPMENT' && previous.hasMat,
                  }));
                }}
              >
                <option value="NO_EQUIPMENT">No equipment · bodyweight plan</option>
                <option value="MINIMAL">Minimal equipment</option>
                <option value="EQUIPMENT_BASED">Equipment-based</option>
              </select>
            </div>
            {assessment.equipmentPreference !== 'NO_EQUIPMENT' && (
              <div className="rpg-card" style={{ padding: 10, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 6, marginBottom: 10 }}>
                {[
                  ['PULLUP_BAR', 'Properly installed, load-rated pull-up bar'],
                  ['STABLE_CHAIR', 'Sturdy, non-slip chair or step'],
                  ['MAT', 'Exercise mat'],
                  ['RESISTANCE_BAND', 'Sound resistance band'],
                  ['DUMBBELLS', 'Matched dumbbell pair'],
                ].map(([equipment, label]) => (
                  <label key={equipment} style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 12.5 }}>
                    <input
                      type="checkbox"
                      checked={assessment.availableEquipment.includes(equipment)}
                      disabled={equipment === 'DUMBBELLS' && assessment.equipmentPreference === 'MINIMAL'}
                      onChange={() => toggleEquipment(equipment)}
                    />
                    {label}
                  </label>
                ))}
              </div>
            )}
            {assessment.availableEquipment.includes('PULLUP_BAR') && (
              <div className="alert alert-warning" style={{ fontSize: 12, marginBottom: 10 }}>
                Only use a professionally load-rated and properly installed pull-up bar. Never hang from pipes, weak rods, or unrated doorframes.
              </div>
            )}
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field"><label>Submaximal Push-ups (optional)</label><input className="input" type="number" min={0} value={assessment.baselinePushups} onChange={(e) => setAssessment({ ...assessment, baselinePushups: e.target.value })} /></div>
              <div className="form-field"><label>Controlled Squats (optional)</label><input className="input" type="number" min={0} value={assessment.baselineSquats} onChange={(e) => setAssessment({ ...assessment, baselineSquats: e.target.value })} /></div>
              <div className="form-field"><label>Plank Hold Seconds (optional)</label><input className="input" type="number" min={0} value={assessment.baselinePlankSeconds} onChange={(e) => setAssessment({ ...assessment, baselinePlankSeconds: e.target.value })} /></div>
              <div className="form-field"><label>Comfortable Walk (min)</label><input className="input" type="number" min={0} value={assessment.baselineWalkMinutes} onChange={(e) => setAssessment({ ...assessment, baselineWalkMinutes: e.target.value })} /></div>
              <div className="form-field"><label>Training Days / Week (3–7)</label><input className="input" type="number" min={3} max={7} value={assessment.availableDaysPerWeek} onChange={(e) => setAssessment({ ...assessment, availableDaysPerWeek: e.target.value })} /></div>
              <div className="form-field"><label>Minutes / Day</label><input className="input" type="number" min={10} max={120} value={assessment.availableMinutesPerDay} onChange={(e) => setAssessment({ ...assessment, availableMinutesPerDay: e.target.value })} /></div>
            </div>
            <div className="form-field"><label>Limitations or Injuries</label><input className="input" value={assessment.limitations} onChange={(e) => setAssessment({ ...assessment, limitations: e.target.value })} placeholder="None, or e.g. knee/shoulder caution" /></div>
            <button type="submit" className="btn btn-primary" disabled={busy} style={{ width: '100%' }}>
              Save Assessment & Calibrate Plan
            </button>
          </form>

          <div className="rpg-card arcane-frame" style={{ display: 'grid', gap: 12, alignContent: 'start' }}>
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--text-accent-purple)' }}>Progressive Overload Ladders</h3>
            {[
              { title: 'Push-Up Ladder (Stages 1–7)', info: ladders.push },
              { title: 'Squat Ladder (Stages 1–7)', info: ladders.squat },
              { title: 'Core Stability Ladder (Stages 1–4)', info: ladders.core },
              { title: ladders.pull?.hasSafePullupBar ? 'Pull-Up Ladder (Bar Verified)' : 'Pull Ladder (Floor Alternatives Active)', info: ladders.pull },
            ].map(({ title, info }) => (
              <div key={title}>
                <strong style={{ fontSize: 13, color: 'var(--text-primary)' }}>{title} — Stage {info?.currentStage || 1}</strong>
                <div style={{ display: 'grid', gap: 4, marginTop: 6 }}>
                  {(info?.steps || []).map((name, i) => {
                    const stage = i + 1;
                    const active = stage === info.currentStage;
                    const unlocked = stage < info.currentStage;
                    return (
                      <div key={name} style={{ fontSize: 12, padding: '5px 8px', borderRadius: 6, background: active ? 'rgba(0, 145, 255, 0.25)' : 'rgba(0, 14, 36, 0.55)', border: `1px solid ${active ? 'var(--cyan-accent)' : unlocked ? '#38E5A9' : 'rgba(255,255,255,0.08)'}` }}>
                        <span className="mono">S{stage}</span> · {name} {active ? '← Current' : unlocked ? '✓' : ''}
                      </div>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 4: PERSONAL RECORDS & HISTORY */}
      {subTab === 'RECORDS' && (
        <div className="grid-2">
          <div className="rpg-card">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', marginBottom: 10 }}>Verified Personal Records</h3>
            {prs.length === 0 ? (
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>Log sets inside Today's Training to establish verified personal records. Any record bonus is awarded only when the full workout is validly completed.</p>
            ) : (
              <div className="table-wrap">
                <table className="rpg-table">
                  <thead>
                    <tr><th>Exercise</th><th>Best</th><th>Previous</th><th>Date</th></tr>
                  </thead>
                  <tbody>
                    {prs.map((p) => (
                      <tr key={p.id}>
                        <td>{p.exerciseName}</td>
                        <td className="mono" style={{ color: '#38E5A9', fontWeight: 700 }}>{p.bestValue} {p.unit}</td>
                        <td className="mono">{p.previousValue != null ? `${p.previousValue} ${p.unit}` : 'Baseline'}</td>
                        <td className="mono" style={{ fontSize: 12 }}>{new Date(p.achievedAt).toLocaleDateString()}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="rpg-card">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--cyan-accent)', marginBottom: 10 }}>Workout History ({history.length})</h3>
            {history.length === 0 ? (
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>No sessions recorded yet.</p>
            ) : (
              <div style={{ display: 'grid', gap: 8, maxHeight: 360, overflowY: 'auto' }}>
                {history.map((s) => (
                  <div key={s.id} className="rpg-card" style={{ padding: 10 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <strong style={{ fontSize: 13 }}>{s.sessionTitle}</strong>
                      <span className={`badge ${s.status === 'COMPLETED' ? 'badge-emerald' : ''}`}>{s.status}</span>
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 3 }}>
                      {s.sessionDate} · {s.focusType} · {s.trainingStage} · +{s.totalXpEarned} XP
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
