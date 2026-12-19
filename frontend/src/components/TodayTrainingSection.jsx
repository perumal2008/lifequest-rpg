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
  Play,
  SkipForward,
  Timer,
  TrendingUp,
} from 'lucide-react';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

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
  const [busy, setBusy] = useState(false);

  const [assessment, setAssessment] = useState({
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
      if (d.progressState) {
        setAssessment({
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
      addToast('Warm-up completed! +5 XP awarded.', 'success');
      await load();
      refreshGameHud();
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
      const res = await apiClient.post(`/training/sessions/${sid}/exercises/${ex.exerciseCode}/set`, { value });
      const payload = res.data?.data || {};
      if (ex.restSeconds > 0) setRestSecondsLeft(ex.restSeconds);
      if (payload.newPersonalRecord) {
        showReward({
          cyan: true,
          badge: 'NEW PERSONAL RECORD! +20 XP',
          title: `${ex.name}: ${value} ${ex.unit}`,
          subtitle: 'Verified strictly above your previous personal best!',
          xp: payload.xpAwarded || 20,
        });
      } else if (payload.xpAwarded > 0) {
        addToast(`Set logged! Exercise complete (+${payload.xpAwarded} XP). Rest timer started.`, 'success');
      } else {
        addToast(`Set #${(ex.completedSets?.length || 0) + 1} recorded (${value} ${ex.unit}). Rest timer: ${ex.restSeconds}s.`, 'info');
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
    if (!sid) return;
    try {
      await apiClient.post(`/training/sessions/${sid}/exercises/${ex.exerciseCode}/skip`);
      addToast(`Skipped ${ex.name} (0 XP).`, 'info');
      await load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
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

  if (loading && !data) {
    return <div className="rpg-card">Loading Today's Home Training System...</div>;
  }

  const today = data?.todaySession;
  const state = data?.progressState || {};
  const ladders = data?.ladders || {};
  const prs = data?.personalRecords || [];
  const calendar = data?.weeklyCalendar || [];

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
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8, color: '#D5F8FF', fontWeight: 700 }}>
            <Timer size={18} color="#24CEFF" /> Rest Timer: <span className="mono" style={{ fontSize: 18 }}>{restSecondsLeft}s</span>
          </span>
          <button type="button" className="btn btn-sm" onClick={() => setRestSecondsLeft(0)}>Skip Rest</button>
        </div>
      )}

      {/* TAB 1: TODAY'S TRAINING */}
      {subTab === 'TODAY' && today && (
        <div style={{ display: 'grid', gap: 14 }}>
          <div className="rpg-card blue-frame">
            <div className="card-header">
              <div>
                <div style={{ fontSize: 11.5, color: '#66DFFF', fontFamily: 'var(--font-display)', fontWeight: 700, letterSpacing: '0.08em' }}>
                  TODAY'S TRAINING · {today.dayOfWeek} ({today.sessionDate})
                </div>
                <h3 className="rpg-title" style={{ fontSize: 22, color: '#F1F8FF', marginTop: 2 }}>
                  {today.sessionTitle}
                </h3>
                <p style={{ fontSize: 13, color: '#C5D9F0', margin: '4px 0 8px' }}>{today.objective}</p>
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <span className="badge badge-arcane">{today.trainingStage}</span>
                  <span className="badge badge-cyan"><Clock size={11} /> ~{today.estimatedMinutes} min</span>
                  <span className="badge badge-gold">+{today.xpReward} XP</span>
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
          </div>

          {/* Warm-up Card */}
          <div className={`rpg-card ${today.warmupCompleted ? 'emerald-frame' : ''}`}>
            <div className="card-header" style={{ marginBottom: 6 }}>
              <strong className="rpg-title" style={{ fontSize: 15.5, color: '#D5F8FF' }}>
                1. Mandatory Warm-Up (+5 XP)
              </strong>
              {today.warmupCompleted ? (
                <span className="badge badge-emerald"><CheckCircle2 size={12} /> Warm-Up Done</span>
              ) : (
                <button type="button" className="btn btn-sm btn-cyan" onClick={handleWarmup} disabled={busy}>
                  <Play size={13} /> Complete Warm-Up (+5 XP)
                </button>
              )}
            </div>
            <ul style={{ margin: 0, paddingLeft: 18, fontSize: 13, color: '#C5D9F0' }}>
              {(today.warmupSteps || []).map((st, idx) => <li key={idx}>{st}</li>)}
            </ul>
          </div>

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
                      <strong style={{ fontSize: 15.5, color: '#F1F8FF' }}>
                        Exercise {idx + 1}: {ex.name}
                      </strong>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
                        <span className="badge badge-cyan">{ex.sets} sets × {ex.targetReps}</span>
                        <span className="badge">Rest {ex.restSeconds}s</span>
                        <span className="badge badge-arcane">Sets: {doneSets}/{ex.sets}</span>
                        {ex.completed && <span className="badge badge-emerald">+5 XP Done</span>}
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
                    <div style={{ display: 'grid', gap: 8, fontSize: 12.5, color: '#C5D9F0', padding: '10px 12px', borderRadius: 8, background: 'rgba(0, 14, 36, 0.72)', border: '1px solid rgba(36, 206, 255, 0.18)', marginBottom: 10 }}>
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
                      <div><strong>Common Mistakes:</strong> {ex.commonMistakes}</div>
                      <div style={{ color: '#FFD36A' }}><strong>Safety:</strong> {ex.safetyNotes} ({ex.equipmentNote})</div>
                    </div>
                  )}

                  {ex.completedSets?.length > 0 && (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 8 }}>
                      {ex.completedSets.map((ls) => (
                        <span key={ls.setNumber} className="badge badge-emerald mono">
                          Set {ls.setNumber}: {ls.value} {ls.unit}
                        </span>
                      ))}
                    </div>
                  )}

                  {today.status !== 'COMPLETED' && !ex.skipped && (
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
                      <button type="button" className="btn btn-sm btn-emerald" disabled={busy} onClick={() => handleLogSet(ex)}>
                        <Activity size={13} /> Complete Set {doneSets + 1}
                      </button>
                      <button type="button" className="btn btn-sm" onClick={() => handleSkip(ex)}>
                        <SkipForward size={13} /> Skip
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>

          {/* Cooldown & Final Completion */}
          <div className="rpg-card">
            <h4 className="rpg-title" style={{ fontSize: 15, color: '#D5F8FF', marginBottom: 6 }}>3. Cooldown & Recovery</h4>
            <ul style={{ margin: '0 0 12px', paddingLeft: 18, fontSize: 13, color: '#C5D9F0' }}>
              {(today.cooldownSteps || []).map((st, idx) => <li key={idx}>{st}</li>)}
            </ul>
            {today.status === 'COMPLETED' ? (
              <div className="alert alert-success">
                <strong>WORKOUT COMPLETED!</strong> Total XP earned this session: <strong>+{today.totalXpEarned} XP</strong> (RPE {today.perceivedEffort}/10). Next session reflects progressive overload rules!
              </div>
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
                <button type="button" className="btn btn-primary" disabled={busy} onClick={handleCompleteWorkout}>
                  <CheckCircle2 size={15} /> Complete Workout (+{today.xpReward} XP)
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 2: WEEKLY PLAN & MUSCLE TRACKER */}
      {subTab === 'WEEKLY' && (
        <div className="grid-2">
          <div className="rpg-card blue-frame">
            <h3 className="rpg-title" style={{ fontSize: 16, color: '#24CEFF', marginBottom: 12 }}>7-Day Balanced Home Split</h3>
            <div style={{ display: 'grid', gap: 8 }}>
              {calendar.map((c) => (
                <div key={c.day} className={`rpg-card ${c.isToday === 'true' ? 'emerald-frame' : ''}`} style={{ padding: 10, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <div>
                    <strong style={{ fontSize: 13 }}>{c.day} {c.isToday === 'true' ? '· TODAY' : ''}</strong>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{c.muscles}</div>
                  </div>
                  <span className="badge badge-cyan">{c.focusType}</span>
                </div>
              ))}
            </div>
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
              <h3 className="rpg-title" style={{ fontSize: 16, color: '#24CEFF' }}>Home Fitness Baseline Assessment</h3>
              <span className="badge badge-gold">{state.baselineCompleted ? 'Completed' : '+15 XP First Time'}</span>
            </div>
            <div className="alert alert-warning" style={{ fontSize: 12, marginBottom: 10 }}>
              <strong>Pull-Up Safety:</strong> Check the pull-up bar box <strong>ONLY</strong> if you own a properly installed, load-rated bar. Never hang from pipes, doorframes not rated for hanging, or weak rods.
            </div>
            <div style={{ display: 'grid', gap: 6, marginBottom: 10, fontSize: 13 }}>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="checkbox" checked={assessment.hasSafePullupBar} onChange={(e) => setAssessment({ ...assessment, hasSafePullupBar: e.target.checked })} />
                I have a properly installed, load-rated pull-up bar
              </label>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="checkbox" checked={assessment.hasStableChair} onChange={(e) => setAssessment({ ...assessment, hasStableChair: e.target.checked })} />
                I have a sturdy, non-slip chair/step
              </label>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="checkbox" checked={assessment.hasMat} onChange={(e) => setAssessment({ ...assessment, hasMat: e.target.checked })} />
                I have a yoga/exercise mat
              </label>
            </div>
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field"><label>Submaximal Push-ups (optional)</label><input className="input" type="number" min={0} value={assessment.baselinePushups} onChange={(e) => setAssessment({ ...assessment, baselinePushups: e.target.value })} /></div>
              <div className="form-field"><label>Controlled Squats (optional)</label><input className="input" type="number" min={0} value={assessment.baselineSquats} onChange={(e) => setAssessment({ ...assessment, baselineSquats: e.target.value })} /></div>
              <div className="form-field"><label>Plank Hold Seconds (optional)</label><input className="input" type="number" min={0} value={assessment.baselinePlankSeconds} onChange={(e) => setAssessment({ ...assessment, baselinePlankSeconds: e.target.value })} /></div>
              <div className="form-field"><label>Comfortable Walk (min)</label><input className="input" type="number" min={0} value={assessment.baselineWalkMinutes} onChange={(e) => setAssessment({ ...assessment, baselineWalkMinutes: e.target.value })} /></div>
              <div className="form-field"><label>Days / Week</label><input className="input" type="number" min={1} max={7} value={assessment.availableDaysPerWeek} onChange={(e) => setAssessment({ ...assessment, availableDaysPerWeek: e.target.value })} /></div>
              <div className="form-field"><label>Minutes / Day</label><input className="input" type="number" min={10} max={120} value={assessment.availableMinutesPerDay} onChange={(e) => setAssessment({ ...assessment, availableMinutesPerDay: e.target.value })} /></div>
            </div>
            <div className="form-field"><label>Limitations or Injuries</label><input className="input" value={assessment.limitations} onChange={(e) => setAssessment({ ...assessment, limitations: e.target.value })} placeholder="None, or e.g. knee/shoulder caution" /></div>
            <button type="submit" className="btn btn-primary" disabled={busy} style={{ width: '100%' }}>
              Save Assessment & Calibrate Plan
            </button>
          </form>

          <div className="rpg-card arcane-frame" style={{ display: 'grid', gap: 12, alignContent: 'start' }}>
            <h3 className="rpg-title" style={{ fontSize: 16, color: '#CF9AFF' }}>Progressive Overload Ladders</h3>
            {[
              { title: 'Push-Up Ladder (Stages 1–7)', info: ladders.push },
              { title: 'Squat Ladder (Stages 1–7)', info: ladders.squat },
              { title: ladders.pull?.hasSafePullupBar ? 'Pull-Up Ladder (Bar Verified)' : 'Pull Ladder (Floor Alternatives Active)', info: ladders.pull },
            ].map(({ title, info }) => (
              <div key={title}>
                <strong style={{ fontSize: 13, color: '#D5F8FF' }}>{title} — Stage {info?.currentStage || 1}</strong>
                <div style={{ display: 'grid', gap: 4, marginTop: 6 }}>
                  {(info?.steps || []).map((name, i) => {
                    const stage = i + 1;
                    const active = stage === info.currentStage;
                    const unlocked = stage < info.currentStage;
                    return (
                      <div key={name} style={{ fontSize: 12, padding: '5px 8px', borderRadius: 6, background: active ? 'rgba(0, 145, 255, 0.25)' : 'rgba(0, 14, 36, 0.55)', border: `1px solid ${active ? '#24CEFF' : unlocked ? '#38E5A9' : 'rgba(255,255,255,0.08)'}` }}>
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
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>Log sets inside Today's Training to establish verified personal records (+20 XP when beaten!).</p>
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
            <h3 className="rpg-title" style={{ fontSize: 16, color: '#24CEFF', marginBottom: 10 }}>Workout History ({history.length})</h3>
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
