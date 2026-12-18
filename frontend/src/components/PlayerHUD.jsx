import React from 'react';
import { Bell, Bot, RefreshCw, Terminal, WifiOff } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import LevelBadge from './LevelBadge';

const TOP_NAV = [
  { to: '/dashboard', label: 'Home' },
  { to: '/career', label: 'Government Jobs' },
  { to: '/missions', label: 'Quests' },
  { to: '/physical', label: 'Physical' },
  { to: '/skills', label: 'Skills' },
  { to: '/achievements', label: 'Achievements' },
];

export default function PlayerHUD({
  title,
  stats,
  unreadNotifs = 0,
  isOnline = true,
  pendingCount = 0,
  onSyncNow,
  onOpenCommands,
  onToggleAiDock,
}) {
  const level = stats?.level || 1;
  const xpRemaining = Math.max(0, (stats?.xpForNextLevel || 500) - (stats?.currentLevelXp || 0));

  return (
    <header className="desktop-hud-bar">
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, minWidth: 0, overflow: 'hidden' }}>
        <div className="rpg-title" style={{ fontSize: 14.5, color: 'var(--holo-highlight)', whiteSpace: 'nowrap' }}>
          {title || 'LIFEQUEST'}
        </div>
        <nav className="top-holo-nav" aria-label="Quick sections">
          {TOP_NAV.map((item) => (
            <NavLink key={item.to} to={item.to} className={({ isActive }) => `top-holo-link ${isActive ? 'active' : ''}`}>
              {item.label}
            </NavLink>
          ))}
        </nav>
      </div>

      {/* Right HUD Actions & Next Level Pill */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexShrink: 0 }}>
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
        <div className="badge badge-gold" style={{ padding: '5px 10px' }} title="XP remaining to next level">
          Next: {xpRemaining} XP · <LevelBadge level={level} rank={stats?.rank || 'Beginner'} />
        </div>
      </div>
    </header>
  );
}
