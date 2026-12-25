import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, AlertTriangle, CheckCircle2, Dumbbell, HeartPulse, Plus, Save, ShieldCheck, Sparkles } from 'lucide-react';
import AppShell from '../components/AppShell';
import TodayTrainingSection from '../components/TodayTrainingSection';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const FOCUS_OPTIONS = ['STRENGTH', 'CARDIO', 'ENDURANCE', 'CORE', 'MOBILITY', 'FLEXIBILITY', 'RECOVERY'];

const PHYSICAL_CODES = [
  { code: 'STR', key: 'STRENGTH', label: 'Strength', color: '#36C8FF' },
  { code: 'END', key: 'ENDURANCE', label: 'Endurance', color: '#39E6A5' },
  { code: 'STA', key: 'STAMINA', label: 'Stamina', color: '#8B5CFF' },
  { code: 'AGI', key: 'AGILITY', label: 'Agility', color: '#B8E7FF' },
  { code: 'FLEX', key: 'FLEXIBILITY', label: 'Flexibility', color: '#FFCA65' },
  { code: 'VIT', key: 'VITALITY', label: 'Vitality', color: '#39E6A5' },
  { code: 'REC', key: 'RECOVERY', label: 'Recovery', color: '#36C8FF' },
  { code: 'CON', key: 'PHYSICAL_CONSISTENCY', label: 'Consistency', color: '#8B5CFF' },
];

function RadialMeter({ code, label, score, color }) {
  const val = typeof score === 'number' ? score : 0;
  const radius = 34;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference - (val / 100) * circumference;

  return (
    <div className="rpg-card" style={{ padding: 14, textAlign: 'center', display: 'grid', justifyItems: 'center', gap: 6 }}>
      <svg width="84" height="84" viewBox="0 0 84 84">
        <circle cx="42" cy="42" r={radius} fill="none" stroke="rgba(155, 170, 197, 0.14)" strokeWidth="7" />
        <circle
          cx="42"
          cy="42"
          r={radius}
          fill="none"
          stroke={color}
          strokeWidth="7"
          strokeDasharray={circumference}
          strokeDashoffset={dashOffset}
          strokeLinecap="round"
          transform="rotate(-90 42 42)"
          style={{ filter: `drop-shadow(0 0 6px ${color}88)`, transition: 'stroke-dashoffset 0.35s ease' }}
        />
        <text x="42" y="45" textAnchor="middle" fill="#F3F7FF" fontSize="14" fontWeight="700" fontFamily="var(--font-mono)">
          {typeof score === 'number' ? score : '--'}
        </text>
      </svg>
      <div className="rpg-title" style={{ fontSize: 13, color }}>{code}</div>
      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>
        {label} {typeof score !== 'number' ? '· UNKNOWN' : '/ 100'}
      </div>
    </div>
  );
}

