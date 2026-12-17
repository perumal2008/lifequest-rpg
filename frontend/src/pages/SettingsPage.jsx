import React from 'react';
import { Capacitor } from '@capacitor/core';
import { Link } from 'react-router-dom';
import { RefreshCw, Settings, Smartphone } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useAuth } from '../context/AuthContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';

export default function SettingsPage() {
  const { session } = useAuth();
  const { isOnline, pendingCount, syncNow } = useOffline();
  const { addToast } = useToast();

  const apiBase = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

  return (
    <AppShell title="Settings">
      <div className="grid-2">
        <div className="rpg-card">
          <h3 style={{ fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Settings size={18} color="var(--gold-400)" /> Account & Platform Sync
          </h3>
          <div style={{ fontSize: 13.5, display: 'grid', gap: 8 }}>
            <div><strong>Signed In As:</strong> {session?.playerName} ({session?.email})</div>
            <div><strong>Client Runtime:</strong> <span className="badge badge-cyan">{Capacitor.isNativePlatform() ? 'Android Capacitor APK' : 'Web Browser'}</span></div>
            <div><strong>Shared Backend Endpoint:</strong> <code className="mono">{apiBase}</code></div>
            <div><strong>Connectivity:</strong> {isOnline ? 'Online' : 'Offline Snapshot Mode'}</div>
            <div><strong>Pending Offline Sync Queue:</strong> {pendingCount} item(s)</div>
          </div>
          <div style={{ display: 'flex', gap: 10, marginTop: 14, flexWrap: 'wrap' }}>
            <button className="btn btn-cyan btn-sm" onClick={syncNow}>
              <RefreshCw size={14} /> Force Sync Queue
            </button>
            <button className="btn btn-sm" onClick={() => addToast('RESET VIEW executed cleanly — database records preserved.', 'info')}>
              RESET VIEW (UI Only)
            </button>
          </div>
        </div>

        <div className="rpg-card arcane-frame">
          <h3 style={{ fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Smartphone size={18} color="var(--cyan-400)" /> RPG Engine Rules
          </h3>
          <ul style={{ margin: 0, paddingLeft: 18, fontSize: 13.5, color: 'var(--text-secondary)', display: 'grid', gap: 6 }}>
            <li>500 XP required per level (server-calculated).</li>
            <li>Passive tutorial watching or planning earns 0 XP.</li>
            <li>Attributes remain <code>UNKNOWN</code> until assessed with evidence.</li>
            <li>Skills unlock only through prerequisites + practical challenge verification.</li>
            <li>Configure reminders anytime in <Link to="/notifications">Notification Centre</Link>.</li>
          </ul>
        </div>
      </div>
    </AppShell>
  );
}
