/* The answers are kept in this browser, under the mobile number of the farmer: "padia.a.9876543210". The photos are in the photo store of the browser.
   There is no server yet, so nothing leaves the device. */
const get = k => { try { return localStorage.getItem("padia." + k) || ""; } catch { return ""; } };
const set = (k, v) => { try { v === "" ? localStorage.removeItem("padia." + k) : localStorage.setItem("padia." + k, v); } catch {} };
export const store = {
  key: "", all: {},
  get lang() { return get("lang"); }, set lang(v) { set("lang", v); },
  use(phone) { this.key = phone; try { this.all = JSON.parse(get("a." + phone) || "{}"); } catch { this.all = {}; } },
  start() { this.clean(); for (const k of this.forms()) if (k.startsWith("demo")) { const all = this.peek(k); if (all.demo) { delete all.demo; if (/^DEMO_/.test(all.farm_id)) delete all.farm_id; set("a." + k, JSON.stringify(all)); } } this.use(get("now")); },
  a: id => store.all[id] || "",
  put(id, v) { v = (v ?? "").toString(); if (v.trim()) this.all[id] = v; else delete this.all[id]; set("a." + this.key, JSON.stringify(this.all)); },
  known: phone => get("a." + phone) !== "",
  /** Registration with a number that is already here: its answers open, and the farmer that was open keeps the own number. */
  enter(phone) { if (/^\d{10}$/.test(this.key)) this.put("phone", this.key); else if (!this.key) set("a.", ""); this.open(phone); },
  /** The answers given so far move to this number. */
  move(phone) { const had = this.all; set("a." + this.key, ""); set("order", [phone, ...get("order").split(",").filter(k => k && k !== this.key && k !== phone)].join(",")); set("now", phone); this.key = phone; this.all = had; set("a." + phone, JSON.stringify(had)); },
  leave() { set("now", ""); this.use(""); },
  /* The enrolled farmers: every form filled on this device, the newest first. The demo forms of version 0.17 ("demo1" to "demo10") are among them. */
  forms() { let all = []; try { all = Object.keys(localStorage).map(k => k.match(/^padia\.a\.(\d{10}|demo\d+)$/)?.[1]).filter(Boolean).sort(); } catch {} const order = get("order").split(","), at = k => (order.indexOf(k) + 1) || 1e6; return all.sort((x, y) => at(x) - at(y)); },
  /** The answers of a form that is not open. */
  peek(key) { try { return JSON.parse(get("a." + key) || "{}"); } catch { return {}; } },
  open(key) { set("now", key); this.use(key); },
  /** Removes a form. Its photos are deleted a little later (clean), so that "Bring it back" can bring everything back. */
  drop(key) { this.clean(); const all = get("a." + key), open = this.key === key; set("a." + key, ""); set("gone", (all.match(/\bp\d{13}\b/g) || []).join(",")); if (open) this.leave(); return { key, all, open }; },
  undo(was) { set("gone", ""); set("a." + was.key, was.all); if (was.open) this.open(was.key); },
  clean() { for (const id of get("gone").split(",")) if (id) photos.drop(id); set("gone", ""); },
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
