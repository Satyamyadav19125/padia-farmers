/* Shows the website on this computer: http://localhost:4100. "node web/serve.mjs open" also opens the browser. */
import { createServer } from "node:http";
import { readFile } from "node:fs/promises";
import { exec } from "node:child_process";
import { dirname, extname, join, normalize } from "node:path";
import { fileURLToPath } from "node:url";
import "./build.mjs";
import adviser from "../api/adviser.mjs";
const site = join(dirname(fileURLToPath(import.meta.url)), "site"), port = process.env.PORT || 4100, url = `http://localhost:${port}`;
const TYPE = { ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".css": "text/css; charset=utf-8", ".json": "application/json", ".txt": "text/plain; charset=utf-8", ".svg": "image/svg+xml", ".webp": "image/webp", ".png": "image/png", ".webmanifest": "application/manifest+json" };
/* On this computer the browser must not keep a stored copy, otherwise the page still opens after the server is stopped. This replaces sw.js and removes an older copy. Answers and photos stay. */
const NO_COPY = `self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", e => e.waitUntil((async () => { for (const k of await caches.keys()) await caches.delete(k); const open = await self.clients.matchAll({ type: "window" }); await self.registration.unregister(); for (const c of open) c.navigate(c.url).catch(() => {}); })()));`;
const show = () => { if (process.argv.includes("open")) exec(`start "" "${url}"`); };
createServer(async (q, r) => { if (q.url.startsWith("/api/adviser")) return adviser(q, r); const p = normalize(decodeURIComponent(new URL(q.url, url).pathname)); const f = join(site, p.endsWith("\\") || p.endsWith("/") ? p + "index.html" : p);
  try { if (!f.startsWith(site)) throw 0; const b = f === join(site, "sw.js") ? NO_COPY : await readFile(f); r.writeHead(200, { "Content-Type": TYPE[extname(f)] || "application/octet-stream", "Cache-Control": "no-cache" }); r.end(b); } catch { r.writeHead(404); r.end("Not found"); } })
  .on("error", e => { if (e.code === "EADDRINUSE") { console.log("The website is already open at " + url); show(); } else throw e; }).listen(port, "127.0.0.1", () => { console.log(`Padia Farmers: ${url}\nKeep this window open. Close it to stop the website.`); show(); });
