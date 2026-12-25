import React, { useEffect, useState } from 'react';
import { CheckCircle2, Pause, Play, RotateCcw, Save, Timer } from 'lucide-react';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { triggerInstantDeviceNotification } from '../services/notifications';

export default function FocusModePanel({ focusSettings, onSettingsSaved, onSessionCompleted }) {
  const { addToast } = useToast();
  const { setHudStats, refreshGameHud, showReward } = useGameUi();

  const [settings, setSettings] = useState({
    focusMinutes: focusSettings?.focusMinutes || 25,
    breakMinutes: focusSettings?.breakMinutes || 5,
    altFocusMinutes: focusSettings?.altFocusMinutes || 30,
  });
  const [mode, setMode] = useState('POMODORO_25');
  const [plannedMinutes, setPlannedMinutes] = useState(focusSettings?.focusMinutes || 25);
  const [secondsLeft, setSecondsLeft] = useState((focusSettings?.focusMinutes || 25) * 60);
  const [running, setRunning] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [topic, setTopic] = useState('');
  const [notes, setNotes] = useState('');
  const [history, setHistory] = useState([]);
  const [saving, setSaving] = useState(false);

  const loadHistory = async () => {
    try {
      const res = await apiClient.get('/schedule/focus');
      setHistory(Array.isArray(res.data?.data) ? res.data.data : []);
    } catch {
      // non-fatal
    }
  };

  useEffect(() => { loadHistory(); }, []);

  useEffect(() => {
    if (focusSettings) {
      setSettings({
        focusMinutes: focusSettings.focusMinutes || 25,
        breakMinutes: focusSettings.breakMinutes || 5,
        altFocusMinutes: focusSettings.altFocusMinutes || 30,
      });
    }
  }, [focusSettings]);

  useEffect(() => {
    if (!running) return undefined;
    const id = setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          setRunning(false);
          triggerInstantDeviceNotification('Focus Session Timer Finished', `Your ${plannedMinutes}-minute ${mode} timer ended. Confirm completion to log it.`);
          addToast('Timer finished! Click Complete Session to record progress.', 'info');
          return 0;
        }
        return prev - 1;
      });
      setElapsedSeconds((e) => e + 1);
    }, 1000);
    return () => clearInterval(id);
  }, [running, plannedMinutes, mode, addToast]);

  const selectPreset = (nextMode, mins) => {
    setRunning(false);
    setMode(nextMode);
    setPlannedMinutes(mins);
    setSecondsLeft(mins * 60);
    setElapsedSeconds(0);
  };

  const handleSaveSettings = async () => {
    try {
      const res = await apiClient.put('/schedule/focus-settings', settings);
      addToast('Focus timer presets saved.', 'success');
      onSettingsSaved?.(res.data?.data);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleComplete = async () => {
    setRunning(false);
    setSaving(true);
    const actualMinutes = Math.max(1, Math.round(elapsedSeconds / 60) || plannedMinutes);
    try {
      const res = await apiClient.post('/schedule/focus', {
        mode,
        plannedMinutes,
        actualMinutes,
        status: 'COMPLETED',
        topic: topic.trim() || 'Focused Study Session',
        notes: notes.trim(),
      });
      const payload = res.data?.data || {};
      if (payload.stats) setHudStats(payload.stats);
      refreshGameHud();
      if (payload.xpAwarded > 0) {
        showReward({
          cyan: true,
          badge: `FOCUS COMPLETED! +${payload.xpAwarded} XP`,
          title: topic.trim() || `${actualMinutes}-min Focus Session`,
          subtitle: notes.trim() || 'Verified focus history saved.',
          xp: payload.xpAwarded,
        });
      } else {
        addToast('Focus session recorded (breaks / sessions under 10 min award 0 XP).', 'info');
      }
      setNotes('');
      setElapsedSeconds(0);
      setSecondsLeft(plannedMinutes * 60);
      loadHistory();
      onSessionCompleted?.();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  const mm = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const ss = String(secondsLeft % 60).padStart(2, '0');

  return (
    <div style={{ display: 'grid', gap: 14 }}>
      <div className="rpg-card blue-frame">
        <div className="card-header" style={{ marginBottom: 10 }}>
          <h3 className="rpg-title" style={{ fontSize: 16.5, display: 'flex', alignItems: 'center', gap: 8, color: 'var(--text-primary)' }}>
            <Timer size={18} color="#24CEFF" /> Distraction-Free Focus Mode
          </h3>
          <span className="badge badge-cyan">Starting timer = 0 XP · Complete ≥10m = +2 XP</span>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
          <button type="button" className={`btn btn-sm ${mode === 'POMODORO_25' ? 'btn-cyan' : ''}`} onClick={() => selectPreset('POMODORO_25', settings.focusMinutes)}>
            Focus {settings.focusMinutes}m
          </button>
          <button type="button" className={`btn btn-sm ${mode === 'SHORT_BREAK_5' ? 'btn-cyan' : ''}`} onClick={() => selectPreset('SHORT_BREAK_5', settings.breakMinutes)}>
            Break {settings.breakMinutes}m
          </button>
          <button type="button" className={`btn btn-sm ${mode === 'FOCUS_30' ? 'btn-cyan' : ''}`} onClick={() => selectPreset('FOCUS_30', settings.altFocusMinutes)}>
            Deep {settings.altFocusMinutes}m
          </button>
          <button type="button" className={`btn btn-sm ${mode === 'MEDITATION_10' ? 'btn-cyan' : ''}`} onClick={() => selectPreset('MEDITATION_10', 10)}>
            Meditation 10m
          </button>
        </div>

        <div style={{ textAlign: 'center', padding: '18px 10px', borderRadius: 12, background: 'rgba(0, 18, 46, 0.85)', border: '1px solid rgba(20, 193, 255, 0.45)', marginBottom: 12 }}>
          <div className="mono" style={{ fontSize: 48, fontWeight: 800, color: 'var(--cyan-accent)', letterSpacing: '0.06em', lineHeight: 1 }}>
            {mm}:{ss}
          </div>
          <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 6 }}>
            {mode} · Elapsed: {Math.floor(elapsedSeconds / 60)}m {elapsedSeconds % 60}s
          </div>
          <div style={{ display: 'flex', justifyContent: 'center', gap: 8, flexWrap: 'wrap', marginTop: 12 }}>
            {!running ? (
              <button type="button" className="btn btn-cyan" onClick={() => setRunning(true)} disabled={secondsLeft === 0}>
                <Play size={15} /> {elapsedSeconds > 0 ? 'Resume' : 'Start Focus'}
              </button>
            ) : (
              <button type="button" className="btn" onClick={() => setRunning(false)}>
                <Pause size={15} /> Pause
              </button>
            )}
            <button type="button" className="btn" onClick={() => { setRunning(false); setSecondsLeft(plannedMinutes * 60); setElapsedSeconds(0); }}>
              <RotateCcw size={15} /> Reset
            </button>
            <button type="button" className="btn btn-primary" onClick={handleComplete} disabled={saving}>
              <CheckCircle2 size={15} /> Complete & Save
            </button>
          </div>
        </div>

        <div className="grid-2" style={{ gap: 10, marginBottom: 10 }}>
          <input
            className="form-control"
            placeholder="Topic (e.g. TNPSC Polity Articles 12-35)"
            value={topic}
            onChange={(e) => setTopic(e.target.value)}
          />
          <input
            className="form-control"
            placeholder="What did you learn? (optional notes)"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
          />
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', fontSize: 12, color: 'var(--text-muted)' }}>
          <span>Custom presets (min):</span>
          <input type="number" min={5} max={120} className="form-control" style={{ width: 68, padding: '4px 8px' }} value={settings.focusMinutes} onChange={(e) => setSettings((s) => ({ ...s, focusMinutes: Number(e.target.value) || 25 }))} />
          <input type="number" min={1} max={30} className="form-control" style={{ width: 68, padding: '4px 8px' }} value={settings.breakMinutes} onChange={(e) => setSettings((s) => ({ ...s, breakMinutes: Number(e.target.value) || 5 }))} />
          <input type="number" min={5} max={120} className="form-control" style={{ width: 68, padding: '4px 8px' }} value={settings.altFocusMinutes} onChange={(e) => setSettings((s) => ({ ...s, altFocusMinutes: Number(e.target.value) || 30 }))} />
          <button type="button" className="btn btn-sm" onClick={handleSaveSettings}>
            <Save size={13} /> Save Presets
          </button>
        </div>
      </div>

      <div className="rpg-card">
        <div className="card-header" style={{ marginBottom: 8 }}>
          <strong className="rpg-title" style={{ fontSize: 14.5, color: 'var(--text-primary)' }}>Focus Session History ({history.length})</strong>
        </div>
        {history.length === 0 ? (
          <p style={{ fontSize: 12.5, color: 'var(--text-muted)', margin: 0 }}>No focus sessions logged yet. Start a timer and complete it to record your real history.</p>
        ) : (
          <div style={{ display: 'grid', gap: 8 }}>
            {history.slice(0, 10).map((fs) => (
              <div key={fs.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: '8px 10px', borderRadius: 8, background: 'rgba(0, 18, 46, 0.72)', border: '1px solid rgba(55, 170, 255, 0.25)' }}>
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 600, fontSize: 13, color: 'var(--text-primary)' }}>{fs.topic || fs.mode}</div>
                  <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                    {fs.sessionDate} · {fs.actualMinutes}m · {fs.mode}{fs.notes ? ` · ${fs.notes}` : ''}
                  </div>
                </div>
                <span className={`badge ${fs.xpAwarded > 0 ? 'badge-cyan' : ''}`}>+{fs.xpAwarded || 0} XP</span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
