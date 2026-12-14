// -*- mode: javascript; js-indent-level: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

/**
 * Service worker for App Inventor running without a server.
 *
 * The designer, the blocks editor and the companion load project files (images,
 * sounds, extension icons) by URL, as /ode/download/file/<projectId>/<path>.
 * Without a server those URLs would fail, so this worker answers them from the
 * IndexedDB storage that ai-local-store.js keeps.
 */
importScripts('static/js/ai-local-store.js');

var FILE_PATH = /\/ode\/download\/file\/(\d+)\/(.+)$/;

self.addEventListener('install', function() { self.skipWaiting(); });
self.addEventListener('activate', function(event) { event.waitUntil(self.clients.claim()); });

self.addEventListener('fetch', function(event) {
  if (event.request.method !== 'GET') return;
  var url = new URL(event.request.url);
  if (url.origin !== self.location.origin) return;
  var m = FILE_PATH.exec(url.pathname);
  if (!m) return;
  var pid = m[1];
  var path = decodeURIComponent(m[2]);
  event.respondWith(self.AILocal.readFileFromDb(pid, path).then(function(bytes) {
    if (!bytes) {
      return new Response('Not found', {status: 404, headers: {'Content-Type': 'text/plain'}});
    }
    return new Response(bytes, {
      status: 200,
      headers: {
        'Content-Type': self.AILocal.mimeType(path),
        'Cache-Control': 'no-store',
        'Access-Control-Allow-Origin': '*'
      }
    });
  }));
});
