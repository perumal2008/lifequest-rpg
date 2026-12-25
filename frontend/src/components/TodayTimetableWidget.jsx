import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CalendarClock, ChevronRight } from 'lucide-react';
import { apiClient } from '../services/apiClient';

function format12h(hhmm) {
  if (!hhmm || !hhmm.includes(':')) return hhmm || '';
  const [h, m] = hhmm.split(':').map(Number);
  const ampm = h >= 12 ? 'PM' : 'AM';
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${h12}:${String(m).padStart(2, '0')} ${ampm}`;
}

function formatCountdown(sec) {
  if (sec == null || Number.isNaN(sec)) return '--:--:--';
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
}

export default function TodayTimetableWidget({ initialSchedule = null }) {
  const [dayGroup, setDayGroup] = useState(initialSchedule?.dayGroup || null);
  const [sched, setSched] = useState(initialSchedule);
  const [countdown, setCountdown] = useState(initialSchedule?.secondsToNext ?? null);

  const load = async (dg = null) => {
    try {
      const url = dg ? `/schedule?dayGroup=${dg}` : '/schedule';
      const res = await apiClient.get(url);
      const d = res.data?.data;
      if (d) {
        setSched(d);
        setDayGroup(d.dayGroup);
        setCountdown(d.secondsToNext);
      }
    } catch {
      // non-fatal on dashboard
    }
  };

  useEffect(() => {
    if (initialSchedule) {
      setSched(initialSchedule);
      setDayGroup(initialSchedule.dayGroup);
      setCountdown(initialSchedule.secondsToNext);
      return;
    }
    load(null);
  }, [initialSchedule]);

  useEffect(() => {
    if (countdown == null) return undefined;
    const id = setInterval(() => setCountdown((c) => (c != null && c > 0 ? c - 1 : c)), 1000);
    return () => clearInterval(id);
  }, [countdown != null]);

  if (!sched) return null;

  const dp = sched.dailyProgress || {};
  const acts = sched.activities || [];
  const upcomingNotifs = acts.filter((a) => a.enabled && a.notificationEnabled).slice(0, 3);

  return (
    <section className="rpg-card blue-frame" aria-label="Today's Personal Timetable">
      <div className="card-header" style={{ marginBottom: 10, flexWrap: 'wrap', gap: 8 }}>
        <div>
          <h3 className="rpg-title" style={{ fontSize: 16.5, color: 'var(--text-primary)', display: 'flex', alignItems: 'center', gap: 8, margin: 0 }}>
            <CalendarClock size={18} color="#24CEFF" /> Today&apos;s Timetable ({sched.timezone || 'Asia/Kolkata'})
          </h3>
          <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 2 }}>
            {sched.dayOfWeek} · {sched.selectedDate} · Completion: <strong style={{ color: '#38E5A9' }}>{dp.completionPercent || 0}%</strong> ({dp.completedCount || 0}/{dp.questCount || 0}) · XP Today: <strong style={{ color: '#FFD36A' }}>+{dp.xpEarnedToday || 0}</strong>
          </div>
        </div>
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
          {[
            ['WEEKDAY', 'Mon–Fri'],
            ['SATURDAY', 'Sat'],
            ['SUNDAY', 'Sun'],
          ].map(([dg, lbl]) => (
            <button
              key={dg}
              type="button"
              className={`btn btn-sm ${dayGroup === dg ? 'btn-cyan' : ''}`}
              onClick={() => load(dg)}
            >
              {lbl}
            </button>
          ))}
          <Link to="/schedule" className="btn btn-sm btn-primary" style={{ textDecoration: 'none' }}>
            Open Full <ChevronRight size={13} />
          </Link>
        </div>
      </div>

      <div className="grid-3" style={{ gap: 10, marginBottom: 12 }}>
        <div style={{ padding: '8px 11px', borderRadius: 9, background: 'rgba(0, 18, 46, 0.78)', border: '1px solid rgba(36, 206, 255, 0.35)' }}>
          <div style={{ fontSize: 10.5, color: 'var(--text-accent-cyan)', fontWeight: 700 }}>CURRENT ACTIVITY</div>
          <div style={{ fontSize: 13.5, fontWeight: 700, color: 'var(--text-primary)' }}>{sched.currentActivity?.title || 'Open / Flexible Time'}</div>
          <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>
            {sched.currentActivity ? `${format12h(sched.currentActivity.startTime)} – ${format12h(sched.currentActivity.endTime)}` : 'No active block right now'}
          </div>
        </div>
        <div style={{ padding: '8px 11px', borderRadius: 9, background: 'rgba(0, 18, 46, 0.78)', border: '1px solid rgba(163, 78, 255, 0.35)' }}>
          <div style={{ fontSize: 10.5, color: 'var(--text-accent-purple)', fontWeight: 700 }}>NEXT ACTIVITY</div>
          <div style={{ fontSize: 13.5, fontWeight: 700, color: 'var(--text-primary)' }}>{sched.nextActivity?.title || 'None scheduled'}</div>
          <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>
            {sched.nextActivity ? `${format12h(sched.nextActivity.startTime)} – ${format12h(sched.nextActivity.endTime)}` : ''}
          </div>
        </div>
        <div style={{ padding: '8px 11px', borderRadius: 9, background: 'rgba(0, 18, 46, 0.78)', border: '1px solid rgba(255, 211, 106, 0.35)' }}>
          <div style={{ fontSize: 10.5, color: '#FFD36A', fontWeight: 700 }}>COUNTDOWN</div>
          <div className="mono" style={{ fontSize: 20, fontWeight: 800, color: '#FFD36A' }}>{formatCountdown(countdown)}</div>
        </div>
      </div>

      {acts.length > 0 && (
        <div style={{ display: 'grid', gap: 5, fontSize: 12.5, marginBottom: 10 }}>
          {acts.slice(0, 5).map((a) => (
            <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 8, padding: '4px 8px', borderRadius: 6, background: 'rgba(0, 16, 40, 0.55)' }}>
              <span style={{ color: '#EAF6FF' }}>
                <span className="mono" style={{ color: '#66DFFF', marginRight: 8 }}>{format12h(a.startTime)}</span>
                {a.title}
              </span>
              <span style={{ color: a.xpReward > 0 ? '#FFD36A' : 'var(--text-muted)' }}>{a.xpReward > 0 ? `+${a.xpReward} XP` : 'Rest'}</span>
            </div>
          ))}
        </div>
      )}

      {upcomingNotifs.length > 0 && (
        <div style={{ fontSize: 11.5, color: '#9FC0E3', display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
          <Bell size={13} color="#24CEFF" />
          <span>Upcoming alerts:</span>
          {upcomingNotifs.map((n) => (
            <span key={n.id} className="badge">{format12h(n.startTime)} {n.title}</span>
          ))}
        </div>
      )}
    </section>
  );
}
