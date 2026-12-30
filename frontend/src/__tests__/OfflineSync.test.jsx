import React from 'react';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import PlayerHUD from '../components/PlayerHUD';
import { ConnectionProvider } from '../context/ConnectionContext';
import { OfflineProvider } from '../context/OfflineContext';
import { ThemeProvider } from '../context/ThemeContext';
import { apiClient, setStoredSession } from '../services/apiClient';
import {
  clearAllMemoryFallbackForTests,
  getSnapshot,
  saveSnapshot,
} from '../services/offlineDb';
import {
  enqueueOfflineAction,
  flushOfflineQueue,
  getOfflineQueue,
  getOfflineSyncMeta,
} from '../services/offlineQueue';

describe('Offline-First IndexedDB Storage & Auto Cloud Sync', () => {
  beforeEach(async () => {
    localStorage.clear();
    await clearAllMemoryFallbackForTests();
    vi.restoreAllMocks();
    Object.defineProperty(navigator, 'onLine', { configurable: true, value: true });
  });

  afterEach(() => {
    setStoredSession(null);
  });

  it('isolates cached snapshots and queued actions per authenticated user and strips secrets', async () => {
    await saveSnapshot(
      'dashboard',
      {
        stats: { level: 5, totalXp: 420 },
        password: 'should-not-be-stored',
        accessToken: 'secret-jwt',
      },
      'user-alpha'
    );

    const alphaSnap = await getSnapshot('dashboard', 'user-alpha');
    const betaSnap = await getSnapshot('dashboard', 'user-beta');

    expect(alphaSnap).not.toBeNull();
    expect(alphaSnap.data.stats.level).toBe(5);
    expect(alphaSnap.data.password).toBeUndefined();
    expect(alphaSnap.data.accessToken).toBeUndefined();
    expect(betaSnap).toBeNull();

    await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId: 'm-1', evidence: 'Completed unit test' }, 'user-alpha');
    const alphaQueue = await getOfflineQueue('user-alpha');
    const betaQueue = await getOfflineQueue('user-beta');

    expect(alphaQueue).toHaveLength(1);
    expect(betaQueue).toHaveLength(0);
  });

  it('deduplicates identical offline completions and persists queue cleanly', async () => {
    setStoredSession({ userId: 'user-alpha', accessToken: 'tok-alpha' });

    const first = await enqueueOfflineAction({
      type: 'COMPLETE_MISSION',
      missionId: 'mission-42',
      evidence: 'Finished Polity notes',
    });
    const second = await enqueueOfflineAction({
      type: 'COMPLETE_MISSION',
      missionId: 'mission-42',
      evidence: 'Finished Polity notes again',
    });

    const queue = await getOfflineQueue();
    expect(queue).toHaveLength(1);
    expect(second.id).toBe(first.id);
  });

  it('keeps failed sync items for retry, removes succeeded/409 items, and updates sync metadata', async () => {
    setStoredSession({ userId: 'user-alpha', accessToken: 'tok-alpha' });

    const a1 = await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId: 'm-ok', evidence: 'Done 1' });
    const a2 = await enqueueOfflineAction({ type: 'SCHEDULE_COMPLETE', activityId: 'act-fail', payload: { date: '2026-12-30', notes: 'Completed block' } });
    const a3 = await enqueueOfflineAction({ type: 'SKILL_UNLOCK', skillCode: 'TNPSC_POLITY', payload: { completionEvidence: 'Done' } });

    const postSpy = vi.spyOn(apiClient, 'post').mockImplementation((url, body) => {
      if (url === '/missions/m-ok/complete') {
        expect(body.clientSyncId).toBe(a1.id);
        return Promise.resolve({ data: { data: { xpTransaction: { xpAmount: 25 } } } });
      }
      if (url === '/schedule/activities/act-fail/complete') {
        return Promise.reject({ response: { status: 503, data: { message: 'Temporary service unavailable' } } });
      }
      if (url === '/skills/TNPSC_POLITY/unlock') {
        return Promise.reject({ response: { status: 409, data: { message: 'Already unlocked' } } });
      }
      return Promise.reject(new Error(`Unexpected URL ${url}`));
    });

    const res1 = await flushOfflineQueue();
    expect(res1.synced).toBe(2); // m-ok + 409 idempotent TNPSC_POLITY
    expect(res1.failed).toBe(1);
    expect(res1.remaining).toHaveLength(1);
    expect(res1.remaining[0].id).toBe(a2.id);
    expect(res1.remaining[0].status).toBe('failed');
    expect(res1.remaining[0].retryCount).toBe(1);

    const meta = await getOfflineSyncMeta('user-alpha');
    expect(meta.lastSyncStatus).toBe('SYNC_FAILED');
    expect(meta.lastSyncedAt).toBeTruthy();

    // Now simulate server recovery and retry
    postSpy.mockResolvedValueOnce({ data: { data: { xpAwarded: 15 } } });
    const res2 = await flushOfflineQueue();
    expect(res2.synced).toBe(1);
    expect(res2.failed).toBe(0);
    expect(res2.remaining).toHaveLength(0);

    const meta2 = await getOfflineSyncMeta('user-alpha');
    expect(meta2.lastSyncStatus).toBe('SYNC_COMPLETE');
  });

  it('auto-syncs queued actions on reconnection and renders Offline / Synced states in PlayerHUD', async () => {
    setStoredSession({ userId: 'user-alpha', accessToken: 'tok-alpha' });
    Object.defineProperty(navigator, 'onLine', { configurable: true, value: false });
    await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId: 'm-reconnect', evidence: 'Offline work' });

    const postSpy = vi.spyOn(apiClient, 'post').mockResolvedValue({ data: { data: {} } });

    render(
      <MemoryRouter>
        <ThemeProvider>
          <ConnectionProvider>
            <OfflineProvider>
              <PlayerHUD stats={{ playerName: 'Hunter', currentStreak: 3 }} />
            </OfflineProvider>
          </ConnectionProvider>
        </ThemeProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText(/Offline \(1\)/i)).toBeInTheDocument();

    await act(async () => {
      Object.defineProperty(navigator, 'onLine', { configurable: true, value: true });
      fireEvent(window, new Event('online'));
    });

    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith(
        '/missions/m-reconnect/complete',
        expect.objectContaining({ evidence: 'Offline work', clientSyncId: expect.any(String) }),
        expect.any(Object)
      );
    });

    expect(await screen.findByText(/Synced/i)).toBeInTheDocument();
  });
});
