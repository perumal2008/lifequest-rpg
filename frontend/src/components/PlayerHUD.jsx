import React from 'react';
import { Award, Bell, BookOpen, Bot, Briefcase, GitBranch, HeartPulse, Home, RefreshCw, Target, Terminal, WifiOff } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import LevelBadge from './LevelBadge';

const TOP_NAV = [
  { to: '/dashboard', label: 'Home', icon: Home },
  { to: '/career', label: 'Government Jobs', icon: Briefcase },
  { to: '/ai/modes', label: 'Exam Prep', icon: BookOpen },
  { to: '/missions', label: 'Quests', icon: Target },
  { to: '/physical', label: 'Physical', icon: HeartPulse },
  { to: '/skills', label: 'Skills', icon: GitBranch },
  { to: '/achievements', label: 'Achievements', icon: Award },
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
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0, flex: 1 }}>
        <div className="rpg-title" style={{ fontSize: 13, color: 'var(--holo-highlight)', whiteSpace: 'nowrap', flexShrink: 0 }}>
          {title === 'Character Status Window' ? 'STATUS' : (title || 'LIFEQUEST')}
        </div>
        <nav className="top-holo-nav" aria-label="Quick sections" style={{ overflowX: 'auto', scrollbarWidth: 'none' }}>
          {TOP_NAV.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink key={item.to} to={item.to} className={({ isActive }) => `top-holo-link ${isActive ? 'active' : ''}`} style={{ padding: '5px 8px', fontSize: 11.5, display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                <Icon size={13} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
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
        <button className="btn btn-sm btn-arcane" onClick={onToggleAiDock} title="Toggle Collapsible AI System" aria-label="Toggle THE SYSTEM">
          <Bot size={14} />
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
