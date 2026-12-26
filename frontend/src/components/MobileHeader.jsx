import React from 'react';
import { Bell, Menu, Shield } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import ThemeToggle from './ThemeToggle';

export default function MobileHeader({ stats, profileView, unreadNotifs = 0, onOpenDrawer }) {
  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Hunter';
  const level = stats?.level || 1;
  const pct = Math.min(100, Math.max(0, stats?.levelProgressPercentage || 0));

  return (
    <header className="mobile-hud-header">
      <div className="mobile-hud-left">
        <button
          type="button"
          className="btn btn-sm mobile-icon-btn"
          onClick={onOpenDrawer}
          aria-label="Open menu"
        >
          <Menu size={18} />
        </button>

        <NavLink to="/dashboard" className="mobile-brand-pill" aria-label="LIFEQUEST Home">
          <Shield size={16} className="mobile-brand-shield" />
          <span className="rpg-title mobile-brand-text">LIFEQUEST</span>
        </NavLink>

        <div className="mobile-user-meta">
          <span className="mobile-user-name">{playerName}</span>
          <span className="badge badge-gold mobile-lv-pill">Lv.{level}</span>
        </div>
      </div>

      <div className="mobile-hud-right">
        <ThemeToggle />
        <NavLink
          to="/notifications"
          className="btn btn-sm mobile-icon-btn"
          aria-label="Notifications"
        >
          <Bell size={16} />
          {unreadNotifs > 0 && (
            <span className="mobile-notif-dot" aria-label={`${unreadNotifs} unread`}>
              {unreadNotifs > 9 ? '9+' : unreadNotifs}
            </span>
          )}
        </NavLink>
      </div>

      <div className="mobile-header-xp-line" aria-hidden="true">
        <div className="mobile-header-xp-fill" style={{ width: `${pct}%` }} />
      </div>
    </header>
  );
}
