import React from 'react';
import { Bell, Bot, Flame, RefreshCw, Terminal, WifiOff } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import LevelBadge from './LevelBadge';
import XPProgressBar from './XPProgressBar';

export default function PlayerHUD({
  title,
  stats,
  dailyCompletedCount = 0,
  dailyTotalCount = 0,
  unreadNotifs = 0,
  isOnline = true,
  pendingCount = 0,
  onSyncNow,
  onOpenCommands,
  onToggleAiDock,
}) {
  return (
    <header className="desktop-hud-bar">
      <div style={{ display: 'flex', alignItems: 'center', gap: 14, minWidth: 0, flex: '0 1 280px', overflow: 'hidden' }}>
        <div style={{ minWidth: 0, overflow: 'hidden' }}>
          <div className="rpg-title" style={{ fontSize: 15.5, color: 'var(--gold-bright)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
            {title || 'LIFEQUEST RPG'}
          </div>
          <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 8, whiteSpace: 'nowrap' }}>
            <span>{stats?.primaryClassDisplay || 'Balanced Specialist'}</span>
            <span>·</span>
            <span className="mono" style={{ color: 'var(--blue)' }}>Daily {dailyCompletedCount}/{dailyTotalCount}</span>
          </div>
        </div>
      </div>

      {/* Center Live RPG Stats Strip */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 14, flex: 1, maxWidth: 500 }}>
        <LevelBadge level={stats?.level || 1} rank={stats?.rank || 'Beginner'} />
        <div style={{ flex: 1, minWidth: 160 }}>
          <XPProgressBar
            current={stats?.currentLevelXp || 0}
            max={stats?.xpForNextLevel || 500}
            percentage={stats?.levelProgressPercentage || 0}
            label={`Total ${stats?.totalXp ?? 0} XP`}
          />
        </div>
        <div className="badge badge-gold" title="Current active streak">
          <Flame size={12} /> {stats?.currentStreak ?? 0}d
        </div>
      </div>

      {/* Right HUD Actions */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
        {!isOnline && (
          <span className="badge badge-crimson">
            <WifiOff size={12} /> Offline
          </span>
        )}
        {pendingCount > 0 && (
          <button className="btn btn-sm btn-cyan" onClick={onSyncNow}>
            <RefreshCw size={13} /> Sync ({pendingCount})
          </button>
        )}
        <button className="btn btn-sm" onClick={onOpenCommands} title="Execute 15 RPG Commands">
          <Terminal size={14} /> Cmd
        </button>
        <button className="btn btn-sm btn-arcane" onClick={onToggleAiDock} title="Toggle Collapsible AI System">
          <Bot size={14} /> THE SYSTEM
        </button>
        <NavLink to="/notifications" className="btn btn-sm" aria-label="Notifications">
          <Bell size={14} />
          {unreadNotifs > 0 && <span className="badge badge-gold">{unreadNotifs}</span>}
        </NavLink>
      </div>
    </header>
  );
}
