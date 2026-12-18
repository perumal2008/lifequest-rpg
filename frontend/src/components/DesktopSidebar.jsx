import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Award,
  Backpack,
  BarChart3,
  Bell,
  Bot,
  Briefcase,
  ChevronLeft,
  ChevronRight,
  Compass,
  Dumbbell,
  Flame,
  GitBranch,
  HeartPulse,
  LayoutDashboard,
  LogOut,
  Settings,
  Shield,
  Swords,
  Target,
  User,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';
import CharacterAvatar from './CharacterAvatar';
import LevelBadge from './LevelBadge';
import XPProgressBar from './XPProgressBar';

export default function DesktopSidebar({
  collapsed,
  onToggleCollapse,
  mobileOpen,
  onCloseMobile,
  stats,
  profileView,
  unreadNotifs = 0,
  isOnline = true,
  onLogout,
}) {
  const navItems = [
    { to: '/dashboard', label: 'Character Status', icon: LayoutDashboard },
    { to: '/career', label: 'Gov Jobs & Exams', icon: Briefcase },
    { to: '/physical', label: 'Physical Status', icon: HeartPulse },
    { to: '/missions', label: 'Quest Board', icon: Target, exact: true },
    { to: '/missions/main', label: 'Main Quests', icon: Compass },
    { to: '/missions/daily', label: 'Daily Missions', icon: Flame },
    { to: '/missions/boss', label: 'Boss Battles', icon: Swords },
    { to: '/skills', label: 'Skill Tree', icon: GitBranch },
    { to: '/achievements', label: 'Achievements', icon: Award },
    { to: '/inventory', label: 'Inventory', icon: Backpack },
    { to: '/workouts', label: 'Workout Arena', icon: Dumbbell },
    { to: '/ai', label: 'AI Game Master', icon: Bot, isAi: true },
    { to: '/analytics', label: 'Analytics', icon: BarChart3 },
    { to: '/settings', label: 'Settings', icon: Settings },
  ];

  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Player';
  const avatarUrl = profileView?.profile?.avatarUrl;

  return (
    <aside className={`desktop-sidebar ${collapsed ? 'collapsed' : ''} ${mobileOpen ? 'mobile-drawer-open' : ''}`}>
      <div className="sidebar-top-row">
        <div className="brand-crest">
          <Shield size={19} />
        </div>
        {!collapsed && (
          <div style={{ flex: 1, minWidth: 0 }}>
            <div className="rpg-title" style={{ fontSize: 15, color: 'var(--gold-bright)' }}>
              LIFEQUEST
            </div>
            <div style={{ fontSize: 10.5, color: 'var(--text-muted)' }}>RPG SYSTEM</div>
          </div>
        )}
        <button
          type="button"
          className="btn btn-sm desktop-only"
          style={{ padding: '4px 6px' }}
          onClick={onToggleCollapse}
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
        >
          {collapsed ? <ChevronRight size={14} /> : <ChevronLeft size={14} />}
        </button>
        <button
          type="button"
          className="btn btn-sm mobile-only"
          style={{ padding: '4px 6px' }}
          onClick={onCloseMobile}
          aria-label="Close drawer"
        >
          <X size={15} />
        </button>
      </div>

      {/* Player Identity Mini-Card */}
      {!collapsed ? (
        <div className="rpg-card gold-frame" style={{ padding: 11, marginBottom: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 8 }}>
            <CharacterAvatar avatarUrl={avatarUrl} playerName={playerName} size={40} />
            <div style={{ minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: 13.5, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                {playerName}
              </div>
              <div style={{ fontSize: 11, color: 'var(--text-secondary)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                {stats?.primaryClassDisplay || 'Balanced Specialist'}
              </div>
            </div>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
            <LevelBadge level={stats?.level || 1} rank={stats?.rank || 'Beginner'} compact />
            <span className="mono" style={{ fontSize: 11, color: 'var(--gold-bright)' }}>{stats?.totalXp ?? 0} XP</span>
          </div>
          <XPProgressBar
            current={stats?.currentLevelXp || 0}
            max={stats?.xpForNextLevel || 500}
            percentage={stats?.levelProgressPercentage || 0}
            compact
          />
        </div>
      ) : (
        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: 12 }}>
          <CharacterAvatar avatarUrl={avatarUrl} playerName={playerName} size={42} />
        </div>
      )}

      {/* 12 Primary Game Navigation Items */}
      <nav className="sidebar-nav-list" aria-label="Game navigation">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={Boolean(item.exact || item.to === '/ai')}
              onClick={onCloseMobile}
              title={collapsed ? item.label : undefined}
              className={({ isActive }) => `game-nav-link ${item.isAi ? 'ai-link' : ''} ${isActive ? 'active' : ''}`}
            >
              <Icon size={17} style={{ flexShrink: 0 }} />
              {!collapsed && <span>{item.label}</span>}
            </NavLink>
          );
        })}
      </nav>

      {/* Bottom Status & System Controls */}
      <div className="sidebar-footer">
        {!collapsed && (
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: 11.5, padding: '2px 6px' }}>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, color: isOnline ? 'var(--emerald)' : 'var(--red)' }}>
              {isOnline ? <Wifi size={13} /> : <WifiOff size={13} />}
              {isOnline ? 'System Online' : 'Offline Mode'}
            </span>
            <NavLink to="/notifications" onClick={onCloseMobile} style={{ display: 'inline-flex', alignItems: 'center', gap: 4, color: 'var(--gold-bright)' }}>
              <Bell size={13} /> {unreadNotifs}
            </NavLink>
          </div>
        )}
        <div style={{ display: 'flex', gap: 6, flexDirection: collapsed ? 'column' : 'row' }}>
          <NavLink
            to="/profile"
            onClick={onCloseMobile}
            title="Profile & Status Screen"
            className="btn btn-sm"
            style={{ flex: 1 }}
          >
            <User size={14} /> {!collapsed && 'Profile'}
          </NavLink>
          <button
            type="button"
            onClick={onLogout}
            title="Logout"
            className="btn btn-sm btn-danger"
            style={{ flex: collapsed ? 1 : 0 }}
          >
            <LogOut size={14} />
          </button>
        </div>
      </div>
    </aside>
  );
}
