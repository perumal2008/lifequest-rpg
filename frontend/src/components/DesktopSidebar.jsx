import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Award,
  BarChart3,
  BookOpen,
  Bot,
  Briefcase,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Compass,
  Flame,
  GitBranch,
  HeartPulse,
  LayoutDashboard,
  LogOut,
  Settings,
  Skull,
  User,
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
  const navItems = [
    { to: '/dashboard', label: 'Character', icon: User },
    { to: '/schedule', label: 'Schedule', icon: CalendarDays },
    { to: '/career', label: 'Government Jobs', icon: Briefcase },
    { to: '/ai/modes', label: 'Exam Preparation', icon: Compass },
    { to: '/syllabus', label: 'Syllabus', icon: BookOpen },
    { to: '/missions/daily', label: 'Daily Quests', icon: Flame },
    { to: '/boss-raids', label: 'Boss Raids', icon: Skull },
    { to: '/physical', label: 'Physical Training', icon: HeartPulse },
    { to: '/skills', label: 'Skill Trees', icon: GitBranch },
    { to: '/achievements', label: 'Achievements', icon: Award },
    { to: '/analytics', label: 'Analytics', icon: BarChart3 },
    { to: '/profile', label: 'Profile', icon: LayoutDashboard },
    { to: '/settings', label: 'Settings', icon: Settings },
  ];

  return (
    <aside className={`desktop-sidebar ${collapsed ? 'collapsed' : ''} ${mobileOpen ? 'mobile-drawer-open' : ''}`}>
      <div className="sidebar-mobile-head mobile-only">
        <span className="rpg-title" style={{ color: 'var(--cyan-bright)', fontSize: 15 }}>LIFEQUEST</span>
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

      {/* Exact 11-Item Reference Vertical Sidebar */}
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
      </nav>

      {/* Compact Utility Footer */}
      <div className="sidebar-footer">
        <NavLink
          to="/ai"
          onClick={onCloseMobile}
          title="AI Game Master"
          className={({ isActive }) => `game-nav-link ai-link ${isActive ? 'active' : ''}`}
          style={{ minHeight: 38, padding: '0 10px', fontSize: 12.5 }}
        >
          <Bot size={15} style={{ flexShrink: 0 }} />
          {!collapsed && <span>AI System</span>}
        </NavLink>
        {!collapsed && (
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: 11, padding: '0 6px', color: isOnline ? 'var(--emerald)' : 'var(--red)' }}>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
              {isOnline ? <Wifi size={12} /> : <WifiOff size={12} />}
              {isOnline ? 'Online' : 'Offline'}
            </span>
            <button
              type="button"
              className="btn btn-sm desktop-only"
              style={{ padding: '2px 5px', fontSize: 10 }}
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
        <button
          type="button"
          onClick={onLogout}
          title="Logout"
          className="btn btn-sm btn-danger"
          style={{ width: '100%', padding: '5px 8px', fontSize: 12 }}
        >
          <LogOut size={13} /> {!collapsed && 'Logout'}
        </button>
      </div>
    </aside>
  );
}
