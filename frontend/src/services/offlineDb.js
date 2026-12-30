import { getStoredSession } from './apiClient';

const DB_NAME = 'lifequest_offline_db';
const DB_VERSION = 1;
const STORE_SNAPSHOTS = 'snapshots';
const STORE_QUEUE = 'actionQueue';
const STORE_SYNC_META = 'syncMeta';

// In-memory fallback for environments where indexedDB is unavailable (e.g. SSR or bare JSDOM)
const memoryStores = {
  [STORE_SNAPSHOTS]: new Map(),
  [STORE_QUEUE]: new Map(),
  [STORE_SYNC_META]: new Map(),
};

let dbPromise = null;

function hasIndexedDb() {
  return typeof indexedDB !== 'undefined' && indexedDB !== null;
}

export function resolveCurrentUserId(explicitUserId) {
  if (explicitUserId) return String(explicitUserId).trim();
  const session = getStoredSession();
  const uid = session?.userId || session?.email;
  return uid ? String(uid).trim().toLowerCase() : null;
}

function sanitizeSnapshotData(value) {
  if (value === null || value === undefined) return value;
  if (Array.isArray(value)) return value.map(sanitizeSnapshotData);
  if (typeof value === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(value)) {
      const lower = k.toLowerCase();
      if (
        lower === 'password' ||
        lower === 'passwordhash' ||
        lower === 'accesstoken' ||
        lower === 'refreshtoken' ||
        lower === 'token' ||
        lower === 'secret'
      ) {
        continue;
      }
      out[k] = sanitizeSnapshotData(v);
    }
    return out;
  }
  return value;
}

function openDb() {
  if (!hasIndexedDb()) return Promise.resolve(null);
  if (dbPromise) return dbPromise;
  dbPromise = new Promise((resolve) => {
    try {
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = (event) => {
        const db = event.target.result;
        if (!db.objectStoreNames.contains(STORE_SNAPSHOTS)) {
          const snapStore = db.createObjectStore(STORE_SNAPSHOTS, { keyPath: 'compositeKey' });
          snapStore.createIndex('userId', 'userId', { unique: false });
        }
        if (!db.objectStoreNames.contains(STORE_QUEUE)) {
          const queueStore = db.createObjectStore(STORE_QUEUE, { keyPath: 'id' });
          queueStore.createIndex('userId', 'userId', { unique: false });
        }
        if (!db.objectStoreNames.contains(STORE_SYNC_META)) {
          db.createObjectStore(STORE_SYNC_META, { keyPath: 'userId' });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => resolve(null);
    } catch {
      resolve(null);
    }
  });
  return dbPromise;
}

async function idbRun(storeName, mode, operation, fallbackFn) {
  const db = await openDb();
  if (!db) return fallbackFn();
  return new Promise((resolve, reject) => {
    try {
      const tx = db.transaction(storeName, mode);
      const store = tx.objectStore(storeName);
      const result = operation(store, tx);
      tx.oncomplete = () => {
        resolve(result && typeof result === 'object' && 'result' in result ? result.result : result);
      };
      tx.onerror = () => reject(tx.error || new Error('IndexedDB transaction failed'));
    } catch (err) {
      reject(err);
    }
  }).catch(() => fallbackFn());
}

export async function saveSnapshot(cacheKey, data, explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!userId || !cacheKey) return null;
  const record = {
    compositeKey: `${userId}:${cacheKey}`,
    userId,
    cacheKey,
    data: sanitizeSnapshotData(data),
    cachedAt: new Date().toISOString(),
  };
  await idbRun(
    STORE_SNAPSHOTS,
    'readwrite',
    (store) => store.put(record),
    () => {
      memoryStores[STORE_SNAPSHOTS].set(record.compositeKey, record);
      return record;
    }
  );
  return record;
}

export async function getSnapshot(cacheKey, explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!userId || !cacheKey) return null;
  const compositeKey = `${userId}:${cacheKey}`;
  const record = await idbRun(
    STORE_SNAPSHOTS,
    'readonly',
    (store) => store.get(compositeKey),
    () => memoryStores[STORE_SNAPSHOTS].get(compositeKey) || null
  );
  if (!record || record.userId !== userId) return null;
  return record;
}

export async function getQueueForUser(explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!userId) return [];
  const items = await idbRun(
    STORE_QUEUE,
    'readonly',
    (store) => store.index('userId').getAll(userId),
    () => Array.from(memoryStores[STORE_QUEUE].values()).filter((i) => i.userId === userId)
  );
  return (items || [])
    .filter((i) => i && i.userId === userId)
    .sort((a, b) => new Date(a.createdAt || a.queuedAt || 0) - new Date(b.createdAt || b.queuedAt || 0));
}

export async function putQueueItem(item) {
  if (!item?.id || !item?.userId) return null;
  const sanitized = sanitizeSnapshotData(item);
  await idbRun(
    STORE_QUEUE,
    'readwrite',
    (store) => store.put(sanitized),
    () => {
      memoryStores[STORE_QUEUE].set(sanitized.id, sanitized);
      return sanitized;
    }
  );
  return sanitized;
}

export async function deleteQueueItem(id, explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!id || !userId) return false;
  const existing = await idbRun(
    STORE_QUEUE,
    'readonly',
    (store) => store.get(id),
    () => memoryStores[STORE_QUEUE].get(id) || null
  );
  if (existing && existing.userId !== userId) return false;
  await idbRun(
    STORE_QUEUE,
    'readwrite',
    (store) => store.delete(id),
    () => {
      memoryStores[STORE_QUEUE].delete(id);
      return true;
    }
  );
  return true;
}

export async function getSyncMeta(explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!userId) return null;
  const meta = await idbRun(
    STORE_SYNC_META,
    'readonly',
    (store) => store.get(userId),
    () => memoryStores[STORE_SYNC_META].get(userId) || null
  );
  return meta && meta.userId === userId ? meta : null;
}

export async function saveSyncMeta(patch, explicitUserId) {
  const userId = resolveCurrentUserId(explicitUserId);
  if (!userId) return null;
  const prev = (await getSyncMeta(userId)) || { userId };
  const next = {
    ...prev,
    ...patch,
    userId,
    updatedAt: new Date().toISOString(),
  };
  await idbRun(
    STORE_SYNC_META,
    'readwrite',
    (store) => store.put(next),
    () => {
      memoryStores[STORE_SYNC_META].set(userId, next);
      return next;
    }
  );
  return next;
}

export function isOfflineError(err) {
  if (typeof navigator !== 'undefined' && navigator.onLine === false) return true;
  if (!err) return false;
  return (
    !err.response &&
    (err.code === 'ERR_NETWORK' ||
      err.code === 'ECONNABORTED' ||
      err.code === 'ETIMEDOUT' ||
      err.message === 'Network Error')
  );
}

export async function clearAllMemoryFallbackForTests() {
  memoryStores[STORE_SNAPSHOTS].clear();
  memoryStores[STORE_QUEUE].clear();
  memoryStores[STORE_SYNC_META].clear();
}
