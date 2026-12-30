/* Lets the website open and work without internet, also inside the Android app made with Median.
   At the first opening with internet all pages, pictures and languages are stored on the device; app.js then fetches the villages of all states.
   After that everything is taken from the device first, so it also opens at once on a weak connection. A new version is fetched as a whole in the background and replaces the old one only when it is complete.
   build.mjs fills in the version, the villages version and the list of files. */
const APP = "padia-app-VERSION", LAND = "padia-villages-LANDS", MAP = "padia-map", VOICE = "padia-voice-1", FILES = [];
self.addEventListener("install", e => { self.skipWaiting(); e.waitUntil(caches.open(APP).then(c => c.addAll(FILES.map(f => new Request(f, { cache: "reload" }))))); });
self.addEventListener("activate", e => e.waitUntil(caches.keys().then(l => Promise.all(l.filter(k => ![APP, LAND, MAP, VOICE].includes(k)).map(k => caches.delete(k)))).then(() => self.clients.claim())));
/** From the device; what is not there yet comes from the internet and is kept. */
async function first(name, request) { const c = await caches.open(name), had = await c.match(request, { ignoreSearch: true, ignoreVary: true }); if (had) return had; const r = await fetch(request); if (r.ok) await c.put(request, r.clone()).catch(() => {}); return r; }
self.addEventListener("fetch", e => { const u = new URL(e.request.url); if (e.request.method !== "GET") return;
  if (u.host === "server.arcgisonline.com") return e.respondWith(first(MAP, e.request).then(r => { e.waitUntil(tidy()); return r; }));
  if (u.origin !== location.origin || u.pathname.startsWith("/api/") || u.searchParams.has("live")) return;   // the answers of the adviser are never stored, and the version is always asked from the internet
  if (e.request.mode === "navigate") return e.respondWith(caches.open(APP).then(c => c.match("./")).then(r => r || fetch(e.request)));
  e.respondWith(first(u.pathname.includes("/villages/") ? LAND : APP, e.request)); });
/** Not more than 900 satellite pictures: the oldest go. */
let count = 0;
async function tidy() { if (++count % 50) return; const c = await caches.open(MAP), k = await c.keys(); if (k.length > 900) await Promise.all(k.slice(0, 200).map(x => c.delete(x))); }
