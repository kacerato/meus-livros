'use strict';
const cacheName = 'meus-livros-shell-v1';
const here = new URL('./', self.location.href);
const appFiles = ['./', './index.html', './styles.css', './app.js', './data.mjs', './pwa.js', './manifest.webmanifest', './assets/logo.svg', './assets/mascot.svg'];
const manifest = new Set(appFiles.map(path => new URL(path, here).href));
self.addEventListener('install', event => {
  event.waitUntil(caches.open(cacheName).then(cache => cache.addAll(appFiles)));
});
self.addEventListener('activate', event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys
    .filter(key => key.startsWith('meus-livros-shell-') && key !== cacheName)
    .map(key => caches.delete(key)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', event => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method !== 'GET' || !url.href.startsWith(here.href)) return;
  if (request.mode === 'navigate') {
    event.respondWith(fetch(request).catch(() => caches.match(new URL('./index.html', here))));
  } else if (manifest.has(url.href) || url.pathname.startsWith(new URL('./assets/', here).pathname)) {
    event.respondWith(caches.match(request).then(cached => cached || fetch(request).then(response => {
      if (response.ok) {
        const clone = response.clone();
        event.waitUntil(caches.open(cacheName).then(cache => cache.put(request, clone)));
      }
      return response;
    })));
  }
});
