import React from 'react';
import { Capacitor } from '@capacitor/core';
import { Link } from 'react-router-dom';
import { RefreshCw, Settings, Smartphone, Sparkles } from 'lucide-react';
import AppShell from '../components/AppShell';
import NotificationCenterWidget from '../components/NotificationCenterWidget';
import { useAuth } from '../context/AuthContext';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';

export default function SettingsPage() {
  const { session } = useAuth();
  const { isOnline, pendingCount, syncNow } = useOffline();
  const { addToast } = useToast();
  const {
    reducedMotion,
    setReducedMotion,
    hapticsEnabled,
    setHapticsEnabled,
    sidebarCollapsed,
    setSidebarCollapsed,
    performanceMode,
    setPerformanceMode,
    characterGender,
    setCharacterGender,
  } = useGameUi();

  const apiBase = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

  return (
    <AppShell title="Game & System Settings">
      <div className="grid-2">
        <div className="rpg-card">
          <h3 style={{ fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Settings size={18} color="var(--gold)" /> Account & Platform Sync
          </h3>
          <div style={{ fontSize: 13.5, display: 'grid', gap: 8 }}>
            <div><strong>Player Account:</strong> {session?.playerName} ({session?.email})</div>
            <div><strong>Runtime:</strong> <span className="badge badge-cyan">{Capacitor.isNativePlatform() ? 'Android Capacitor APK' : 'Desktop / Mobile Web'}</span></div>
            <div><strong>Backend API:</strong> <code className="mono">{apiBase}</code></div>
            <div><strong>Connection:</strong> {isOnline ? 'Online' : 'Offline Snapshot'}</div>
            <div><strong>Offline Queue:</strong> {pendingCount} pending action(s)</div>
          </div>
          <div style={{ display: 'flex', gap: 10, marginTop: 14, flexWrap: 'wrap' }}>
            <button className="btn btn-cyan btn-sm" onClick={syncNow}><RefreshCw size={14} /> Force Sync</button>
            <button className="btn btn-sm" onClick={() => addToast('RESET VIEW executed — all MongoDB records preserved.', 'info')}>RESET VIEW</button>
          </div>
        </div>

        <div className="rpg-card arcane-frame">
          <h3 style={{ fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Sparkles size={18} color="var(--purple)" /> Experience & Accessibility
          </h3>
          <div style={{ display: 'grid', gap: 10, fontSize: 13.5 }}>
            <label style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)' }}>
              <span>Reduced Motion (disables HUD sweeps & pop animations)</span>
              <input type="checkbox" checked={reducedMotion} onChange={(e) => setReducedMotion(e.target.checked)} />
            </label>
            <label style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)' }}>
              <span>Haptic Feedback on Rewards & Navigation (where supported)</span>
              <input type="checkbox" checked={hapticsEnabled} onChange={(e) => setHapticsEnabled(e.target.checked)} />
            </label>
            <label style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)' }}>
              <span>Compact Icon-Only Desktop Sidebar</span>
              <input type="checkbox" checked={sidebarCollapsed} onChange={(e) => setSidebarCollapsed(e.target.checked)} />
            </label>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)', flexWrap: 'wrap' }}>
              <span>3D Character Rendering Quality</span>
              <select
                className="input"
                style={{ width: 'auto', minWidth: 180 }}
                value={performanceMode}
                onChange={(e) => setPerformanceMode(e.target.value)}
              >
                <option value="balanced">Balanced (Recommended)</option>
                <option value="high">High (Extra Particles)</option>
                <option value="static">Static 2D Crest (Battery Saver)</option>
              </select>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)', flexWrap: 'wrap' }}>
              <span>3D Character Model (Persisted in Profile)</span>
              <div className="mmorpg-char-switch">
                <button type="button" className={characterGender === 'male' ? 'active' : ''} onClick={() => setCharacterGender('male', true)}>Male</button>
                <button type="button" className={characterGender === 'female' ? 'active' : ''} onClick={() => setCharacterGender('female', true)}>Female</button>
              </div>
            </div>
          </div>
        </div>

        <div className="rpg-card blue-frame">
          <h3 style={{ fontSize: 16, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Smartphone size={18} color="var(--blue)" /> Quick Navigation Links
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Link to="/ai/modes" className="btn btn-sm">AI Learning Modes (6)</Link>
            <Link to="/career" className="btn btn-sm">Career Forge</Link>
            <Link to="/notifications" className="btn btn-sm">Notification Centre</Link>
            <Link to="/privacy" className="btn btn-sm">Privacy & Data Export</Link>
          </div>
        </div>
        <div style={{ gridColumn: '1 / -1' }}>
          <NotificationCenterWidget />
        </div>
      </div>
    </AppShell>
  );
}
