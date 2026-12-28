/* The satellite map on which the farmer marks the corners of the field: a tap adds a corner, a corner can be moved, two fingers or the mouse wheel zoom.
   The same pictures as in the Android app (Esri World Imagery). */
const DEEP = 18, T = 256, rad = Math.PI / 180;   // DEEP: the closest satellite pictures that exist almost everywhere
const wx = lon => (lon + 180) / 360, wy = lat => (1 - Math.log(Math.tan(lat * rad) + 1 / Math.cos(lat * rad)) / Math.PI) / 2;
/** Loads the satellite pictures with which the map opens at this place, so that they are there when the farmer stands in the field without internet. */
export function warm(lat, lon) { const top = clamp(Math.floor(17.8 + Math.log2(Math.min(devicePixelRatio || 1, 2))), 2, DEEP); for (const [z, r] of [[top, 3], [top - 2, 1]]) { const n = 2 ** z, x0 = Math.floor(wx(lon) * n), y0 = Math.floor(wy(lat) * n); for (let y = y0 - r; y <= y0 + r; y++) for (let x = x0 - r; x <= x0 + r; x++) { const i = new Image(); i.crossOrigin = "anonymous"; i.fetchPriority = "low"; i.src = TILES + `${z}/${y}/${x}`; } } }
const TILES = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/";
const clamp = (x, a, b) => Math.min(b, Math.max(a, x));

export class FieldMap {
  /** corners: [[lat, lon], ...], changed from outside and from inside. start: where the map opens. closed: the finished field is only shown. pipe: the place of the pipe. pinned(place): a tap marks a place. */
  constructor(corners, start, changed) {
    this.corners = corners; this.changed = changed; this.frozen = false; this.closed = false; this.me = null; this.pipe = null; this.pinned = null; this.tiles = new Map();
    const c = this.view = document.createElement("canvas"); c.className = "map";
    const at = corners.length ? [corners.reduce((s, p) => s + p[0], 0) / corners.length, corners.reduce((s, p) => s + p[1], 0) / corners.length] : start;
    [this.lat, this.lon] = at || [22.5, 80]; this.zoom = at ? 17.5 : 4.4;
    this.size = new ResizeObserver(() => { const r = devicePixelRatio || 1; c.width = c.clientWidth * r; c.height = c.clientHeight * r; this.draw(); }); this.size.observe(c);
    this.touch();
  }
  close() { this.size.disconnect(); this.tiles.clear(); }
  goTo(p) { [this.lat, this.lon] = p; if (this.zoom < 17) this.zoom = 17.5; this.draw(); }
  closer(by, x = this.w / 2, y = this.h / 2) { const p = this.at(x, y); this.zoom = clamp(this.zoom + by, 4, 20); const [a, b] = this.px(p); this.move(x - a, y - b); }

  get w() { return this.view.clientWidth; } get h() { return this.view.clientHeight; } get scale() { return T * 2 ** this.zoom; }
  px([lat, lon]) { return [(wx(lon) - wx(this.lon)) * this.scale + this.w / 2, (wy(lat) - wy(this.lat)) * this.scale + this.h / 2]; }
  at(x, y) { const u = wx(this.lon) + (x - this.w / 2) / this.scale, v = wy(this.lat) + (y - this.h / 2) / this.scale; return [Math.atan(Math.sinh(Math.PI * (1 - 2 * v))) / rad, u * 360 - 180]; }
  move(dx, dy) { const p = this.at(this.w / 2 - dx, this.h / 2 - dy); this.lat = clamp(p[0], -80, 80); this.lon = p[1]; this.draw(); }
  draw() { if (!this.wait) this.wait = requestAnimationFrame(() => { this.wait = 0; if (this.w) this.paint(); }); }

