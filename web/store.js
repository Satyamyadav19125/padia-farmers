/* The answers are kept in this browser, under the mobile number of the farmer: "padia.a.9876543210". The photos are in the photo store of the browser.
   There is no server yet, so nothing leaves the device. */
const get = k => { try { return localStorage.getItem("padia." + k) || ""; } catch { return ""; } };
const set = (k, v) => { try { v === "" ? localStorage.removeItem("padia." + k) : localStorage.setItem("padia." + k, v); } catch {} };
export const store = {
  key: "", all: {},
  get lang() { return get("lang"); }, set lang(v) { set("lang", v); },
  use(phone) { this.key = phone; try { this.all = JSON.parse(get("a." + phone) || "{}"); } catch { this.all = {}; } },
  start() { this.use(get("now")); },
  a: id => store.all[id] || "",
  put(id, v) { v = (v ?? "").toString(); if (v.trim()) this.all[id] = v; else delete this.all[id]; set("a." + this.key, JSON.stringify(this.all)); },
  known: phone => get("a." + phone) !== "",
  /** Opens the answers of this number. */
  enter(phone) { if (!this.key) set("a.", ""); set("now", phone); this.use(phone); },
  /** The answers given so far move to this number. */
  move(phone) { const had = this.all; set("a." + this.key, ""); set("now", phone); this.key = phone; this.all = had; set("a." + phone, JSON.stringify(had)); },
  leave() { set("now", ""); this.use(""); },
  /* Demo forms: up to 10, each with its own answers under "demo1" to "demo10". The farmer who used the app before is remembered. */
  get demo() { return /^demo\d+$/.test(this.key) ? +this.key.slice(4) : 0; },
  demos: () => Array.from({ length: 10 }, (_, i) => i + 1).filter(n => get("a.demo" + n) !== ""),
  /** The answers of a demo form that is not open. */
  peek(n) { try { return JSON.parse(get("a.demo" + n) || "{}"); } catch { return {}; } },
  openDemo(n) { if (!this.demo) set("real", this.key); set("now", "demo" + n); this.use("demo" + n); if (!this.a("demo")) { this.put("demo", "1"); this.put("farm_id", `DEMO_FARM_${String(n).padStart(2, "0")}`); } },
  closeDemo() { if (!this.demo) return; const real = get("real"); set("real", ""); set("now", real); this.use(real); },
  dropDemo(n) { const all = this.peek(n); if (this.demo === n) this.closeDemo(); set("a.demo" + n, ""); for (const id of JSON.stringify(all).match(/\bp\d{13}\b/g) || []) photos.drop(id); },
};

/* ---------- photos ---------- */
let db;
const open = () => db ||= new Promise((ok, no) => { const r = indexedDB.open("padia", 1); r.onupgradeneeded = () => r.result.createObjectStore("photos"); r.onsuccess = () => ok(r.result); r.onerror = () => no(r.error); });
const act = async (mode, f) => { const d = await open(); return new Promise((ok, no) => { const t = d.transaction("photos", mode), r = f(t.objectStore("photos")); t.oncomplete = () => ok(r.result); t.onerror = t.onabort = () => no(t.error); }); };
export const photos = {
  load: id => id ? act("readonly", s => s.get(id)).catch(() => null) : Promise.resolve(null),
  /** Saves a picture and gives its name. The old one is deleted. */
  async save(blob, old) { const id = `p${Date.now()}`; await act("readwrite", s => s.put(blob, id)); if (old) this.drop(old); return id; },
  drop: id => act("readwrite", s => s.delete(id)).catch(() => {}),
};
