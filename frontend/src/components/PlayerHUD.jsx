import React from 'react';
import { Award, Bell, BookOpen, Briefcase, CalendarDays, GitBranch, HeartPulse, Home, RefreshCw, Shield, Target, WifiOff } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import CharacterAvatar from './CharacterAvatar';

const TOP_NAV = [
  { to: '/dashboard', label: 'Home', icon: Home },
  { to: '/schedule', label: 'Schedule', icon: CalendarDays },
  { to: '/career', label: 'Government Jobs', icon: Briefcase },
  { to: '/ai/modes', label: 'Exam Prep', icon: BookOpen },
  { to: '/missions', label: 'Quests', icon: Target },
  { to: '/physical', label: 'Physical', icon: HeartPulse },
  { to: '/skills', label: 'Skills', icon: GitBranch },
  { to: '/achievements', label: 'Achievements', icon: Award },
];

export default function PlayerHUD({
  stats,
  profileView,
  unreadNotifs = 0,
  isOnline = true,
  pendingCount = 0,
  onSyncNow,
}) {
  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Player';
  const avatarUrl = profileView?.profile?.avatarUrl;

  return (
    <header className="lq-ref-header">
      {/* Left Brand Crest */}
      <NavLink to="/dashboard" className="lq-ref-brand" style={{ textDecoration: 'none' }}>
        <div className="lq-ref-emblem">
          <Shield size={24} strokeWidth={2.2} />
        </div>
        <div style={{ lineHeight: 1 }}>
          <div className="lq-ref-brand-title">LIFEQUEST</div>
          <div className="lq-ref-brand-sub">Government Job RPG</div>
        </div>
      </NavLink>

      {/* Center 7-Item Bordered Navigation Pill */}
      <nav className="lq-ref-topnav" aria-label="Primary sections">
        {TOP_NAV.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) => `lq-ref-topnav-item ${isActive ? 'active' : ''}`}
            >
              <Icon size={16} />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      {/* Right Utility: Status + Bell + Avatar */}
      <div className="lq-ref-header-right">
        {!isOnline && (
          <span className="badge badge-crimson" title="Offline Mode">
            <WifiOff size={12} />
          </span>
        )}
        {pendingCount > 0 && (
          <button type="button" className="btn btn-sm btn-cyan" onClick={onSyncNow} title="Sync queued actions">
            <RefreshCw size={13} /> {pendingCount}
          </button>
        )}
        <NavLink to="/notifications" className="lq-ref-bell" aria-label="Notifications">
          <Bell size={19} />
          {unreadNotifs > 0 && <span className="lq-ref-bell-badge">{unreadNotifs > 9 ? '9+' : unreadNotifs}</span>}
        </NavLink>
        <NavLink to="/profile" className="lq-ref-avatar-link" aria-label="Player Profile">
          <CharacterAvatar avatarUrl={avatarUrl} playerName={playerName} size={38} />
        </NavLink>
      </div>
    </header>
  );
}