export default function PhysicalStatusPage() {
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();
  const [attributes, setAttributes] = useState([]);
  const [physical, setPhysical] = useState({});
  const [resources, setResources] = useState({});
  const [workouts, setWorkouts] = useState([]);
  const [focusCategory, setFocusCategory] = useState('STRENGTH');
  const [generatingWorkout, setGeneratingWorkout] = useState(false);
  const [completeTarget, setCompleteTarget] = useState(null);
  const [completeEvidence, setCompleteEvidence] = useState('');
  const [exerciseForm, setExerciseForm] = useState({
    exerciseName: 'Push-ups',
    category: 'STRENGTH',
    sets: 3,
    reps: 12,
    weightKg: '',
    durationMinutes: '',
    distanceKm: '',
    difficulty: 'MEDIUM',
  });
  const [savingMeasure, setSavingMeasure] = useState(false);
  const [savingResource, setSavingResource] = useState(false);
  const [loggingExercise, setLoggingExercise] = useState(false);

  const load = async () => {
    try {
      const [aRes, pRes, rRes, wRes] = await Promise.all([
        apiClient.get('/player/attributes'),
        apiClient.get('/rpg-status/physical'),
        apiClient.get('/rpg-status/resources'),
        apiClient.get('/workouts').catch(() => ({ data: { data: [] } })),
      ]);
      setAttributes(aRes.data?.data || []);
      const fetchedPhys = pRes.data?.data || {};
      setPhysical((prev) => ({
        ...fetchedPhys,
        trainingLevel: fetchedPhys.trainingLevel || prev.trainingLevel || 'BEGINNER',
      }));
      setResources(rRes.data?.data || {});
      setWorkouts(Array.isArray(wRes.data?.data) ? wRes.data.data : []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const generateLevelWorkout = async () => {
    setGeneratingWorkout(true);
    const level = physical.trainingLevel || 'BEGINNER';
    try {
      await apiClient.post('/workouts/generate', { focusCategory, physicalLevel: level });
      addToast(`Generated ${level} ${focusCategory} workout tailored to your physical level!`, 'success');
      await load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setGeneratingWorkout(false);
    }
  };

  const completeWorkout = async (e) => {
    e.preventDefault();
    try {
      const res = await apiClient.post(`/workouts/${completeTarget.id}/complete`, { completionEvidence: completeEvidence });
      showReward({
        badge: 'WORKOUT ARENA CLEARED',
        title: res.data.data?.workout?.title || 'Workout Verified',
        subtitle: 'Physical conditioning logged to immutable ledger.',
        xp: res.data.data?.xpTransaction?.xpAmount || 0,
        achievements: res.data.data?.newlyUnlockedAchievements || [],
      });
      setCompleteTarget(null);
      setCompleteEvidence('');
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const attrMap = Object.fromEntries(attributes.map((a) => [a.attributeKey, a]));

  const saveMeasurements = async (e) => {
    e.preventDefault();
    setSavingMeasure(true);
    try {
      const payload = {
        ...physical,
        heightCm: physical.heightCm ? Number(physical.heightCm) : null,
        weightKg: physical.weightKg ? Number(physical.weightKg) : null,
        chestCm: physical.chestCm ? Number(physical.chestCm) : null,
        waistCm: physical.waistCm ? Number(physical.waistCm) : null,
        restingHeartRate: physical.restingHeartRate ? Number(physical.restingHeartRate) : null,
        dailySteps: physical.dailySteps ? Number(physical.dailySteps) : null,
        walkingDistanceKm: physical.walkingDistanceKm ? Number(physical.walkingDistanceKm) : null,
        runningDistanceKm: physical.runningDistanceKm ? Number(physical.runningDistanceKm) : null,
        runningTimeMinutes: physical.runningTimeMinutes ? Number(physical.runningTimeMinutes) : null,
        sleepDurationHours: physical.sleepDurationHours ? Number(physical.sleepDurationHours) : null,
        workoutFrequencyPerWeek: physical.workoutFrequencyPerWeek ? Number(physical.workoutFrequencyPerWeek) : null,
        daysAvailablePerWeek: physical.daysAvailablePerWeek ? Number(physical.daysAvailablePerWeek) : null,
        preferredDurationMinutes: physical.preferredDurationMinutes ? Number(physical.preferredDurationMinutes) : null,
      };
      const res = await apiClient.put('/rpg-status/physical/measurements', payload);
      setPhysical(res.data?.data || payload);
      addToast('Physical measurements & readiness saved.', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSavingMeasure(false);
    }
  };

  const saveResources = async (e) => {
    e.preventDefault();
    setSavingResource(true);
    try {
      const numOrNull = (v) => (v === '' || v === null || v === undefined ? null : Number(v));
      const res = await apiClient.put('/rpg-status/resources', {
        sleepQuality: numOrNull(resources.sleepQuality),
        perceivedEnergy: numOrNull(resources.perceivedEnergy),
        stressLevel: numOrNull(resources.stressLevel),
        physicalFatigue: numOrNull(resources.physicalFatigue),
        recoveryFeeling: numOrNull(resources.recoveryFeeling),
        studyFocus: numOrNull(resources.studyFocus),
        note: resources.note || '',
      });
      setResources(res.data?.data || {});
      addToast('Gamified HP / MP / Stamina / Energy / Focus updated.', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSavingResource(false);
    }
  };

  const logExercise = async (e) => {
    e.preventDefault();
    setLoggingExercise(true);
    try {
      const res = await apiClient.post('/rpg-status/physical/exercises', {
        exerciseName: exerciseForm.exerciseName,
        category: exerciseForm.category,
        sets: exerciseForm.sets ? Number(exerciseForm.sets) : null,
        reps: exerciseForm.reps ? Number(exerciseForm.reps) : null,
        weightKg: exerciseForm.weightKg ? Number(exerciseForm.weightKg) : null,
        durationMinutes: exerciseForm.durationMinutes ? Number(exerciseForm.durationMinutes) : null,
        distanceKm: exerciseForm.distanceKm ? Number(exerciseForm.distanceKm) : null,
        difficulty: exerciseForm.difficulty,
        completed: true,
      });
      setPhysical(res.data?.data || physical);
      addToast('Exercise performance logged!', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoggingExercise(false);
    }
  };

  return (
    <AppShell title="Physical Training & Progression Arena">
      <div className="alert alert-info" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <AlertTriangle size={18} />
        <span>
          <strong>Safety & Non-Medical Notice:</strong> RPG scores (STR–CON) and HP/MP/Stamina indicators are gamified self-tracked metrics, not medical diagnoses. Stop immediately if you feel sharp pain, chest pain, or dizziness.
        </span>
      </div>

      {/* Complete Daily Home Workout, Exercise Instructions & Progressive Overload System */}
      <TodayTrainingSection />

      {/* Primary Physical Attributes Radial Grid */}
      <section>
        <div className="card-header">
          <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--blue)', display: 'flex', alignItems: 'center', gap: 8 }}>
            <Dumbbell size={18} /> Primary Physical RPG Attributes (0–100)
          </h3>
        </div>
        <div className="grid-4" style={{ gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))' }}>
          {PHYSICAL_CODES.map((p) => (
            <RadialMeter
              key={p.code}
              code={p.code}
              label={p.label}
              score={attrMap[p.key]?.currentScore}
              color={p.color}
            />
          ))}
        </div>
      </section>

      <div className="grid-2">
        {/* Gamified Resource Check-In */}
        <form className="rpg-card arcane-frame" onSubmit={saveResources}>
          <div className="card-header">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--purple)' }}>
              <HeartPulse size={16} /> HP / MP / Stamina Check-In
            </h3>
            <span className="badge badge-cyan">Optional Self-Report</span>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
            {[
              ['HP', resources.hp, '#39E6A5'],
              ['MP', resources.mp, '#36C8FF'],
              ['STA', resources.stamina, '#8B5CFF'],
              ['ENG', resources.energy, '#FFCA65'],
              ['FOC', resources.focus, '#B8E7FF'],
            ].map(([k, v, c]) => (
              <span key={k} className="badge" style={{ borderColor: c, color: c }}>
                {k}: {typeof v === 'number' ? `${v}/100` : 'UNKNOWN'}
              </span>
            ))}
          </div>
          <div className="grid-2" style={{ gap: 10 }}>
            {[
              ['sleepQuality', 'Sleep Quality (0–100)'],
              ['perceivedEnergy', 'Perceived Energy (0–100)'],
              ['stressLevel', 'Stress Level (0–100)'],
              ['physicalFatigue', 'Physical Fatigue (0–100)'],
              ['recoveryFeeling', 'Recovery Feeling (0–100)'],
              ['studyFocus', 'Study Focus (0–100)'],
            ].map(([field, label]) => (
              <div className="form-field" key={field}>
                <label>{label}</label>
                <input
                  className="input"
                  type="number"
                  min={0}
                  max={100}
                  value={resources[field] ?? ''}
                  onChange={(e) => setResources({ ...resources, [field]: e.target.value })}
                  placeholder="0–100"
                />
              </div>
            ))}
          </div>
          <button type="submit" className="btn btn-primary" disabled={savingResource} style={{ width: '100%' }}>
            <Save size={14} /> {savingResource ? 'Updating Indicators...' : 'Update Resource Status'}
          </button>
        </form>

        {/* Real-World Measurements & Readiness */}
        <form className="rpg-card blue-frame" onSubmit={saveMeasurements}>
          <div className="card-header">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--blue)' }}>
              <ShieldCheck size={16} /> Real-World Measurements & Readiness
            </h3>
            <span className="badge badge-emerald">{physical.trainingLevel || 'BEGINNER'}</span>
          </div>
          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field"><label>Height (cm)</label><input className="input" type="number" step="0.1" value={physical.heightCm ?? ''} onChange={(e) => setPhysical({ ...physical, heightCm: e.target.value })} /></div>
            <div className="form-field"><label>Weight (kg)</label><input className="input" type="number" step="0.1" value={physical.weightKg ?? ''} onChange={(e) => setPhysical({ ...physical, weightKg: e.target.value })} /></div>
            <div className="form-field"><label>Resting Heart Rate (bpm)</label><input className="input" type="number" value={physical.restingHeartRate ?? ''} onChange={(e) => setPhysical({ ...physical, restingHeartRate: e.target.value })} /></div>
            <div className="form-field"><label>Daily Steps</label><input className="input" type="number" value={physical.dailySteps ?? ''} onChange={(e) => setPhysical({ ...physical, dailySteps: e.target.value })} /></div>
            <div className="form-field"><label>Walking Distance (km)</label><input className="input" type="number" step="0.1" value={physical.walkingDistanceKm ?? ''} onChange={(e) => setPhysical({ ...physical, walkingDistanceKm: e.target.value })} /></div>
            <div className="form-field"><label>Running Distance (km)</label><input className="input" type="number" step="0.1" value={physical.runningDistanceKm ?? ''} onChange={(e) => setPhysical({ ...physical, runningDistanceKm: e.target.value })} /></div>
            <div className="form-field"><label>Sleep Duration (hrs)</label><input className="input" type="number" step="0.1" value={physical.sleepDurationHours ?? ''} onChange={(e) => setPhysical({ ...physical, sleepDurationHours: e.target.value })} /></div>
            <div className="form-field">
              <label>Training Readiness</label>
              <select className="input" value={physical.trainingLevel || 'BEGINNER'} onChange={(e) => setPhysical({ ...physical, trainingLevel: e.target.value })}>
                <option value="BEGINNER">Beginner</option>
                <option value="INTERMEDIATE">Intermediate</option>
                <option value="ADVANCED">Advanced</option>
                <option value="EXPERT">Expert</option>
              </select>
            </div>
          </div>
          <div className="form-field"><label>Equipment & Physical Limitations / Injuries</label><input className="input" value={physical.limitationsOrInjuries ?? ''} onChange={(e) => setPhysical({ ...physical, limitationsOrInjuries: e.target.value })} placeholder="e.g. Bodyweight only, knee caution" /></div>
          <button type="submit" className="btn btn-cyan" disabled={savingMeasure} style={{ width: '100%' }}>
            <Save size={14} /> {savingMeasure ? 'Saving Measurements...' : 'Save Physical Measurements'}
          </button>
        </form>
      </div>

      {/* Level-Based Progressive Workout Generator */}
      <section className="rpg-card blue-frame">
        <div className="card-header">
          <div>
            <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--holo-highlight)', display: 'flex', alignItems: 'center', gap: 8 }}>
              <Sparkles size={18} color="#24CEFF" /> Personalized Workout Generator (By Physical Level)
            </h3>
            <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: '4px 0 0' }}>
              Generates progressive sets, reps, rest intervals, warm-up & cooldown tailored to your saved level: <strong style={{ color: '#38E5A9' }}>{physical.trainingLevel || 'BEGINNER'}</strong>.
              {physical.limitationsOrInjuries ? ` Safely adjusted for: ${physical.limitationsOrInjuries}.` : ''}
            </p>
          </div>
          <Link to="/workouts" className="btn btn-sm">Full Readiness</Link>
        </div>

        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'end', marginBottom: 14 }}>
          <div className="form-field" style={{ marginBottom: 0, minWidth: 180 }}>
            <label>Physical Level</label>
            <select
              className="input"
              value={physical.trainingLevel || 'BEGINNER'}
              onChange={(e) => setPhysical({ ...physical, trainingLevel: e.target.value })}
            >
              <option value="BEGINNER">Beginner (2 sets, gentle)</option>
              <option value="INTERMEDIATE">Intermediate (3 sets, standard)</option>
              <option value="ADVANCED">Advanced (4 sets, tempo)</option>
              <option value="EXPERT">Expert (4 sets, high-control)</option>
            </select>
          </div>
          <div className="form-field" style={{ marginBottom: 0, minWidth: 170 }}>
            <label>Workout Focus</label>
            <select className="input" value={focusCategory} onChange={(e) => setFocusCategory(e.target.value)}>
              {FOCUS_OPTIONS.map((f) => (
                <option key={f} value={f}>{f}</option>
              ))}
            </select>
          </div>
          <button type="button" className="btn btn-primary" onClick={generateLevelWorkout} disabled={generatingWorkout}>
            <Dumbbell size={15} /> {generatingWorkout ? 'Generating...' : 'Generate Level Workout'}
          </button>
        </div>

        {workouts.length === 0 ? (
          <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: 0 }}>
            No generated workout missions yet. Select your physical level & focus above and click <strong>Generate Level Workout</strong>.
          </p>
        ) : (
          <div className="grid-2" style={{ gap: 12 }}>
            {workouts.slice(0, 6).map((w) => (
              <div key={w.id} className="rpg-card" style={{ padding: 14, display: 'grid', gap: 8 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start', gap: 8 }}>
                  <div>
                    <strong style={{ fontSize: 14.5, color: '#EAF6FF' }}>{w.title}</strong>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
                      <span className="badge badge-cyan">{w.difficulty}</span>
                      <span className="badge badge-arcane">{w.focusCategory}</span>
                      <span className="badge badge-gold">+{w.xpReward} XP</span>
                      <span className={`badge ${w.status === 'COMPLETED' ? 'badge-emerald' : ''}`}>{w.status}</span>
                    </div>
                  </div>
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  <strong>Warm-up:</strong> {w.warmup}
                </div>
                <div style={{ display: 'grid', gap: 6 }}>
                  {(w.exercises || []).map((ex, idx) => (
                    <div key={idx} style={{ padding: '7px 10px', borderRadius: 8, background: 'rgba(0, 14, 36, 0.72)', border: '1px solid rgba(36, 206, 255, 0.18)', fontSize: 12 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6 }}>
                        <strong style={{ color: 'var(--text-primary)' }}>{ex.name}</strong>
                        <span className="mono" style={{ color: '#38E5A9' }}>{ex.sets} × {ex.repsOrDuration}</span>
                      </div>
                      <div style={{ color: 'var(--text-muted)', marginTop: 2 }}>
                        Rest {ex.restSeconds}s · {ex.techniqueInstructions}
                      </div>
                    </div>
                  ))}
                </div>
                <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                  <strong>Cooldown:</strong> {w.cooldownAndRecovery}
                </div>
                {w.status !== 'COMPLETED' && (
                  <button type="button" className="btn btn-sm btn-emerald" onClick={() => setCompleteTarget(w)}>
                    <CheckCircle2 size={14} /> Complete & Claim +{w.xpReward} XP
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Physical Performance Logger */}
      <div className="grid-2">
        <form className="rpg-card" onSubmit={logExercise}>
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', marginBottom: 12 }}>
            <Plus size={16} /> Log Exercise Performance & PR
          </h3>
          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field">
              <label>Exercise</label>
              <input className="input" value={exerciseForm.exerciseName} onChange={(e) => setExerciseForm({ ...exerciseForm, exerciseName: e.target.value })} required placeholder="Push-ups, Pull-ups, Squats, Plank, Run" />
            </div>
            <div className="form-field">
              <label>Category</label>
              <select className="input" value={exerciseForm.category} onChange={(e) => setExerciseForm({ ...exerciseForm, category: e.target.value })}>
                {['STRENGTH', 'CARDIO', 'RUNNING', 'WALKING', 'MOBILITY', 'FLEXIBILITY', 'CORE', 'BODYWEIGHT', 'RECOVERY', 'CONDITIONING'].map((c) => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>
            <div className="form-field"><label>Sets</label><input className="input" type="number" value={exerciseForm.sets} onChange={(e) => setExerciseForm({ ...exerciseForm, sets: e.target.value })} /></div>
            <div className="form-field"><label>Reps</label><input className="input" type="number" value={exerciseForm.reps} onChange={(e) => setExerciseForm({ ...exerciseForm, reps: e.target.value })} /></div>
            <div className="form-field"><label>Duration (min)</label><input className="input" type="number" value={exerciseForm.durationMinutes} onChange={(e) => setExerciseForm({ ...exerciseForm, durationMinutes: e.target.value })} /></div>
            <div className="form-field"><label>Distance (km)</label><input className="input" type="number" step="0.1" value={exerciseForm.distanceKm} onChange={(e) => setExerciseForm({ ...exerciseForm, distanceKm: e.target.value })} /></div>
          </div>
          <button type="submit" className="btn btn-primary" disabled={loggingExercise} style={{ width: '100%' }}>
            <Activity size={14} /> {loggingExercise ? 'Recording...' : 'Record Performance'}
          </button>
        </form>

        <div className="rpg-card">
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--emerald)', marginBottom: 12 }}>
            Recorded Physical Performance History
          </h3>
          {!(physical.exerciseLogs?.length) ? (
            <p style={{ color: 'var(--text-secondary)', fontSize: 13 }}>No exercise logs recorded yet. Log your first real session on the left.</p>
          ) : (
            <div style={{ display: 'grid', gap: 8, maxHeight: 300, overflowY: 'auto' }}>
              {physical.exerciseLogs.map((log) => (
                <div key={log.id} className="rpg-card" style={{ padding: 10 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <strong>{log.exerciseName}</strong>
                    <span className="badge badge-cyan">{log.category}</span>
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>
                    {log.sets ? `${log.sets} sets ` : ''}{log.reps ? `× ${log.reps} reps ` : ''}
                    {log.durationMinutes ? `· ${log.durationMinutes} min ` : ''}
                    {log.distanceKm ? `· ${log.distanceKm} km ` : ''}
                    · {new Date(log.recordedAt).toLocaleDateString()}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {completeTarget && (
        <div className="modal-backdrop" onClick={() => setCompleteTarget(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ color: 'var(--gold-bright)', marginBottom: 8 }}>
              Log Verified Completion — {completeTarget.title}
            </h3>
            <form onSubmit={completeWorkout}>
              <div className="form-field">
                <label>Completion Evidence (sets, effort, how you felt — min 8 chars)</label>
                <textarea
                  className="textarea"
                  required
                  minLength={8}
                  value={completeEvidence}
                  onChange={(e) => setCompleteEvidence(e.target.value)}
                  placeholder="e.g. Completed warm-up, 3x12 standard push-ups, squats, and 5 min stretch with controlled form."
                />
              </div>
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn" onClick={() => setCompleteTarget(null)}>Cancel</button>
                <button type="submit" className="btn btn-emerald">Verify & Claim +{completeTarget.xpReward} XP</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
