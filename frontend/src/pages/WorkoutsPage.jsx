import React, { useEffect, useState } from 'react';
import { AlertTriangle, CheckCircle2, Dumbbell, Plus } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { enqueueOfflineAction } from '../services/offlineQueue';

const FOCUS_OPTIONS = ['STRENGTH', 'CARDIO', 'ENDURANCE', 'MOBILITY', 'FLEXIBILITY', 'CORE', 'RECOVERY'];

export default function WorkoutsPage() {
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();

  const [readiness, setReadiness] = useState(null);
  const [workouts, setWorkouts] = useState([]);
  const [focusCategory, setFocusCategory] = useState('STRENGTH');
  const [form, setForm] = useState({
    fitnessExperience: 'BEGINNER',
    currentAbility: '',
    availableEquipment: 'Bodyweight, Mat',
    availableTrainingDaysPerWeek: 3,
    trainingDurationMinutes: 30,
    fitnessGoals: 'Strength, Endurance',
    physicalLimitations: '',
  });
  const [completeTarget, setCompleteTarget] = useState(null);
  const [evidence, setEvidence] = useState('');

  const load = async () => {
    try {
      const [rRes, wRes] = await Promise.all([apiClient.get('/workouts/readiness'), apiClient.get('/workouts')]);
      const rd = rRes.data.data;
      setReadiness(rd);
      if (rd?.readiness) {
        const r = rd.readiness;
        setForm({
          fitnessExperience: r.fitnessExperience || 'BEGINNER',
          currentAbility: r.currentAbility || '',
          availableEquipment: (r.availableEquipment || []).join(', '),
          availableTrainingDaysPerWeek: r.availableTrainingDaysPerWeek || 3,
          trainingDurationMinutes: r.trainingDurationMinutes || 30,
          fitnessGoals: (r.fitnessGoals || []).join(', '),
          physicalLimitations: r.physicalLimitations || '',
        });
      }
      setWorkouts(wRes.data.data || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const saveReadiness = async (e) => {
    e.preventDefault();
    try {
      await apiClient.put('/workouts/readiness', {
        ...form,
        availableEquipment: form.availableEquipment.split(',').map((s) => s.trim()).filter(Boolean),
        fitnessGoals: form.fitnessGoals.split(',').map((s) => s.trim()).filter(Boolean),
        availableTrainingDaysPerWeek: Number(form.availableTrainingDaysPerWeek),
        trainingDurationMinutes: Number(form.trainingDurationMinutes),
      });
      addToast('Fitness readiness profile saved.', 'success');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const generateWorkout = async () => {
    try {
      await apiClient.post('/workouts/generate', { focusCategory, physicalLevel: form.fitnessExperience });
      addToast(`Generated safe ${form.fitnessExperience} ${focusCategory} workout mission.`, 'success');
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const completeWorkout = async (e) => {
    e.preventDefault();
    if (!isOnline) {
      await enqueueOfflineAction({ type: 'COMPLETE_WORKOUT', workoutId: completeTarget.id, completionEvidence: evidence });
      await refreshQueueCount();
      addToast('Offline: workout completion queued safely for backend verification.', 'info');
      setCompleteTarget(null);
      setEvidence('');
      return;
    }
    try {
      const res = await apiClient.post(`/workouts/${completeTarget.id}/complete`, { completionEvidence: evidence });
      showReward({
        badge: 'WORKOUT ARENA CLEARED',
        title: res.data.data?.workout?.title || 'Workout Verified',
        subtitle: 'Physical conditioning logged to immutable ledger.',
        xp: res.data.data?.xpTransaction?.xpAmount || 0,
        achievements: res.data.data?.newlyUnlockedAchievements || [],
      });
      setCompleteTarget(null);
      setEvidence('');
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="Fitness & Workout Missions">
      <div className="alert alert-warning" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <AlertTriangle size={18} />
        <span>
          <strong>Safety First:</strong> Workouts start progressively based on your actual readiness and include warm-ups and rest days. Stop exercising immediately and seek medical help if you experience sharp pain, chest pain, dizziness, or unusual breathlessness.
        </span>
      </div>

      <div className="grid-2" style={{ marginBottom: 18 }}>
        <div className="rpg-card gold-frame">
          <h3 style={{ fontSize: 16, marginBottom: 12 }}>1. Physical Readiness Calibration</h3>
          <form onSubmit={saveReadiness}>
            <div className="grid-2">
              <div className="form-field">
                <label>Experience Level</label>
                <select className="select" value={form.fitnessExperience} onChange={(e) => setForm({ ...form, fitnessExperience: e.target.value })}>
                  <option value="BEGINNER">Beginner</option>
                  <option value="INTERMEDIATE">Intermediate</option>
                  <option value="ADVANCED">Advanced</option>
                  <option value="EXPERT">Expert</option>
                </select>
              </div>
              <div className="form-field"><label>Training Days / Week</label><input className="input" type="number" min={1} max={7} value={form.availableTrainingDaysPerWeek} onChange={(e) => setForm({ ...form, availableTrainingDaysPerWeek: e.target.value })} /></div>
            </div>
            <div className="form-field"><label>Current Ability (honest baseline)</label><input className="input" value={form.currentAbility} onChange={(e) => setForm({ ...form, currentAbility: e.target.value })} required placeholder="e.g. Can walk 25 min, 6 incline push-ups" /></div>
            <div className="grid-2">
              <div className="form-field"><label>Available Equipment</label><input className="input" value={form.availableEquipment} onChange={(e) => setForm({ ...form, availableEquipment: e.target.value })} /></div>
              <div className="form-field"><label>Duration (minutes)</label><input className="input" type="number" min={10} max={120} value={form.trainingDurationMinutes} onChange={(e) => setForm({ ...form, trainingDurationMinutes: e.target.value })} /></div>
            </div>
            <div className="form-field"><label>Fitness Goals</label><input className="input" value={form.fitnessGoals} onChange={(e) => setForm({ ...form, fitnessGoals: e.target.value })} /></div>
            <div className="form-field"><label>Physical Limitations or Injuries</label><input className="input" value={form.physicalLimitations} onChange={(e) => setForm({ ...form, physicalLimitations: e.target.value })} placeholder="None reported, or describe knee/back/shoulder limits" /></div>
            <button type="submit" className="btn btn-primary">Save Readiness Profile</button>
          </form>
        </div>

        <div className="rpg-card">
          <h3 style={{ fontSize: 16, marginBottom: 12 }}>2. Generate Progressive Workout</h3>
          {!readiness ? (
            <div className="alert alert-info">Complete and save your Fitness Readiness Calibration first to unlock safe progressive workout generation.</div>
          ) : (
            <>
              <div className="form-field">
                <label>Training Focus</label>
                <select className="select" value={focusCategory} onChange={(e) => setFocusCategory(e.target.value)}>
                  {FOCUS_OPTIONS.map((f) => <option key={f} value={f}>{f}</option>)}
                </select>
              </div>
              <button className="btn btn-cyan" onClick={generateWorkout}>
                <Plus size={15} /> Generate Safe Workout Mission
              </button>
              <p style={{ fontSize: 12.5, color: 'var(--text-muted)', marginTop: 12 }}>
                Calibrated to: <strong>{readiness.readiness?.fitnessExperience}</strong> · {readiness.readiness?.trainingDurationMinutes} min · Limitations: {readiness.readiness?.physicalLimitations}
              </p>
            </>
          )}
        </div>
      </div>

      <h3 style={{ fontSize: 17, marginBottom: 12 }}>Workout Sessions & History ({workouts.length})</h3>
      <div className="grid-2">
        {workouts.map((w) => (
          <div key={w.id} className="rpg-card">
            <div className="card-header">
              <div style={{ display: 'flex', gap: 6 }}>
                <span className={`badge ${w.status === 'COMPLETED' ? 'badge-emerald' : 'badge-gold'}`}>{w.status}</span>
                <span className="badge badge-arcane">{w.focusCategory}</span>
                <span className="badge">{w.difficulty}</span>
              </div>
              <span className="badge badge-gold">+{w.xpReward} XP</span>
            </div>
            <h4 style={{ fontSize: 16, marginBottom: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
              <Dumbbell size={17} color="var(--gold-400)" /> {w.title}
            </h4>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginBottom: 8 }}>
              <strong>Warm-up:</strong> {w.warmup}
            </div>
            <div style={{ display: 'grid', gap: 6, marginBottom: 10 }}>
              {(w.exercises || []).map((ex, i) => (
                <div key={i} style={{ padding: 8, borderRadius: 8, background: '#0c111b', fontSize: 12.5 }}>
                  <strong>{ex.name}</strong> — {ex.sets} sets × {ex.repsOrDuration} (Rest {ex.restSeconds}s)
                  <div style={{ color: 'var(--text-muted)', marginTop: 2 }}>{ex.techniqueInstructions}</div>
                </div>
              ))}
            </div>
            <div style={{ fontSize: 12, color: 'var(--text-muted)', marginBottom: 10 }}>
              <strong>Cooldown & Rest:</strong> {w.cooldownAndRecovery}
            </div>
            {w.status !== 'COMPLETED' ? (
              <button className="btn btn-sm btn-primary" onClick={() => setCompleteTarget(w)}>
                <CheckCircle2 size={14} /> Log Session Completion
              </button>
            ) : (
              <div className="badge badge-emerald">Completed: {w.completionEvidence}</div>
            )}
          </div>
        ))}
      </div>

      {completeTarget && (
        <div className="modal-backdrop" onClick={() => setCompleteTarget(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ color: 'var(--gold-400)', marginBottom: 10 }}>Log Workout Completion</h3>
            <form onSubmit={completeWorkout}>
              <div className="form-field">
                <label>Session Notes / Sets & Reps Completed (min 8 chars)</label>
                <textarea className="textarea" value={evidence} onChange={(e) => setEvidence(e.target.value)} required minLength={8} placeholder="e.g. Completed warm-up, 2x8 incline pushups, 2x12 squats, and 5 min stretch without pain." />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
                <button type="button" className="btn" onClick={() => setCompleteTarget(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Verify & Record XP</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
