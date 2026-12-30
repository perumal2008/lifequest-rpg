/* LIFEQUEST PWA Service Worker — static shell + Web Push, NEVER caches API/auth data */
const CACHE_VERSION = 'v6';
const STATIC_CACHE = `lifequest-static-${CACHE_VERSION}`;
const PRECACHE_URLS = [
  '/',
  '/offline.html',
  '/manifest.webmanifest',
  '/icons/icon-192.png?v=4',
  '/icons/icon-512.png?v=4',
  '/icons/maskable-192.png?v=4',
  '/icons/maskable-512.png?v=4',
  '/icons/apple-touch-icon.png?v=4',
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

  if (request.method !== 'GET') return;

  const url = new URL(request.url);

  if (url.origin !== self.location.origin) return;
  if (url.pathname.startsWith('/api/') || url.pathname.startsWith('/downloads/')) return;
  if (request.headers.get('Authorization')) return;

  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response && response.ok && response.type === 'basic') {
            const copy = response.clone();
            caches.open(STATIC_CACHE).then((cache) => cache.put('/', copy));
          }
          return response;
        })
        .catch(() => caches.match('/').then((shell) => shell || caches.match('/offline.html')))
    );
    return;
  }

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

self.addEventListener('push', (event) => {
  let payload = {
    id: `lq-${Date.now()}`,
    title: 'LIFEQUEST SYSTEM',
    body: 'Your scheduled quest update is ready, Hunter!',
    url: '/dashboard',
    category: 'SYSTEM',
    icon: '/icons/icon-192.png?v=3',
    badge: '/icons/maskable-192.png?v=3',
    timestamp: Date.now(),
  };

  if (event.data) {
    try {
      const parsed = event.data.json();
      payload = { ...payload, ...parsed };
    } catch {
      const text = event.data.text();
      if (text) payload.body = text;
    }
  }

  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      const focusedClient = windowClients.find((c) => c.visibilityState === 'visible' && c.focused);
      if (focusedClient) {
        focusedClient.postMessage({ type: 'LIFEQUEST_PUSH_FOREGROUND', payload });
        return null;
      }

      // Also notify any open background tabs so in-app history updates on resume
      windowClients.forEach((c) => {
        try {
          c.postMessage({ type: 'LIFEQUEST_PUSH_BACKGROUND', payload });
        } catch {
          // ignore
        }
      });

      return self.registration.showNotification(payload.title || 'LIFEQUEST SYSTEM', {
        body: payload.body || 'New update available, Hunter!',
        icon: payload.icon || '/icons/icon-192.png?v=3',
        badge: payload.badge || '/icons/maskable-192.png?v=3',
        tag: payload.id || `lq-${Date.now()}`,
        renotify: false,
        timestamp: payload.timestamp || Date.now(),
        data: {
          url: payload.url || '/dashboard',
          category: payload.category || 'SYSTEM',
          id: payload.id,
        },
        actions: [
          { action: 'open', title: 'Open LIFEQUEST' },
        ],
      });
    })
  );
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const targetPath = (event.notification.data && event.notification.data.url) || '/dashboard';
  const targetUrl = new URL(targetPath, self.location.origin).href;

  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      for (const client of windowClients) {
        if (client.url.startsWith(self.location.origin) && 'focus' in client) {
          return client.focus().then((focused) => {
            if (focused && 'navigate' in focused) {
              return focused.navigate(targetUrl);
            }
            return focused;
          });
        }
      }
      if (self.clients.openWindow) {
        return self.clients.openWindow(targetUrl);
      }
      return null;
    })
  );
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});
