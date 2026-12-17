import { Capacitor } from '@capacitor/core';
import { App as CapApp } from '@capacitor/app';
import { SplashScreen } from '@capacitor/splash-screen';
import { StatusBar, Style } from '@capacitor/status-bar';

export async function initCapacitorShell(navigate) {
  if (!Capacitor.isNativePlatform()) return () => {};

  try {
    await StatusBar.setStyle({ style: Style.Dark });
    await StatusBar.setBackgroundColor({ color: '#0b0e14' });
  } catch {
    // ignored on unsupported devices
  }

  try {
    await SplashScreen.hide();
  } catch {
    // ignored
  }

  const listener = await CapApp.addListener('backButton', ({ canGoBack }) => {
    if (canGoBack) {
      window.history.back();
    } else if (navigate) {
      navigate('/dashboard');
    }
  });

  return () => {
    listener?.remove?.();
  };
}
