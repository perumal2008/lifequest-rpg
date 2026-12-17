import { Capacitor } from '@capacitor/core';
import { Preferences } from '@capacitor/preferences';

const PREFIX = 'lifequest_';

export const storage = {
  async setJson(key, value) {
    const serialized = JSON.stringify(value);
    localStorage.setItem(PREFIX + key, serialized);
    if (Capacitor.isNativePlatform()) {
      await Preferences.set({ key: PREFIX + key, value: serialized });
    }
  },

  async getJson(key, fallback = null) {
    try {
      let raw = localStorage.getItem(PREFIX + key);
      if (!raw && Capacitor.isNativePlatform()) {
        const res = await Preferences.get({ key: PREFIX + key });
        raw = res.value;
      }
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  },

  async remove(key) {
    localStorage.removeItem(PREFIX + key);
    if (Capacitor.isNativePlatform()) {
      await Preferences.remove({ key: PREFIX + key });
    }
  },
};
