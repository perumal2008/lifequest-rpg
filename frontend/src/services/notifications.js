import { Capacitor } from '@capacitor/core';
import { LocalNotifications } from '@capacitor/local-notifications';

export function getNotificationPermissionStatus() {
  if (Capacitor.isNativePlatform()) {
    return 'native';
  }
  if (typeof Notification === 'undefined') {
    return 'unsupported';
  }
  return Notification.permission; // 'granted' | 'denied' | 'default'
}

export async function requestNotificationPermission() {
  try {
    if (Capacitor.isNativePlatform()) {
      const perm = await LocalNotifications.requestPermissions();
      return perm.display === 'granted';
    }
    if (typeof Notification !== 'undefined') {
      const res = await Notification.requestPermission();
      return res === 'granted';
    }
  } catch {
    return false;
  }
  return false;
}

export async function scheduleDailyReminder(hour = 8, minute = 0) {
  if (!Capacitor.isNativePlatform()) return false;
  try {
    const perm = await LocalNotifications.checkPermissions();
    if (perm.display !== 'granted') return false;
    await LocalNotifications.cancel({ notifications: [{ id: 1001 }] });
    await LocalNotifications.schedule({
      notifications: [
        {
          id: 1001,
          title: 'LIFEQUEST RPG — START DAY',
          body: 'Calibrate today’s missions and log real verified progress.',
          schedule: { on: { hour, minute }, repeats: true },
        },
      ],
    });
    return true;
  } catch {
    return false;
  }
}

export async function scheduleActivityNotifications(activities = [], dayGroup = 'WEEKDAY', prefs = null) {
  if (prefs && prefs.scheduleRemindersEnabled === false) {
    if (Capacitor.isNativePlatform()) {
      try {
        const pending = await LocalNotifications.getPending();
        const mine = (pending.notifications || []).filter((n) => n.id >= 2000 && n.id < 3000);
        if (mine.length) await LocalNotifications.cancel({ notifications: mine.map((n) => ({ id: n.id })) });
      } catch {
        // ignore
      }
    }
    return { mode: 'disabled', scheduledCount: 0, note: 'Schedule reminders are paused.' };
  }

  if (!Capacitor.isNativePlatform()) {
    const perm = getNotificationPermissionStatus();
    return {
      mode: perm === 'granted' ? 'browser-foreground' : perm,
      scheduledCount: activities.filter((a) => a.enabled && a.notificationEnabled).length,
      note: perm === 'granted'
        ? 'Browser alerts fire while this tab is open. OS background alarms require Android app or service push.'
        : perm === 'denied'
          ? 'Browser notifications are blocked. In-app reminders remain active.'
          : 'Enable notification permission for browser start alerts.',
    };
  }

  try {
    const perm = await LocalNotifications.checkPermissions();
    if (perm.display !== 'granted') {
      return { mode: 'denied', scheduledCount: 0, note: 'Android notification permission not granted. In-app reminders remain active.' };
    }

    const pending = await LocalNotifications.getPending();
    const prefix = dayGroup === 'SATURDAY' ? 2600 : dayGroup === 'SUNDAY' ? 2700 : 2100;
    const toCancel = (pending.notifications || []).filter((n) => n.id >= prefix && n.id < prefix + 100);
    if (toCancel.length) {
      await LocalNotifications.cancel({ notifications: toCancel.map((n) => ({ id: n.id })) });
    }

    const weekdays = dayGroup === 'SATURDAY' ? [7] : dayGroup === 'SUNDAY' ? [1] : [2, 3, 4, 5, 6];
    const items = [];
    let idx = 0;

    activities
      .filter((a) => a.enabled && a.notificationEnabled && a.startTime)
      .forEach((a) => {
        const [hRaw, mRaw] = a.startTime.split(':').map(Number);
        const offset = Number(a.reminderOffsetMinutes || 0);
        const totalMin = ((hRaw * 60 + mRaw + offset) % 1440 + 1440) % 1440;
        const hour = Math.floor(totalMin / 60);
        const minute = totalMin % 60;
        weekdays.forEach((weekday) => {
          if (idx < 95) {
            items.push({
              id: prefix + idx,
              title: a.notificationTitle || a.title,
              body: a.notificationMessage || `${a.title} has started.`,
              schedule: { on: { weekday, hour, minute }, repeats: true },
            });
            idx += 1;
          }
        });
      });

    if (items.length > 0) {
      await LocalNotifications.schedule({ notifications: items });
    }
    return {
      mode: 'capacitor-native',
      scheduledCount: items.length,
      note: `Scheduled ${items.length} repeating Android local notifications (${dayGroup}).`,
    };
  } catch {
    return { mode: 'error', scheduledCount: 0, note: 'Could not schedule native notifications on this device.' };
  }
}

export async function triggerInstantDeviceNotification(title, body) {
  try {
    if (Capacitor.isNativePlatform()) {
      const perm = await LocalNotifications.checkPermissions();
      if (perm.display === 'granted') {
        await LocalNotifications.schedule({
          notifications: [{ id: Math.floor(Math.random() * 100000) + 5000, title, body }],
        });
      }
      return;
    }
    if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
      new Notification(title, { body });
    }
  } catch {
    // ignore gracefully if blocked by OS/browser policy
  }
}
