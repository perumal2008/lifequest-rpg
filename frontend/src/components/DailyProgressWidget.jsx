import React from 'react';
import { Flame, Play, RefreshCw, Target } from 'lucide-react';
import { Link } from 'react-router-dom';

export default function DailyProgressWidget({
  dailyCompleted = 0,
  dailyTotal = 0,
  dailyXp = 0,
  onStartDay,
  onEndDay,
  onRefresh,
  busy = false,
}) {
  const pct = dailyTotal > 0 ? Math.round((dailyCompleted / dailyTotal) * 100) : 0;

  return (
    <div className="rpg-card blue-frame">
      <div className="card-header">
        <div>
          <div className="stat-label" style={{ color: 'var(--blue)' }}>Daily Campaign HUD</div>
          <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Flame size={17} color="var(--gold)" /> Today’s Quest Progress: {dailyCompleted} / {dailyTotal}
          </h3>
        </div>
        <span className="badge badge-emerald">+{dailyXp} XP Today</span>
      </div>

      <div className="xp-bar-track" style={{ marginBottom: 12 }}>
        <div className="xp-bar-fill" style={{ width: `${pct}%`, background: 'linear-gradient(90deg, var(--blue), var(--emerald))' }} />
      </div>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
        <button className="btn btn-primary btn-sm" disabled={busy} onClick={onStartDay}>
          <Play size={14} /> START DAY
        </button>
        <Link to="/missions/daily" className="btn btn-cyan btn-sm">
          <Target size={14} /> UPDATE QUESTS
        </Link>
        <button className="btn btn-arcane btn-sm" disabled={busy} onClick={onEndDay}>
          END DAY REPORT
        </button>
        {onRefresh && (
          <button className="btn btn-sm" onClick={onRefresh} aria-label="Refresh">
            <RefreshCw size={14} />
          </button>
        )}
      </div>
    </div>
  );
}
