import React from 'react';
import { NavLink } from 'react-router-dom';
import { useTheme } from '../context/ThemeContext';
import {
  Award,
  BarChart3,
  Bot,
  Briefcase,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  GitBranch,
  GraduationCap,
  HeartPulse,
  Home,
  LogOut,
  ScrollText,
  Settings,
  Skull,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';

export default function DesktopSidebar({
  collapsed,
  onToggleCollapse,
  mobileOpen,
  onCloseMobile,
  isOnline = true,
  onLogout,
}) {
  const { isLight, isGreen, isFire } = useTheme();
  const logoSrc = isFire
    ? '/assets/logo-fire.svg'
    : isGreen
      ? '/assets/logo-green.svg'
      : isLight
        ? '/assets/logo-light.svg'
        : '/assets/logo-dark.svg';
  const navItems = [
    { to: '/dashboard', label: 'Dashboard', icon: Home },
    { to: '/schedule', label: 'Schedule', icon: CalendarDays },
    { to: '/ai', label: 'AI Mentor', icon: Bot },
    { to: '/missions', label: 'Quests', icon: ScrollText },
    { to: '/skills', label: 'Skill Trees', icon: GitBranch },
    { to: '/physical', label: 'Physical Training', icon: HeartPulse },
    { to: '/achievements', label: 'Achievements', icon: Award },
    { to: '/career', label: 'Jobs & Career', icon: Briefcase },
    { to: '/tnpsc', label: 'TNPSC Exam Centre', icon: GraduationCap },
    { to: '/boss-raids', label: 'Boss Raids', icon: Skull },
    { to: '/analytics', label: 'Analytics', icon: BarChart3 },
    { to: '/settings', label: 'Settings', icon: Settings },
  ];

  return (
    <aside className={`desktop-sidebar ${collapsed ? 'collapsed' : ''} ${mobileOpen ? 'mobile-drawer-open' : ''}`}>
      <div className="desktop-only" style={{ padding: collapsed ? '6px 4px 10px' : '4px 6px 12px', display: 'flex', justifyContent: collapsed ? 'center' : 'flex-start' }}>
        <NavLink to="/dashboard" style={{ textDecoration: 'none', display: 'inline-flex', alignItems: 'center' }} aria-label="LIFEQUEST Home">
          <img
            src={collapsed ? '/assets/crystal-emblem.svg' : logoSrc}
            alt="LIFEQUEST Real Life RPG"
            style={{ height: collapsed ? 34 : 38, width: 'auto', display: 'block' }}
          />
        </NavLink>
      </div>

      <div className="sidebar-mobile-head mobile-only">
        <img
          src={logoSrc}
          alt="LIFEQUEST Real Life RPG"
          style={{ height: 32, width: 'auto', display: 'block' }}
        />
        <button
          type="button"
          className="btn btn-sm"
          style={{ padding: '4px 6px' }}
          onClick={onCloseMobile}
          aria-label="Close drawer"
        >
          <X size={15} />
        </button>
      </div>

      <nav className="sidebar-nav-list" aria-label="Game navigation">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={onCloseMobile}
              title={collapsed ? item.label : undefined}
              className={({ isActive }) => `game-nav-link ${isActive ? 'active' : ''}`}
            >
              <Icon size={17} style={{ flexShrink: 0 }} />
              {!collapsed && <span>{item.label}</span>}
            </NavLink>
          );
        })}

        {onLogout && (
          <button
            type="button"
            className="game-nav-link"
            onClick={() => {
              if (onCloseMobile) onCloseMobile();
              onLogout();
            }}
            title={collapsed ? 'Logout' : undefined}
            style={{ background: 'transparent', textAlign: 'left', width: '100%' }}
          >
            <LogOut size={17} style={{ flexShrink: 0 }} />
            {!collapsed && <span>Logout</span>}
          </button>
        )}
      </nav>

      <div className="sidebar-footer">
        {!collapsed && (
          <div className="lq-sidebar-quote">
            &ldquo;Your journey to greatness continues...&rdquo;
          </div>
        )}

        {!collapsed && (
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: 11, padding: '4px 6px 0', color: isOnline ? 'var(--emerald)' : 'var(--red)' }}>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
              {isOnline ? <Wifi size={12} /> : <WifiOff size={12} />}
              {isOnline ? 'Online' : 'Offline'}
            </span>
            <button
              type="button"
              className="btn btn-sm desktop-only"
              style={{ padding: '2px 6px', fontSize: 10 }}
              onClick={onToggleCollapse}
              aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            >
              {collapsed ? <ChevronRight size={12} /> : <ChevronLeft size={12} />}
            </button>
          </div>
        )}
        {collapsed && (
          <button
            type="button"
            className="btn btn-sm desktop-only"
            style={{ padding: '5px', justifyContent: 'center' }}
            onClick={onToggleCollapse}
            aria-label="Expand sidebar"
          >
            <ChevronRight size={13} />
          </button>
        )}
      </div>
    </aside>
  );
}
