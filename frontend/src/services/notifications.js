import { Capacitor } from '@capacitor/core';
import { LocalNotifications } from '@capacitor/local-notifications';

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

export async function triggerInstantDeviceNotification(title, body) {
  try {
    if (Capacitor.isNativePlatform()) {
      const perm = await LocalNotifications.checkPermissions();
      if (perm.display === 'granted') {
        await LocalNotifications.schedule({
          notifications: [{ id: Math.floor(Math.random() * 100000), title, body }],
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