  paint() { const r = devicePixelRatio || 1, g = this.view.getContext("2d"), { w, h } = this; g.setTransform(r, 0, 0, r, 0, 0); g.fillStyle = "#4a5a4f"; g.fillRect(0, 0, w, h);
    const z = clamp(Math.floor(this.zoom + .3 + Math.log2(Math.min(r, 2))), 2, DEEP), n = 2 ** z, s = this.scale / n, x0 = wx(this.lon) * n - w / 2 / s, y0 = wy(this.lat) * n - h / 2 / s;
    for (let ty = Math.floor(y0); ty <= y0 + h / s; ty++) for (let tx = Math.floor(x0); tx <= x0 + w / s; tx++) { if (ty < 0 || ty >= n) continue; const x = ((tx % n) + n) % n, to = [(tx - x0) * s, (ty - y0) * s, s + .7, s + .7], pic = this.tile(z, x, ty);
      if (pic) g.drawImage(pic, ...to); else for (let up = 1; up < 4; up++) { const q = this.tiles.get(`${z - up}/${ty >> up}/${x >> up}`); if (q?.ok) { const k = T >> up; g.drawImage(q, (x - ((x >> up) << up)) * k, (ty - ((ty >> up) << up)) * k, k, k, ...to); break; } } }
    const dot = (p, c) => { const [x, y] = this.px(p); g.beginPath(); g.arc(x, y, 9, 0, 7); g.fillStyle = "#fff"; g.fill(); g.beginPath(); g.arc(x, y, 6.5, 0, 7); g.fillStyle = c; g.fill(); }, l = this.corners;
    if (l.length) { g.beginPath(); l.forEach((p, i) => { const q = this.px(p); i ? g.lineTo(...q) : g.moveTo(...q); }); if (l.length > 2 && (this.closed || !this.frozen)) g.closePath(); if (l.length > 2) { g.fillStyle = "#5fae6d66"; g.fill(); } g.strokeStyle = "#fff"; g.lineWidth = 3; g.lineJoin = "round"; g.stroke(); if (!this.frozen || l.length === 1) l.forEach(p => dot(p, "#1d7a4c")); }
    if (this.pipe) { const [x, y] = this.px(this.pipe); g.beginPath(); g.moveTo(x, y); g.bezierCurveTo(x - 5, y - 11, x - 13, y - 16, x - 13, y - 25); g.arc(x, y - 25, 13, Math.PI, 0); g.bezierCurveTo(x + 13, y - 16, x + 5, y - 11, x, y); g.fillStyle = "#e2571c"; g.fill(); g.strokeStyle = "#fff"; g.lineWidth = 2.5; g.stroke(); g.beginPath(); g.arc(x, y - 25, 4.5, 0, 7); g.fillStyle = "#fff"; g.fill(); }
    if (this.me) dot(this.me, "#2f7de1");
    g.font = "11px sans-serif"; g.fillStyle = "#fff"; g.shadowBlur = 3; g.shadowColor = "#000"; g.fillText("Esri", w - 30, h - 7); g.shadowBlur = 0; }
  tile(z, x, y) { const k = `${z}/${y}/${x}`, had = this.tiles.get(k); if (had) return had.ok ? had : null;
    if (this.tiles.size > 260) for (const old of [...this.tiles.keys()].slice(0, 80)) this.tiles.delete(old);
    const i = new Image(); i.crossOrigin = "anonymous"; i.onload = () => { i.ok = true; this.draw(); }; i.onerror = () => setTimeout(() => { this.tiles.delete(k); if (this.view.isConnected) this.draw(); }, 5000);
    i.src = TILES + k; this.tiles.set(k, i); return null; }

  touch() { const c = this.view, on = new Map(); let held = -1, far = false, two = false, x0, y0, gap = 0;
    const spot = e => { const r = c.getBoundingClientRect(); return [e.clientX - r.left, e.clientY - r.top]; };
    const hit = ([x, y]) => { if (this.frozen) return -1; let best = -1, d = 26; this.corners.forEach((p, i) => { const [a, b] = this.px(p), n = Math.hypot(a - x, b - y); if (n < d) { d = n; best = i; } }); return best; };
    c.onpointerdown = e => { if (e.button) return; try { c.setPointerCapture(e.pointerId); } catch {} const p = spot(e); on.set(e.pointerId, p); if (on.size === 1) { [x0, y0] = p; far = two = false; held = hit(p); } else { two = true; held = -1; gap = 0; } };
    c.onpointermove = e => { const p = spot(e); if (!on.has(e.pointerId)) { if (e.pointerType === "mouse") c.style.cursor = this.frozen ? this.pinned ? "crosshair" : "grab" : hit(p) < 0 ? "crosshair" : "move"; return; } const was = on.get(e.pointerId); on.set(e.pointerId, p);
      if (two) { if (on.size < 2) return; const [a, b] = [...on.values()], d = Math.hypot(a[0] - b[0], a[1] - b[1]); this.move((p[0] - was[0]) / 2, (p[1] - was[1]) / 2); if (gap && d) this.closer(Math.log2(d / gap), (a[0] + b[0]) / 2, (a[1] + b[1]) / 2); gap = d; return; }
      if (!far && Math.hypot(p[0] - x0, p[1] - y0) > 8) { far = true; if (held < 0) return; }
      if (far) { if (held >= 0) { this.corners[held] = this.at(...p); this.draw(); } else this.move(p[0] - was[0], p[1] - was[1]); } };
    c.onpointerup = e => { if (!on.has(e.pointerId)) return; const p = spot(e); on.delete(e.pointerId); if (two) return; if (far && held >= 0) this.changed(); else if (!far && this.pinned) this.pinned(this.at(...p)); else if (!far && held < 0 && !this.frozen) { this.corners.push(this.at(...p)); this.draw(); this.changed(); } };
    c.onpointercancel = e => on.delete(e.pointerId);
    c.onwheel = e => { e.preventDefault(); const [x, y] = spot(e); this.closer(clamp(-e.deltaY / 240, -.7, .7), x, y); }; }
}
