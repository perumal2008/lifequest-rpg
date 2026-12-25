import React, { useEffect, useState } from 'react';
import { Bell, Moon } from 'lucide-react';
import AppShell from '../components/AppShell';
import NotificationCenterWidget from '../components/NotificationCenterWidget';
import NotificationPanel from '../components/NotificationPanel';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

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

  useEffect(() => {
    load();
    const onPush = () => load();
    window.addEventListener('lifequest:push-received', onPush);
    return () => window.removeEventListener('lifequest:push-received', onPush);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const patchPref = async (patch) => {
    const updated = { ...(prefs || {}), ...patch };
    setPrefs(updated);
    try {
      await apiClient.patch('/notifications/preferences', patch);
      addToast('Notification preferences updated.', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="Notification Centre">
      <div style={{ display: 'grid', gap: 16 }}>
        <NotificationCenterWidget />

        {error && (
          <ConnectionError message={error} onRetry={load} retrying={loading} />
        )}

        {loading && items.length === 0 && !prefs ? (
          <PageLoading compact cards={2} />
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
                <Bell size={18} color="var(--gold)" /> Notification Categories & Quiet Hours
              </h3>
            </div>
            {prefs && (
              <div style={{ display: 'grid', gap: 9, fontSize: 13.5 }}>
                {[
                  ['scheduleRemindersEnabled', 'Schedule & Timetable Reminders'],
                  ['examPrepRemindersEnabled', 'Government Exam Prep Reminders'],
                  ['workoutReminders', 'Physical Training Reminders'],
                  ['missionDeadlines', 'Quest Deadlines & Availability'],
                  ['levelUpEvents', 'RPG Level-Up Events'],
                  ['achievementUnlocks', 'Achievement & Milestone Unlocks'],
                  ['aiMentorRemindersEnabled', 'AI Life Mentor Daily & Weekly Summaries'],
                  ['streakAlerts', 'Streak Protection Alerts'],
                ].map(([key, label]) => (
                  <label
                    key={key}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      padding: '9px 12px',
                      borderRadius: 10,
                      background: 'var(--glass-secondary)',
                      border: '1px solid var(--glass-border)',
                    }}
                  >
                    <span>{label}</span>
                    <input
                      type="checkbox"
                      checked={Boolean(prefs[key])}
                      onChange={() => patchPref({ [key]: !prefs[key] })}
                    />
                  </label>
                ))}

                <div
                  style={{
                    marginTop: 4,
                    padding: '10px 12px',
                    borderRadius: 10,
                    background: 'var(--glass-secondary)',
                    border: '1px solid var(--glass-border)',
                    display: 'grid',
                    gap: 8,
                  }}
                >
                  <label style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600 }}>
                      <Moon size={14} color="var(--primary-purple)" /> Quiet Hours
                    </span>
                    <input
                      type="checkbox"
                      checked={Boolean(prefs.quietHoursEnabled)}
                      onChange={() => patchPref({ quietHoursEnabled: !prefs.quietHoursEnabled })}
                    />
                  </label>
                  {prefs.quietHoursEnabled && (
                    <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap', fontSize: 12.5 }}>
                      <label>
                        Start:{' '}
                        <input
                          type="time"
                          className="input"
                          style={{ width: 'auto', padding: '4px 8px' }}
                          value={prefs.quietHoursStart || '22:00'}
                          onChange={(e) => patchPref({ quietHoursStart: e.target.value })}
                        />
                      </label>
                      <label>
                        End:{' '}
                        <input
                          type="time"
                          className="input"
                          style={{ width: 'auto', padding: '4px 8px' }}
                          value={prefs.quietHoursEnd || '04:00'}
                          onChange={(e) => patchPref({ quietHoursEnd: e.target.value })}
                        />
                      </label>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </AppShell>
  );
}
