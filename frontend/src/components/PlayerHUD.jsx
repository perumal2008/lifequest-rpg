import React from 'react';
import { Bell, Coins, Flame, Gem, RefreshCw, Shield, WifiOff } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import CharacterAvatar from './CharacterAvatar';
import ConnectionStatus from './loading/ConnectionStatus';
import ThemeToggle from './ThemeToggle';

export default function PlayerHUD({
  stats,
  profileView,
  unreadNotifs = 0,
  isOnline = true,
  pendingCount = 0,
  onSyncNow,
}) {
  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Hunter';
  const avatarUrl = profileView?.profile?.avatarUrl;
  const streak = Number(stats?.currentStreak ?? profileView?.profile?.currentStreak ?? 0);
  const gems = stats?.gems ?? profileView?.profile?.gems ?? null;
  const gold = stats?.gold ?? profileView?.profile?.gold ?? null;

  return (
    <header className="lq-ref-header">
      {/* Left Brand Crest */}
      <NavLink to="/dashboard" className="lq-ref-brand" style={{ textDecoration: 'none' }}>
        <div className="lq-ref-emblem">
          <Shield size={22} strokeWidth={2.2} />
        </div>
        <div style={{ lineHeight: 1 }}>
          <div className="lq-ref-brand-title">LIFEQUEST</div>
          <div className="lq-ref-brand-sub">Real Life RPG</div>
        </div>
      </NavLink>

      {/* Center Welcome Message */}
      <div className="lq-ref-topnav">
        <div className="lq-dual-welcome">
          <span className="lq-dual-welcome-title">Welcome back, {playerName}!</span>
          <span className="lq-dual-welcome-sub">Keep going. You&apos;re doing great!</span>
        </div>
      </div>

      {/* Right Utility: Currencies + Streak + Connection + Theme Toggle + Bell + Avatar */}
      <div className="lq-ref-header-right">
        {typeof gems === 'number' && (
          <span className="lq-dual-currency-pill" title="Gems">
            <Gem size={14} color="var(--primary-purple)" />
            <span>{gems.toLocaleString()}</span>
          </span>
        )}
        {typeof gold === 'number' && (
          <span className="lq-dual-currency-pill" title="Gold">
            <Coins size={14} color="var(--gold)" />
            <span>{gold.toLocaleString()}</span>
          </span>
        )}
        <span className="lq-dual-currency-pill" title="Current Streak">
          <Flame size={14} color="#F97316" />
          <span>{streak} Day Streak</span>
        </span>

        <ConnectionStatus compact />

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
          <Bell size={18} />
          {unreadNotifs > 0 && <span className="lq-ref-bell-badge">{unreadNotifs > 9 ? '9+' : unreadNotifs}</span>}
        </NavLink>

        <ThemeToggle />

        <NavLink to="/profile" className="lq-ref-avatar-link" aria-label="Player Profile">
          <CharacterAvatar avatarUrl={avatarUrl} playerName={playerName} size={36} />
        </NavLink>
      </div>
    </header>
  );
}
