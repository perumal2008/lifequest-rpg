import React from 'react';
import { NavLink } from 'react-router-dom';
import { Bot, CalendarDays, GitBranch, Home, Swords, User } from 'lucide-react';

export default function BottomNavigation({ onTap }) {
  const tabs = [
    { to: '/dashboard', label: 'HOME', icon: Home },
    { to: '/schedule', label: 'SCHEDULE', icon: CalendarDays },
    { to: '/missions', label: 'QUESTS', icon: Swords },
    { to: '/skills', label: 'SKILLS', icon: GitBranch },
    { to: '/ai', label: 'AI', icon: Bot, isAi: true },
    { to: '/profile', label: 'PROFILE', icon: User },
  ];

  return (
    <nav className="mobile-bottom-nav" aria-label="Mobile RPG navigation">
      {tabs.map((tab) => {
        const Icon = tab.icon;
        return (
          <NavLink
            key={tab.to}
            to={tab.to}
            end={tab.to === '/ai'}
            onClick={() => onTap?.()}
            className={({ isActive }) => `mobile-nav-tab ${tab.isAi ? 'ai-tab' : ''} ${isActive ? 'active' : ''}`}
          >
            <Icon size={19} />
            <span>{tab.label}</span>
          </NavLink>
        );
      })}
    </nav>
  );
}
