import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { Capacitor } from '@capacitor/core';
import { Network } from '@capacitor/network';
import { flushOfflineQueue, getOfflineQueue } from '../services/offlineQueue';

const OfflineContext = createContext(null);

export function OfflineProvider({ children }) {
  const [isOnline, setIsOnline] = useState(() => (typeof navigator !== 'undefined' ? navigator.onLine : true));
  const [pendingCount, setPendingCount] = useState(0);
  const [syncMessage, setSyncMessage] = useState('');

  const refreshQueueCount = useCallback(async () => {
    const q = await getOfflineQueue();
    setPendingCount(q.length);
  }, []);

  const syncNow = useCallback(async () => {
    if (!isOnline) return;
    const result = await flushOfflineQueue();
    await refreshQueueCount();
    if (result.synced > 0) {
      setSyncMessage(`Synced ${result.synced} queued action(s) with server validation.`);
      setTimeout(() => setSyncMessage(''), 4500);
    }
  }, [isOnline, refreshQueueCount]);

  useEffect(() => {
    refreshQueueCount();
    const goOnline = () => setIsOnline(true);
    const goOffline = () => setIsOnline(false);
    window.addEventListener('online', goOnline);
    window.addEventListener('offline', goOffline);

    let netListener = null;
    if (Capacitor.isNativePlatform()) {
      Network.getStatus().then((s) => setIsOnline(s.connected)).catch(() => {});
      Network.addListener('networkStatusChange', (s) => setIsOnline(s.connected)).then((l) => {
        netListener = l;
      });
    }

    return () => {
      window.removeEventListener('online', goOnline);
      window.removeEventListener('offline', goOffline);
      netListener?.remove?.();
    };
  }, [refreshQueueCount]);

  useEffect(() => {
    if (isOnline) {
      syncNow();
    }
  }, [isOnline, syncNow]);

  return (
    <OfflineContext.Provider value={{ isOnline, pendingCount, syncMessage, refreshQueueCount, syncNow }}>
      {children}
    </OfflineContext.Provider>
  );
}

export function useOffline() {
  return useContext(OfflineContext);
}
