import { apiClient } from './apiClient';
import {
  deleteQueueItem,
  getQueueForUser,
  getSyncMeta,
  putQueueItem,
  resolveCurrentUserId,
  saveSyncMeta,
} from './offlineDb';

export function generateSyncId() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  return `sync-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export async function getOfflineQueue(explicitUserId) {
  return getQueueForUser(explicitUserId);
}

export async function getOfflineSyncMeta(explicitUserId) {
  return getSyncMeta(explicitUserId);
}

function resolveActionRequest(item) {
  if (item.endpoint) {
    return {
      method: (item.method || 'post').toLowerCase(),
      endpoint: item.endpoint,
      payload: { ...(item.payload || {}), clientSyncId: item.id },
    };
  }
  if (item.type === 'COMPLETE_MISSION') {
    return {
      method: 'post',
      endpoint: `/missions/${item.missionId}/complete`,
      payload: {
        evidence: item.evidence,
        learningOutcome: item.learningOutcome,
        durationMinutesSpent: item.durationMinutesSpent || 30,
        clientSyncId: item.id,
      },
    };
  }
  if (item.type === 'COMPLETE_WORKOUT') {
    return {
      method: 'post',
      endpoint: `/workouts/${item.workoutId}/complete`,
      payload: {
        completionEvidence: item.completionEvidence,
        clientSyncId: item.id,
      },
    };
  }
  if (item.type === 'SCHEDULE_COMPLETE') {
    return {
      method: 'post',
      endpoint: `/schedule/activities/${item.activityId}/complete`,
      payload: { ...(item.payload || {}), clientSyncId: item.id },
    };
  }
  if (item.type === 'SCHEDULE_SKIP') {
    return {
      method: 'post',
      endpoint: `/schedule/activities/${item.activityId}/skip`,
      payload: { ...(item.payload || {}), clientSyncId: item.id },
    };
  }
  if (item.type === 'SCHEDULE_START') {
    return {
      method: 'post',
      endpoint: `/schedule/activities/${item.activityId}/start`,
      payload: { ...(item.payload || {}), clientSyncId: item.id },
    };
  }
  if (item.type === 'SKILL_UNLOCK') {
    return {
      method: 'post',
      endpoint: `/skills/${item.skillCode}/unlock`,
      payload: { ...(item.payload || {}), clientSyncId: item.id },
    };
  }
  if (item.type === 'PROFILE_PREFERENCES') {
    return {
      method: 'put',
      endpoint: '/player/profile',
      payload: { ...(item.payload || {}), clientSyncId: item.id },
    };
  }
  return null;
}

export async function enqueueOfflineAction(action, explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!userId) return null;

  const existingQueue = await getQueueForUser(userId);
  const dedupeKey =
    action.dedupeKey ||
    (action.type === 'COMPLETE_MISSION' && action.missionId ? `COMPLETE_MISSION:${action.missionId}` : null) ||
    (action.type === 'COMPLETE_WORKOUT' && action.workoutId ? `COMPLETE_WORKOUT:${action.workoutId}` : null) ||
    (action.type === 'SCHEDULE_COMPLETE' && action.activityId
      ? `SCHEDULE_COMPLETE:${action.activityId}:${action.payload?.date || ''}`
      : null) ||
    (action.type === 'SCHEDULE_SKIP' && action.activityId
      ? `SCHEDULE_SKIP:${action.activityId}:${action.payload?.date || ''}`
      : null) ||
    (action.type === 'SKILL_UNLOCK' && action.skillCode ? `SKILL_UNLOCK:${action.skillCode}` : null);

  if (dedupeKey) {
    const duplicate = existingQueue.find((q) => q.dedupeKey === dedupeKey);
    if (duplicate) {
      return duplicate;
    }
  }

  const now = new Date().toISOString();
  const item = {
    id: action.id || generateSyncId(),
    userId,
    dedupeKey: dedupeKey || null,
    createdAt: now,
    queuedAt: now,
    status: 'pending',
    retryCount: 0,
    lastError: null,
    ...action,
  };

  await putQueueItem(item);
  return item;
}

export async function removeOfflineAction(id, explicitUserId) {
  return deleteQueueItem(id, explicitUserId);
}

let activeFlushPromise = null;

export async function flushOfflineQueue(explicitUserId) {
  if (activeFlushPromise) return activeFlushPromise;

  activeFlushPromise = (async () => {
    const userId = resolveCurrentUserId(explicitUserId);
    if (!userId) {
      return { synced: 0, failed: 0, remaining: [], lastError: null };
    }

    const queue = await getQueueForUser(userId);
    if (!queue.length) {
      return { synced: 0, failed: 0, remaining: [], lastError: null };
    }

    const remaining = [];
    let synced = 0;
    let failed = 0;
    let lastError = null;

    for (const item of queue) {
      const reqSpec = resolveActionRequest(item);
      if (!reqSpec) {
        await deleteQueueItem(item.id, userId);
        continue;
      }

      try {
        const config = { allowConcurrent: true };
        if (reqSpec.method === 'put') {
          await apiClient.put(reqSpec.endpoint, reqSpec.payload, config);
        } else if (reqSpec.method === 'patch') {
          await apiClient.patch(reqSpec.endpoint, reqSpec.payload, config);
        } else {
          await apiClient.post(reqSpec.endpoint, reqSpec.payload, config);
        }
        await deleteQueueItem(item.id, userId);
        synced++;
      } catch (err) {
        const status = err?.response?.status;
        const msg = err?.response?.data?.message || err?.message || 'Sync request failed';

        // 409 Conflict indicates already completed / idempotent replay — remove cleanly
        if (status === 409) {
          await deleteQueueItem(item.id, userId);
          synced++;
          continue;
        }

        const updatedItem = {
          ...item,
          status: 'failed',
          retryCount: (item.retryCount || 0) + 1,
          lastError: msg,
        };
        await putQueueItem(updatedItem);
        remaining.push(updatedItem);
        failed++;
        lastError = msg;
      }
    }

    const now = new Date().toISOString();
    await saveSyncMeta(
      {
        lastSyncedAt: synced > 0 ? now : (await getSyncMeta(userId))?.lastSyncedAt || null,
        lastSyncStatus: failed > 0 ? 'SYNC_FAILED' : synced > 0 ? 'SYNC_COMPLETE' : 'ONLINE',
        lastError: failed > 0 ? lastError : null,
      },
      userId
    );

    if (typeof window !== 'undefined' && (synced > 0 || failed > 0)) {
      window.dispatchEvent(
        new CustomEvent('lifequest:sync-complete', {
          detail: { synced, failed, remainingCount: remaining.length, lastSyncedAt: now, lastError },
        })
      );
    }

    return { synced, failed, remaining, lastError };
  })().finally(() => {
    activeFlushPromise = null;
  });

  return activeFlushPromise;
}
