import React, { useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { requestNotificationPermission, scheduleDailyReminder } from '../services/notifications';

export default function NotificationsPage() {
  const { addToast } = useToast();
  const [items, setItems] = useState([]);
  const [prefs, setPrefs] = useState(null);

  const load = async () => {
    try {
      const res = await apiClient.get('/notifications');
      setItems(res.data.data.items || []);
      setPrefs(res.data.data.preferences || {});
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const enableOsPermission = async () => {
    const granted = await requestNotificationPermission();
    const updated = { ...(prefs || {}), permissionGranted: granted };
    await apiClient.put('/notifications/preferences', updated);
    if (granted) {
      await scheduleDailyReminder(8, 0);
      addToast('Notification permission granted.', 'success');
    } else {
      addToast('Notification permission denied or unavailable in this browser.', 'info');
    }
    load();
  };

  const togglePref = async (key) => {
    const updated = { ...prefs, [key]: !prefs[key] };
    setPrefs(updated);
    try {
      await apiClient.put('/notifications/preferences', updated);
      addToast('Reminder preference saved.', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="Notification Centre">
      <div className="grid-2">
        <div className="rpg-card">
          <div className="card-header">
            <h3 style={{ fontSize: 16 }}>Alerts & Events ({items.length})</h3>
            <button
              className="btn btn-sm"
              onClick={async () => {
                await apiClient.post('/notifications/read-all');
                load();
              }}
            >
              <CheckCheck size={14} /> Mark All Read
            </button>
          </div>
          {items.length === 0 ? (
            <div style={{ color: 'var(--text-muted)', fontSize: 13 }}>No notifications recorded yet.</div>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              {items.map((n) => (
                <div
                  key={n.id}
                  style={{
                    padding: 12,
                    borderRadius: 10,
                    background: n.read ? '#0c111b' : 'rgba(229,184,75,0.09)',
                    border: `1px solid ${n.read ? 'var(--border-subtle)' : 'var(--border-strong)'}`,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                    <strong style={{ fontSize: 14 }}>{n.title}</strong>
                    <span className="badge">{n.type}</span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>{n.message}</div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 6, fontSize: 11.5, color: 'var(--text-muted)' }}>
                    <span>{new Date(n.createdAt).toLocaleString()}</span>
                    {!n.read && (
                      <button
                        className="btn btn-sm"
                        onClick={async () => {
                          await apiClient.post(`/notifications/${n.id}/read`);
                          load();
                        }}
                      >
                        Mark Read
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rpg-card gold-frame">
          <div className="card-header">
            <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
              <Bell size={18} color="var(--gold-400)" /> Reminder Controls
            </h3>
            <button className="btn btn-sm btn-primary" onClick={enableOsPermission}>
              Request Permission
            </button>
          </div>
          {prefs && (
            <div style={{ display: 'grid', gap: 10, fontSize: 13.5 }}>
              {[
                ['dailyReminders', 'Daily Mission Reminders'],
                ['missionDeadlines', 'Upcoming Mission Deadlines'],
                ['streakAlerts', 'Streak Protection Reminders'],
                ['weeklyReports', 'Weekly Report Availability'],
                ['levelUpEvents', 'Level-Up Events'],
                ['achievementUnlocks', 'Achievement Unlocks'],
                ['workoutReminders', 'Workout Reminders'],
              ].map(([key, label]) => (
                <label key={key} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '8px 10px', borderRadius: 8, background: '#0c111b' }}>
                  <span>{label}</span>
                  <input type="checkbox" checked={Boolean(prefs[key])} onChange={() => togglePref(key)} />
                </label>
              ))}
            </div>
          )}
        </div>
      </div>
    </AppShell>
  );
}
