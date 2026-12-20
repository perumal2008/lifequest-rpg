import React, { useEffect, useState } from 'react';
import { Bell } from 'lucide-react';
import AppShell from '../components/AppShell';
import NotificationPanel from '../components/NotificationPanel';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { requestNotificationPermission, scheduleDailyReminder } from '../services/notifications';

export default function NotificationsPage() {
  const { addToast } = useToast();
  const { refreshGameHud } = useGameUi();
  const [items, setItems] = useState([]);
  const [prefs, setPrefs] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await apiClient.get('/notifications');
      setItems(res.data.data.items || []);
      setPrefs(res.data.data.preferences || {});
      refreshGameHud();
    } catch (err) {
      const msg = extractErrorMessage(err);
      setError(msg);
      addToast(msg, 'error');
    } finally {
      setLoading(false);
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
      addToast('Notification permission denied or unsupported in current browser.', 'info');
    }
    load();
  };

  const togglePref = async (key) => {
    const updated = { ...prefs, [key]: !prefs[key] };
    setPrefs(updated);
    try {
      await apiClient.put('/notifications/preferences', updated);
      addToast('Reminder preference updated.', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="Notification Centre">
      {error && (
        <div className="alert alert-danger" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <span>{error}</span>
          <button type="button" className="btn btn-sm" onClick={load}>Retry</button>
        </div>
      )}
      {loading && items.length === 0 && !prefs ? (
        <div className="rpg-card" style={{ height: 140, marginBottom: 14, opacity: 0.6 }} />
      ) : null}
      <div className="grid-2">
        <NotificationPanel
          items={items}
          onMarkRead={async (id) => {
            await apiClient.post(`/notifications/${id}/read`);
            load();
          }}
          onMarkAllRead={async () => {
            await apiClient.post('/notifications/read-all');
            load();
          }}
        />

        <div className="rpg-card gold-frame">
          <div className="card-header">
            <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
              <Bell size={18} color="var(--gold)" /> Reminder Controls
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
                <label key={key} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '8px 10px', borderRadius: 8, background: '#090B10' }}>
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
