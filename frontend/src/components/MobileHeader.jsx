import React from 'react';
import { Bell, Menu } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import CharacterAvatar from './CharacterAvatar';
import LevelBadge from './LevelBadge';
import ThemeToggle from './ThemeToggle';
import XPProgressBar from './XPProgressBar';

export default function MobileHeader({ stats, profileView, unreadNotifs = 0, onOpenDrawer }) {
  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Player';
  const avatarUrl = profileView?.profile?.avatarUrl;

  return (
    <header className="mobile-hud-header">
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, flex: 1, minWidth: 0 }}>
        <button className="btn btn-sm" style={{ padding: 7 }} onClick={onOpenDrawer} aria-label="Open menu">
          <Menu size={17} />
        </button>
        <CharacterAvatar avatarUrl={avatarUrl} playerName={playerName} size={38} />
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 3 }}>
            <span style={{ fontWeight: 700, fontSize: 13.5, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
              {playerName}
            </span>
            <LevelBadge level={stats?.level || 1} rank={stats?.rank || 'Beginner'} compact />
          </div>
          <XPProgressBar
            current={stats?.currentLevelXp || 0}
            max={stats?.xpForNextLevel || 500}
            percentage={stats?.levelProgressPercentage || 0}
            compact
          />
        </div>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
        <ThemeToggle />
        <NavLink to="/notifications" className="btn btn-sm" style={{ padding: '7px 10px' }} aria-label="Notifications">
          <Bell size={16} />
          {unreadNotifs > 0 && <span className="badge badge-gold">{unreadNotifs}</span>}
        </NavLink>
      </div>
    </header>
  );
}
