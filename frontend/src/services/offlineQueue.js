import { apiClient } from './apiClient';
import { storage } from './storage';

const QUEUE_KEY = 'offline_sync_queue';

export function generateSyncId() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  return `sync-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export async function getOfflineQueue() {
  return (await storage.getJson(QUEUE_KEY, [])) || [];
}

export async function enqueueOfflineAction(action) {
  const queue = await getOfflineQueue();
  const item = {
    id: generateSyncId(),
    queuedAt: new Date().toISOString(),
    ...action,
  };
  queue.push(item);
  await storage.setJson(QUEUE_KEY, queue);
  return item;
}

export async function flushOfflineQueue() {
  const queue = await getOfflineQueue();
  if (!queue.length) return { synced: 0, failed: 0, remaining: [] };

  const remaining = [];
  let synced = 0;
  let failed = 0;

  for (const item of queue) {
    try {
      if (item.type === 'COMPLETE_MISSION') {
        await apiClient.post(`/missions/${item.missionId}/complete`, {
          evidence: item.evidence,
          learningOutcome: item.learningOutcome,
          durationMinutesSpent: item.durationMinutesSpent || 30,
          clientSyncId: item.id,
        });
        synced++;
      } else if (item.type === 'COMPLETE_WORKOUT') {
        await apiClient.post(`/workouts/${item.workoutId}/complete`, {
          completionEvidence: item.completionEvidence,
          clientSyncId: item.id,
        });
        synced++;
      }
    } catch (err) {
      const status = err?.response?.status;
      // Permanent validation/conflict errors (400/404/409) should not retry infinitely
      if (status && status >= 400 && status < 500) {
        failed++;
      } else {
        remaining.push(item);
      }
    }
  }

  await storage.setJson(QUEUE_KEY, remaining);
  return { synced, failed, remaining };
}
