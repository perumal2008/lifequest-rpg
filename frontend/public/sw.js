/* LIFEQUEST PWA Service Worker — static shell only, NEVER caches API/auth data */
const CACHE_VERSION = 'v3';
const STATIC_CACHE = `lifequest-static-${CACHE_VERSION}`;
const PRECACHE_URLS = [
  '/offline.html',
  '/manifest.webmanifest',
  '/icons/icon-192.png?v=3',
  '/icons/icon-512.png?v=3',
  '/icons/maskable-192.png?v=3',
  '/icons/maskable-512.png?v=3',
  '/icons/apple-touch-icon.png?v=3',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(STATIC_CACHE)
      .then((cache) => cache.addAll(PRECACHE_URLS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(
        keys
          .filter((key) => key.startsWith('lifequest-static-') && key !== STATIC_CACHE)
          .map((key) => caches.delete(key))
      ))
      .then(() => self.clients.claim())
  );
});

function isCacheableStaticPath(pathname) {
  return (
    pathname.startsWith('/assets/')
    || pathname.startsWith('/icons/')
    || pathname.startsWith('/art/')
    || pathname === '/manifest.webmanifest'
    || pathname === '/offline.html'
  );
}

self.addEventListener('fetch', (event) => {
  const { request } = event;

  // Never intercept non-GET requests (login, register, XP awards, schedule mutations, etc.)
  if (request.method !== 'GET') return;

  const url = new URL(request.url);

  // Never intercept or cache cross-origin API requests (e.g., Render backend / JWT calls)
  if (url.origin !== self.location.origin) return;

  // Never cache API endpoints, downloads (APK binaries), or auth routes
  if (url.pathname.startsWith('/api/') || url.pathname.startsWith('/downloads/')) return;

  // Never cache requests carrying an Authorization header
  if (request.headers.get('Authorization')) return;

  // Navigation requests: network-first so updates reflect immediately, offline fallback when disconnected
  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request).catch(() => caches.match('/offline.html'))
    );
    return;
  }

  // Immutable hashed Vite bundles (/assets/*): cache-first, populate on fetch
  if (url.pathname.startsWith('/assets/')) {
    event.respondWith(
      caches.match(request).then((cached) => {
        if (cached) return cached;
        return fetch(request).then((response) => {
          if (response && response.ok && response.type === 'basic') {
            const copy = response.clone();
            caches.open(STATIC_CACHE).then((cache) => cache.put(request, copy));
          }
          return response;
        });
      })
    );
    return;
  }

  // Static icons, art, manifest, offline fallback: stale-while-revalidate
  if (isCacheableStaticPath(url.pathname)) {
    event.respondWith(
      caches.match(request).then((cached) => {
        const networkFetch = fetch(request)
          .then((response) => {
            if (response && response.ok && response.type === 'basic') {
              const copy = response.clone();
              caches.open(STATIC_CACHE).then((cache) => cache.put(request, copy));
            }
            return response;
          })
          .catch(() => cached);
        return cached || networkFetch;
      })
    );
  }
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});
