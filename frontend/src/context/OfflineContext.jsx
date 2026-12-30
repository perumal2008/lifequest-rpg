import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { Capacitor } from '@capacitor/core';
import { Network } from '@capacitor/network';
import {
  flushOfflineQueue,
  getOfflineQueue,
  getOfflineSyncMeta,
} from '../services/offlineQueue';
import { getStoredSession } from '../services/apiClient';

const OfflineContext = createContext({
  isOnline: true,
  pendingCount: 0,
  syncState: 'ONLINE',
  syncMessage: '',
  lastSyncedAt: null,
  lastError: null,
  refreshQueueCount: async () => {},
  syncNow: async () => ({ synced: 0, failed: 0, remaining: [] }),
});

export function OfflineProvider({ children }) {
  const [isOnline, setIsOnline] = useState(() => (typeof navigator !== 'undefined' ? navigator.onLine : true));
  const [pendingCount, setPendingCount] = useState(0);
  const [syncState, setSyncState] = useState(() =>
    typeof navigator !== 'undefined' && navigator.onLine === false ? 'OFFLINE' : 'ONLINE'
  );
  const [syncMessage, setSyncMessage] = useState('');
  const [lastSyncedAt, setLastSyncedAt] = useState(null);
  const [lastError, setLastError] = useState(null);

  const refreshQueueCount = useCallback(async () => {
    const q = await getOfflineQueue();
    setPendingCount(q.length);
    const meta = await getOfflineSyncMeta();
    if (meta?.lastSyncedAt) setLastSyncedAt(meta.lastSyncedAt);
    if (meta?.lastError) setLastError(meta.lastError);
    return q.length;
  }, []);

  const syncNow = useCallback(async () => {
    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      setSyncState('OFFLINE');
      return { synced: 0, failed: 0, remaining: [] };
    }
    const session = getStoredSession();
    if (!session?.accessToken) {
      await refreshQueueCount();
      return { synced: 0, failed: 0, remaining: [] };
    }

    const q = await getOfflineQueue();
    if (!q.length) {
      setPendingCount(0);
      setSyncState('ONLINE');
      return { synced: 0, failed: 0, remaining: [] };
    }

    setSyncState('SYNCING');
    setSyncMessage(`Syncing ${q.length} queued change${q.length > 1 ? 's' : ''}...`);
    const result = await flushOfflineQueue();
    setPendingCount(result.remaining.length);

    if (result.failed > 0) {
      setSyncState('SYNC_FAILED');
      setLastError(result.lastError || 'Some actions could not be synced.');
      setSyncMessage(`${result.failed} item${result.failed > 1 ? 's' : ''} failed to sync. Retry available.`);
    } else if (result.synced > 0) {
      const now = new Date().toISOString();
      setLastSyncedAt(now);
      setLastError(null);
      setSyncState('SYNC_COMPLETE');
      setSyncMessage(`Synced ${result.synced} offline action${result.synced > 1 ? 's' : ''}.`);
      setTimeout(() => {
        setSyncState((curr) => (curr === 'SYNC_COMPLETE' ? 'ONLINE' : curr));
        setSyncMessage('');
      }, 4500);
    } else {
      setSyncState('ONLINE');
      setSyncMessage('');
    }
    return result;
  }, [refreshQueueCount]);

  useEffect(() => {
    refreshQueueCount();

    const onOnline = () => {
      setIsOnline(true);
      setSyncState('ONLINE');
      syncNow();
    };
    const onOffline = () => {
      setIsOnline(false);
      setSyncState('OFFLINE');
    };

    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);

    let networkListener = null;
    if (Capacitor.isNativePlatform()) {
      Network.getStatus()
        .then((status) => {
          setIsOnline(status.connected);
          if (!status.connected) setSyncState('OFFLINE');
        })
        .catch(() => {});
      networkListener = Network.addListener('networkStatusChange', (status) => {
        setIsOnline(status.connected);
        if (status.connected) {
          setSyncState('ONLINE');
          syncNow();
        } else {
          setSyncState('OFFLINE');
        }
      });
    }

    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
      if (networkListener && typeof networkListener.remove === 'function') {
        networkListener.remove();
      }
    };
  }, [refreshQueueCount, syncNow]);

  useEffect(() => {
    if (isOnline) {
      syncNow();
    } else {
      setSyncState('OFFLINE');
    }
  }, [isOnline, syncNow]);

  return (
    <OfflineContext.Provider
      value={{
        isOnline,
        pendingCount,
        syncState,
        syncMessage,
        lastSyncedAt,
        lastError,
        refreshQueueCount,
        syncNow,
      }}
    >
      {children}
    </OfflineContext.Provider>
  );
}

export function useOffline() {
  return useContext(OfflineContext);
}
