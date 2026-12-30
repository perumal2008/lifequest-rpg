import React from 'react';
import { AlertTriangle, Bell, CheckCircle2, Coins, Flame, Gem, Loader2, RefreshCw, WifiOff } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import { useOffline } from '../context/OfflineContext';
import { useTheme } from '../context/ThemeContext';
import CharacterAvatar from './CharacterAvatar';
import ConnectionStatus from './loading/ConnectionStatus';
import ThemeToggle from './ThemeToggle';

export default function PlayerHUD({
  stats,
  profileView,
  unreadNotifs = 0,
  isOnline: isOnlineProp,
  pendingCount: pendingProp,
  onSyncNow,
}) {
  const offline = useOffline();
  const isOnline = typeof isOnlineProp === 'boolean' ? isOnlineProp : offline.isOnline;
  const pendingCount = typeof pendingProp === 'number' && pendingProp > 0 ? pendingProp : offline.pendingCount;
  const syncState = offline.syncState || (isOnline ? 'ONLINE' : 'OFFLINE');
  const lastSyncedAt = offline.lastSyncedAt;
  const handleSync = onSyncNow || offline.syncNow;
  const { isLight, isGreen, isFire } = useTheme();
  const playerName = stats?.playerName || profileView?.profile?.playerName || 'Hunter';
  const avatarUrl = profileView?.profile?.avatarUrl;
  const streak = Number(stats?.currentStreak ?? profileView?.profile?.currentStreak ?? 0);
  const gems = stats?.gems ?? profileView?.profile?.gems ?? null;
  const gold = stats?.gold ?? profileView?.profile?.gold ?? null;
  const logoSrc = isFire
    ? '/assets/logo-fire.svg'
    : isGreen
      ? '/assets/logo-green.svg'
      : isLight
        ? '/assets/logo-light.svg'
        : '/assets/logo-dark.svg';

  return (
    <header className="lq-ref-header">
      {/* Left Brand Crest */}
      <NavLink to="/dashboard" className="lq-ref-brand" style={{ textDecoration: 'none' }}>
        <img
          src={logoSrc}
          alt="LIFEQUEST Real Life RPG"
          style={{ height: 42, width: 'auto', display: 'block' }}
        />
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

        {syncState === 'OFFLINE' && (
          <span className="lq-sync-pill lq-sync-pill--offline" title={lastSyncedAt ? `Offline · Last synced ${new Date(lastSyncedAt).toLocaleTimeString()}` : 'Offline Mode'}>
            <WifiOff size={12} /> Offline{pendingCount > 0 ? ` (${pendingCount})` : ''}
          </span>
        )}
        {syncState === 'SYNCING' && (
          <span className="lq-sync-pill lq-sync-pill--syncing" title="Synchronizing queued actions">
            <Loader2 size={12} className="lq-spin" /> Syncing{pendingCount > 0 ? ` (${pendingCount})` : '...'}
          </span>
        )}
        {syncState === 'SYNC_COMPLETE' && (
          <span className="lq-sync-pill lq-sync-pill--complete" title={lastSyncedAt ? `Synced at ${new Date(lastSyncedAt).toLocaleTimeString()}` : 'Sync complete'}>
            <CheckCircle2 size={12} /> Synced
          </span>
        )}
        {syncState === 'SYNC_FAILED' && (
          <button
            type="button"
            className="lq-sync-pill lq-sync-pill--failed"
            onClick={handleSync}
            title={offline.lastError || 'Sync failed — click to retry'}
          >
            <AlertTriangle size={12} /> Retry Sync ({pendingCount})
          </button>
        )}
        {syncState === 'ONLINE' && pendingCount > 0 && (
          <button type="button" className="btn btn-sm btn-cyan" onClick={handleSync} title="Sync queued actions">
            <RefreshCw size={13} /> Sync {pendingCount}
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
