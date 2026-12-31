/* Padia Farmers as a website. On a phone it looks like the Android app; on a computer the eight steps stand on the left and the questions beside them (style.css).
   The questions and rules are in project.js, the answers are kept in store.js. */
import { LANGS, lang, speakIn, w, say, sentences } from "./lang.js";
import { REGISTRATION, PRE, PROJECT, FARM, FIVE, LAST, COMING, END, PIPE, READ, BASELINE, endSeason, readings, waterLevel, levelText, advice, metres, When, pages, asked, told, wrong, covered, missing, firstOpen, toggle, full, DEMO, isOpen, ruledOut, farmId, note, spots, flat, acres, short, num, unitOf, varieties, food, foodKg, grown, fiveYears, comingYear, year, baseYear, dayOf } from "./project.js";
import { nameIn, written, forHindiVoice } from "./names.js";
import { around, blocksIn, spotAt } from "./places.js";
import { FieldMap, warm } from "./map.js";
import { store, photos } from "./store.js";
import { topics, find as findAnswer, clean } from "./adviser.js";
import { subjects, asksAbout, closest } from "./mine.js";

const a = store.a, put = (id, v) => store.put(id, v), $ = s => document.querySelector(s), app = $("#app");
const calm = matchMedia("(prefers-reduced-motion: reduce)");

/* ---------- pieces ---------- */
/** An element. p: class, text, on... and attributes. Empty children are left out. */
function h(tag, p = {}, ...kids) { const e = document.createElement(tag); if (typeof p === "string") p = { class: p };
  for (const [k, v] of Object.entries(p)) if (v === undefined || v === false || v === null) continue; else if (k === "class") e.className = v; else if (k === "text") e.textContent = v; else if (k.startsWith("on")) e[k] = v; else e.setAttribute(k, v === true ? "" : v);
  e.append(...kids.flat(9).filter(Boolean)); return e; }
const ICONS = { mic: "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21M9 21h6", demo: "M6 3h12v18H6zM9 8h6M9 12h6M9 16h3", pin: "M12 21.500c-4-5-6.500-8-6.500-11.500a6.500 6.500 0 0 1 13 0c0 3.500-2.500 6.500-6.500 11.500zM12 7.800a2.200 2.200 0 1 0 .01 0", next: "M5 12H19M13 6l6 6-6 6", tick: "M4.5 12.5l5 5L19.5 7", cross: "M6 6l12 12M18 6L6 18", back: "M15 5l-7 7 7 7", cam: "M3 8h4l2 -3h6l2 3h4v11H3zM12 9.5a3.7 3.7 0 1 0 0.01 0", walk: "M13 4.2a0.9 0.9 0 1 0 0.01 0M12.5 8.5l-1.5 6 3.5 2.5 1 4.5M11 14.5L8 21.5M12.5 8.5L8.5 10.5 7.5 13.5M12.5 8.5l2.5 3 3 0.8",
  hand: "M9 12V4.5a1.5 1.5 0 0 1 3 0V11M12 10.5a1.5 1.5 0 0 1 3 0V12M15 11.5a1.5 1.5 0 0 1 3 0V16a5.5 5.5 0 0 1 -5.5 5.5h-1C8.5 21.5 7 19 5 15a1.5 1.5 0 0 1 2.5 -1.6L9 15", undo: "M8 5L4 9l4 4M4 9h10a5.5 5.5 0 0 1 0 11h-4", send: "M3 11.5L21 3l-6 18 -4 -7.5zM11 13.5L21 3", pen: "M4 20l1 -4.5L16 4.5l3.5 3.5L8.5 19z",
  home: "M4 11l8 -7 8 7M6 9.5V20h12V9.5M10 20v-5.5h4V20", lock: "M5 11h14v10H5zM8 11V8a4 4 0 0 1 8 0v3", loop: "M19 8a8 8 0 1 0 1 5M20 3v5.5h-5.5", words: "M4 5h16v11H11l-4 4v-4H4zM8 9h8M8 12h5", speak: "M3 9V15H7L12 20V4L7 9zM15.5 9Q17.5 12 15.5 15M18 6.5Q22 12 18 17.5", picture: "M3 5h18v14H3zM8 9.200a1.300 1.300 0 1 0 .01 0M3.500 17.500l5.500-5 4 3.500 3-2.500 4.500 4" };
function ico(n, size = 22, line = 2.2) { const t = h("i", { class: "ico ico-" + n, "aria-hidden": true }); t.innerHTML = `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${line}" stroke-linecap="round" stroke-linejoin="round"><path d="${ICONS[n]}"/></svg>`; return t; }
const pic = (n, cls = "") => h("img", { src: n === "pipe" ? "pipe.svg" : `img/${n}.webp`, alt: "", class: cls, draggable: "false" });
const LOGO = `<svg viewBox="32 3 232 104" role="img" aria-label="Padia Farmers"><g fill="#1c8a4f"><path d="M32 26h12v58H32zM122 26h12v43h-12zM177 5h12v64h-12zM197 26h12v43h-12zM252 26h12v43h-12z"/><circle cx="203" cy="14" r="7.2"/><g fill="none" stroke="#1c8a4f" stroke-width="8"><circle cx="57" cy="47" r="18"/><circle cx="109" cy="47" r="18"/><circle cx="164" cy="47" r="18"/><circle cx="239" cy="47" r="18"/></g></g><path fill="#3fa6d3" d="M43.100 48.500Q50 44.500 57 48T70.900 47.500A14 14 0 0 1 43.100 48.500z"/><text x="264" y="101" text-anchor="end" font-size="27" font-weight="500" fill="#1c8a4f">Farmers</text></svg>`;
const logo = () => { const e = h("div", "logo"); e.innerHTML = LOGO; return e; };
const btn = (cls, t, icon, f) => h("button", { class: "btn " + cls, type: "button", onclick: f }, icon && ico(icon), h("span", { text: t }));
/** The next thing to do: green and glowing. */
const glow = (t, icon, f) => btn("glow", t, icon, f);
const line = (t, icon, f) => btn("line", t, icon, f);
const words = (t, cls = "") => h("p", { class: cls, text: t });
const head = t => h("h3", { text: t });
const own = e => { e.dataset.own = ""; return e; };
const box = (cls, ...kids) => h("div", "box " + cls, ...kids);
/** kind: text, digits, number or phone. */
function field(label, kind, max, value, typed, x = {}) { const e = h("input", { type: "text", maxlength: max, autocomplete: "off", inputmode: { digits: "numeric", number: "decimal", phone: "tel" }[kind], autocapitalize: x.caps || "words", "data-k": x.key || label });
  e.value = value; e.oninput = () => { if (kind === "digits" || kind === "phone") e.value = e.value.replace(/\D/g, ""); if (kind === "number") e.value = e.value.replace(",", ".").replace(/[^\d.]/g, ""); typed(e.value.trim()); };
  e.onkeydown = v => { if (v.key === "Enter" && !v.isComposing) { v.preventDefault(); x.enter ? x.enter() : e.closest(".sheet") || !e.closest(".qs") ? 0 : forward(); } }; return h("label", "field", h("span", { text: label }), e); }
/** Opens a list. */
const drop = (now, f, empty = w("Choose")) => h("button", { class: "btn line drop" + (now ? " has" : ""), type: "button", onclick: f }, h("span", { text: now || empty }), h("b", { text: "▾", "aria-hidden": true }));
/** One answer to tap, with a picture where there is one. */
const option = (t, on, many, f, picture) => h("button", { class: "opt" + (on ? " on" : "") + (picture ? " with" : ""), type: "button", "aria-pressed": on ? "true" : "false", onclick: f }, picture && pic(picture), h("span", { text: t }), on ? ico("tick", 22, 3.4) : many && h("i", "tickbox"));

/** The texts say "this phone". On a computer that word is changed. */
const PC = { en: ["phone", "computer"], hi: ["फ़ोन", "कंप्यूटर"], pa: ["ਫ਼ੋਨ", "ਕੰਪਿਊਟਰ"], bn: ["ফোনে", "কম্পিউটারে"], or: ["ଫୋନରେ", "କମ୍ପ୍ୟୁଟରରେ"], te: ["ఫోన్", "కంప్యూటర్"], ta: ["ஃபோனில்", "கணினியில்"], mr: ["फोनमध्ये", "संगणकात"], gu: ["ફોનમાં", "કમ્પ્યુટરમાં"], kn: ["ಫೋನ್", "ಕಂಪ್ಯೂಟರ್"], ml: ["ഫോണിൽ", "കമ്പ്യൂട്ടറിൽ"], as: ["ফোনত", "কম্পিউটাৰত"], ur: ["فون", "کمپیوٹر"] };
const device = t => matchMedia("(min-width: 900px) and (pointer: fine)").matches ? t.replaceAll(...PC[lang]) : t;

/* ---------- windows ---------- */
let sheetOpen = null, before = null;
function sheet(...kids) { closeSheet(); $(".toast")?.remove(); before = document.activeElement; const b = h("div", { class: "sheet", role: "dialog", "aria-modal": "true", tabindex: "-1" }, ...kids); sheetOpen = h("div", { class: "shade", onclick: e => { if (e.target === sheetOpen) closeSheet(); } }, b); document.body.append(sheetOpen); b.focus(); return b; }
function closeSheet() { if (!sheetOpen) return; hush(); sheetOpen.remove(); sheetOpen = null; if (before?.isConnected) before.focus({ preventScroll: true }); }
addEventListener("keydown", e => { if (e.key === "Escape") at === "CAMERA" ? goBack() : closeSheet(); });
/** A short line at the bottom that goes away by itself. */
function brief(t) { $(".toast")?.remove(); const e = h("div", { class: "toast", role: "status", text: t }); document.body.append(e); setTimeout(() => e.remove(), 3500); }

/* ---------- the voice ---------- */
let turn = 0, lit = null, talking = [];
const voice = window.speechSynthesis;
/** Phones give their voices a moment later. */
const voices = () => new Promise(ok => { if (!voice) return ok([]); const l = voice.getVoices(); if (l.length) return ok(l); const f = () => ok(voice.getVoices()); voice.addEventListener("voiceschanged", f, { once: true }); setTimeout(f, 1200); });
/** Our own Hindi voice, the same as in the Android app. It runs inside the browser: no text leaves the device. It is loaded once (124 MB, then it also works without internet),
 *  only on computers: a phone would need too much data and time for it and has a good Hindi voice already. */
const VOICE = "https://padiahorizon.earth/advisor/voice/1/voice.js";
const hindi = { worker: null, ready: false, broken: false, seq: 0, jobs: new Map(), sound: null, waits: false,
  can: () => lang === "hi" && !hindi.broken && !!window.Worker && !!window.AudioContext && !!window.DecompressionStream && !/Android|iPhone|iPad|Mobile/i.test(navigator.userAgent) && !navigator.connection?.saveData,
  wake() { if (hindi.worker || !hindi.can()) return; const fail = () => { hindi.broken = true; hindi.worker?.terminate(); hindi.worker = null; const l = [...hindi.jobs.values()]; hindi.jobs.clear(); l[0]?.fail(); };
    try { hindi.worker = new Worker(URL.createObjectURL(new Blob([`import "${VOICE}";`], { type: "text/javascript" })), { type: "module" }); } catch { return fail(); }
    hindi.worker.onerror = fail; hindi.worker.onmessage = e => { const d = e.data; if (d.error) return fail(); if (d.ready) { hindi.ready = true; if (hindi.waits) $(".toast")?.remove(); hindi.waits = false; } else if (d.progress) { if (hindi.waits) brief(`${w("Listen")}: ${Math.round(d.progress * 100)} %`); } else hindi.jobs.get(d.id)?.got(d); };
    hindi.worker.postMessage({ load: true }); },
  stop() { hindi.waits = false; hindi.jobs.clear(); hindi.worker?.postMessage({ stop: hindi.seq }); },
  say(l, mine) { hindi.wake(); if (!hindi.worker) return again(0); const c = hindi.sound ||= new AudioContext(); c.resume(); hindi.waits = !hindi.ready; if (hindi.waits) brief(`${w("Listen")}: 0 %`); let at = 0; const when = (t, f) => setTimeout(() => mine === turn && f?.(), Math.max(0, (t - c.currentTime) * 1000));
    async function again(i) { const s = await speaker(); if (mine === turn) s ? queue(l.slice(i), s, mine) : brief(noVoice()); }
    l.forEach((x, i) => { const id = ++hindi.seq; let begun = false; hindi.jobs.set(id, { fail: () => mine === turn && again(i), got(d) { if (mine !== turn) return; const b = c.createBuffer(1, d.pcm.length, d.rate), n = c.createBufferSource(); b.copyToChannel(d.pcm, 0); n.buffer = b; n.connect(c.destination); at = Math.max(at, c.currentTime + .05); n.start(at); talking.push(n);
        if (!begun) { begun = true; when(at, x.start); } at += b.duration + .2; if (d.last) { hindi.jobs.delete(id); when(at - .1, x.end); } } }); hindi.worker.postMessage({ id, text: x.text, lang: "hi" }); }); } };
/** The voice of the chosen language. Without one a Hindi voice reads the same words. Null: there is no voice. */
async function speaker(local) { if (hindi.can()) return { own: true, v: { lang: "hi-IN", localService: true } }; const l = (await voices()).filter(v => !local || v.localService), of = c => l.filter(v => v.lang.toLowerCase().replace("_", "-").startsWith(c)).sort((x, y) => score(y) - score(x))[0], score = v => (/-in/i.test(v.lang) || /_in/i.test(v.lang) ? 4 : 0) + (/natural|google/i.test(v.name) ? 2 : 0) - (/espeak/i.test(v.name + v.voiceURI) ? 8 : 0);
  const mine = of(lang); if (mine) return { v: mine, way: t => t }; const hi = lang !== "en" && lang !== "ur" && of("hi"); return hi ? { v: hi, way: forHindiVoice } : null; }
function hush() { turn++; voice?.cancel(); talking.forEach(x => x.stop?.()); hindi.stop(); talking = []; lit?.classList.remove("lit"); lit = null; }
/** Says the texts one after the other: [{ text, start, bound, end }]. A voice from the internet can fail: then it is tried again, and after that a voice of the device goes on.
 *  At full volume the loudest sounds crack, the simple robot voice (eSpeak) most of all, so both are a little quieter. */
function queue(l, s, mine, tries = 0) { if (s.own) return hindi.say(l, mine); let failed = false; talking = l.map((x, i) => { const u = new SpeechSynthesisUtterance(s.way(x.text).replaceAll("AWD", s.v.lang.toLowerCase().startsWith("hi") ? "ए-डब्ल्यू-डी" : "A-W-D").replace(/[✕▾]/g, "").replaceAll("_", " ")), on = f => e => { if (mine === turn) f?.(e); };
    u.voice = s.v; u.lang = s.v.lang; [u.rate, u.volume] = /espeak/i.test(s.v.name + s.v.voiceURI) ? [.8, .55] : [.92, .78]; u.onstart = on(x.start); u.onboundary = on(x.bound); u.onend = on(x.end);
    u.onerror = on(async e => { if (failed || ["canceled", "interrupted", "not-allowed"].includes(e.error)) return; failed = true; mine = ++turn; voice.cancel(); if (tries >= 2) return brief(noVoice()); await new Promise(ok => setTimeout(ok, 400)); const next = tries ? await speaker(true) || s : s; if (mine === turn) queue(l.slice(i), next, mine, tries + 1); });
    return u; }); talking.forEach(u => voice.speak(u)); }
const noVoice = () => device(w("This phone has no voice for this language. It can be added in the phone’s settings."));
/** Short sentences together: without a long pause between them, and short enough that no browser stops in the middle. */
const joined = l => l.reduce((r, x) => { if (r.length && r.at(-1).length + x.length <= 160) r[r.length - 1] += x; else r.push(x); return r; }, []);
/** Says one text. fader(n): the word that is being said. */
async function speak(text, fader) { hush(); const mine = turn, s = await speaker(); if (mine !== turn) return; if (!s) return brief(noVoice()); let from = 0;
  queue(joined(sentences(text)).map(x => { const i = from; from += x.trim().split(/\s+/).length; return { text: x, start: () => fader?.(i), bound: e => e.name !== "sentence" && fader?.(i + (x.slice(0, e.charIndex).match(/\s+/g) || []).length) }; }), s, mine); }
/** Reads the opened page and lights up what is being read. A voice from the internet gets no personal answers (data-own). */
async function readPage(root = $(".page")) { hush(); const mine = turn, s = await speaker(); if (mine !== turn) return; if (!s) return brief(noVoice());
  const l = [...root.querySelectorAll("p,h1,h2,h3,span,li")].filter(e => !e.closest(".tools,.lang") && (s.v.localService || !e.closest("[data-own]")) && !e.children.length && e.offsetParent && /[\p{L}\p{N}]/u.test(e.textContent)), off = () => { lit?.classList.remove("lit"); lit = null; };
  queue(l.map(e => ({ text: e.textContent, start: () => { off(); lit = e; e.classList.add("lit"); e.scrollIntoView({ block: "nearest", behavior: "smooth" }); }, end: () => { if (lit === e) off(); } })), s, mine); }

/* ---------- the helper: explains the page, in writing and with the voice ---------- */
const heard = new Set();
function tip() { switch (at) { case "WELCOME": return "भाषा चुनिए। Choose your language."; case "HOME": { const n = nextPart(); return w("There are 8 steps. Do them one after the other, from top to bottom. The step with the green light is next. A green tick means it is complete.") + (n ? " " + say("Your next step is: {0}.", n.name) : ""); }
  case "PROJ": return group === "kyc" ? w("The KYC has two parts. Do them one after the other.") : group === "measure" ? w("First fix the AWD pipe in the field. Then you can take readings.") : w("The baseline survey has three parts. Do them one after the other.");
  case "ADVISER": return w("Write or speak your question. The Adviser explains paddy and AWD."); case "FARMERS": return w("Search, filter or sort the farmers. Tap a farmer to see the answers."); case "FORM": return w("Here you see your answers. You can change them."); case "REVIEW": return w("Here you see your answers. You can change them."); case "CAMERA": return w("Hold the phone still. Everything must be inside the picture.");
  case "TRAIN": return w("This is the AWD training. Move the page up and read each part. Then you can answer the questions of the quiz.");
  case "YEARS": return w("Choose a year. Then tell us the crops of each season: Kharif, Rabi and Zaid."); case "SEASONS": return w("Choose a season and tell us which crops you grew.");
  default: return section.text + ". " + asked(page(), a).filter(q => q.kind !== "KNOWN").map(q => q.kind === "NOTE" ? q.text + ". " + note(q.id).join(" ") : [q.text + (/[\p{L}\p{N}]$/u.test(q.text) ? "." : ""), hinted(q), ways(q)].filter(Boolean).join(" ")).join(" ") + " " + w("Then press the green button."); } }
/** The answers that can be chosen. Long lists are only opened, not read. */
function ways(q) { const l = q.kind === "YES" ? [w("Yes"), w("No")] : ["PICK", "MANY", "FOOD"].includes(q.kind) || (q.kind === "LIST" && q.opts.length && q.opts.length <= 12) ? q.opts.map(o => o.text) : []; return l.length ? say("You can choose: {0}.", l.join(", ")) : ""; }
/** A tap on Help always speaks. A message that comes by itself is spoken only the first time. */
function talk(problem, icon = "tick") { const all = problem || tip(), first = !heard.has(all) || !problem; heard.add(all); const parts = all.split(" ").map(x => h("span", { text: x + " " })), step = 300, slow = first && !calm.matches; let t0 = performance.now(), base = 0;
  const show = i => { t0 = performance.now(); base = i; }; if (slow) { parts.forEach(p => p.classList.add("hid")); const run = () => { const n = base + (performance.now() - t0) / step; parts.forEach((p, i) => { if (i <= n) p.classList.remove("hid"); }); if (n < parts.length && parts[0].isConnected) setTimeout(run, 60); }; setTimeout(run, 0); }
  sheet(h("button", { class: "close", type: "button", "aria-label": w("Close"), onclick: closeSheet }, ico("cross", 28)), h("div", "says", pic("pipe", "bob"), h("p", {}, parts)), btn("blue", w("Listen"), "speak", () => speak(all)),
    ...(problem ? [glow(w("OK"), icon, closeSheet)] : [at !== "TRAIN" && line(w("Listen to this page"), "words", () => { closeSheet(); readPage(); }), at !== "HOME" && at !== "WELCOME" && line(w("Home"), "home", () => go("HOME"))]));
  if (first) speak(all, show); }

/* ---------- pages ---------- */
let at = "HOME", group = "five", section = REGISTRATION, pageNo = 0, marks = {}, onNext = [], openYear = 0, map = null, deep = history.state?.padia || 0, leaving = false, stepping = false;
/** How many times "back" can be pressed until the home page comes. */
const levels = () => ({ HOME: 0, WELCOME: 0, FORM: 2, YEARS: 2, SEASONS: 3, REVIEW: 3, PQ: section === FIVE ? 4 : pageNo + 4, CAMERA: pageNo + 5 })[at] ?? 1;
/** The browser gets one entry for each of these steps, always while the farmer taps: browsers skip entries that a page adds by itself, and then "back" would leave the website. */
const fillHistory = () => { while (deep < levels() + 2) history.pushState({ padia: ++deep }, ""); };
/** Opens a page. The back button of the phone and of the browser goes one page back. */
function go(to) { if (gone && to !== "FARMERS") { gone = null; store.clean(); } if (to === "HOME" && update) { at = to; scrollTo(0, 0); return location.reload(); } const moved = to !== at || to === "PQ"; at = to; closeSheet(); hush(); stopGps(); ear?.abort(); looking = false; walking = false; placeChanged = null; camera?.getTracks().forEach(t => t.stop()); camera = null; draw(); if (moved) scrollTo(0, 0);
  if (to === "HOME" || to === "WELCOME") { if (deep > 0) { leaving = true; history.go(-deep); deep = 0; } } else if (!stepping) fillHistory(); }
addEventListener("popstate", () => { const was = deep, home = () => at === "HOME" || at === "WELCOME"; deep = history.state?.padia || 0; if (leaving) { leaving = false; if (!home()) fillHistory(); return; } if (deep > was) return;
  if (sheetOpen) closeSheet(); else if (!home()) { stepping = true; try { goBack(); } finally { stepping = false; } } if (!deep && !home()) fillHistory(); });
function goBack() { if (at === "CAMERA") return go("PQ"); if (at === "FORM") return go("FARMERS"); if (["TRAIN", "PROJ", "ADVISER", "FARMERS"].includes(at)) return go("HOME"); marks = {};
  if (at === "YEARS") openGroup("five"); else if (at === "SEASONS") go("YEARS"); else if (section === FIVE) go(openYear ? "SEASONS" : "YEARS"); else if (at === "PQ" && pageNo > 0) { pageNo--; go("PQ"); } else if (at === "PQ" && full(section, a)) go("REVIEW"); else { const g = groupOf(section); g ? openGroup(g) : go("HOME"); } }
/** Draws the page again, at the same place and with the same field open. */
function redraw() { const y = scrollY, k = document.activeElement?.dataset?.k, s = document.activeElement?.selectionStart; hush(); draw(); scrollTo(0, y); if (k) { const e = [...document.querySelectorAll("[data-k]")].find(e => e.dataset.k === k); e?.focus({ preventScroll: true }); if (s !== undefined && s !== null) e?.setSelectionRange?.(s, s); } }
function draw() { keepOpen(); map?.close(); map = null; onNext = []; document.documentElement.lang = lang; document.documentElement.dir = lang === "ur" ? "rtl" : "ltr"; document.body.className = "at-" + at.toLowerCase();
  if (at === "CAMERA") return app.replaceChildren(cameraPage());
  if (at === "WELCOME") return app.replaceChildren(welcomePage()); if (at === "HOME") app.replaceChildren(homePage()); else app.replaceChildren(side(), h("main", {}, h("div", "page", ({ PROJ: groupPage, ADVISER: adviserPage, FARMERS: farmersPage, FORM: formPage, YEARS: yearsPage, SEASONS: seasonsPage, PQ: questionsPage, REVIEW: reviewPage, TRAIN: trainingPage })[at]())));
  if (isOpen("awd", a)) setTimeout(training, at === "TRAIN" ? 0 : 1200); }

/** What is open stays open when the page is refreshed. It is kept in this tab only, until the tab is closed. Photos for the adviser are not kept, and a question that waits for its answer goes back into the box. */
function keepOpen() { try { sessionStorage.setItem("padia.open", JSON.stringify({ at: at === "CAMERA" ? "PQ" : at, farmer: store.key, group, section: section.id, pageNo, openYear, deep, y: scrollY, seek, faq, asking: asking || (thinking && chat.at(-1)?.q) || "", chat: chat.filter(x => x.a).map(({ pic, ...x }) => ({ ...x, q: x.q || w("Your photo") })) })); } catch {} }
/** After a refresh: the same page of the same farmer, at the same height. What is not there any more opens the home page. */
function reopen() { let was = {}, tries = 20; try { was = JSON.parse(sessionStorage.getItem("padia.open")) || {}; sessionStorage.removeItem("padia.open"); } catch {}
  if (!was.at || was.at === "WELCOME" || (was.farmer && !store.known(was.farmer))) return go("HOME"); if (was.farmer !== store.key) store.open(was.farmer);
  const back = performance.getEntriesByType("navigation")[0]?.type === "back_forward" ? was.deep - deep : 0; stepping = back > 0;   // some browsers load the page again when "back" is pressed after a refresh
  try { section = parts().flatMap(x => x.secs).find(s => s.id === was.section) || REGISTRATION; if (GROUPS[was.group]) group = was.group; if ([1, 2, 3, 4, 5].includes(year(a) - was.openYear)) openYear = was.openYear; pageNo = was.pageNo || 0; Object.assign(seek, was.seek); chat = was.chat || []; asking = was.asking || ""; faq = !!was.faq;
    if (was.at === "REVIEW" || (was.at === "PQ" && section === READ && a("r_day") !== dayNow())) openSection(section); else go(was.at === "SEASONS" && !openYear ? "YEARS" : was.at);
    for (let n = back; n > 0 && at !== "HOME"; n--) goBack(); } catch { chat = []; go("HOME"); } finally { stepping = false; }
  const same = at, down = () => { if (at !== same || back > 0) return; scrollTo(0, was.y || 0); if (scrollY < was.y - 1 && tries-- > 0) setTimeout(down, 100); }; for (const e of ["pointerdown", "wheel"]) addEventListener(e, () => { tries = 0; }, { once: true, passive: true }); down(); }   // the page can still grow a little

/* the language */
const tongue = () => h("button", { class: "pill lang", type: "button", "aria-label": w("Choose your language"), onclick: () => sheet(h("h2", { text: w("Choose your language") }), languages(async c => { closeSheet(); await choose(c); redraw(); })) }, h("span", { text: LANGS.find(l => l[0] === lang)[1] }), h("b", { text: "▾" }));
const languages = f => h("div", { class: "langs", dir: "ltr" }, LANGS.map(([c, n]) => h("button", { class: "btn line" + (c === store.lang ? " has" : ""), type: "button", lang: c, onclick: () => f(c) }, h("span", { text: n }))));
async function choose(c) { store.lang = c; await speakIn(c, lines); document.title = "Padia Farmers"; }
const welcomePage = () => h("div", "welcome", logo(), h("div", "white", h("h1", { text: "भाषा चुनिए" }), words("Choose your language"), languages(async c => { await choose(c); go("HOME"); })));

/* home: the eight parts. KYC, baseline survey and measurement are mother sections: a page with their own parts. */
const GROUPS = { kyc: [PROJECT, FARM], five: BASELINE, measure: [PIPE, READ] };
const homePill = () => h("button", { class: "pill homepill", type: "button", onclick: () => go("HOME") }, ico("home"), h("span", { text: w("Home") }));
const helpPill = () => h("button", { class: "pill", type: "button", onclick: () => talk() }, pic("pipe"), h("span", { text: w("Help") }));
const parts = () => [["reg", "a_t_profile", [REGISTRATION]], ["pre", "a_t_form", [PRE]], ["kyc", "a_flag", GROUPS.kyc, "KYC"], ["five", "a_farm", BASELINE, w("Baseline survey")], ["awd", "a_t_awd", [], w("AWD training")], ["end", "a_hand", [END]], ["adviser", "pipe", [], w("Adviser")], ["measure", "a_t_measure", GROUPS.measure, w("Measurement")]].map(([id, pic, secs, name]) => ({ id, pic, secs, name: name || secs[0].text }));
const partDone = (x, b = a) => x.id !== "adviser" && isOpen(x.id, b) && (x.id === "awd" ? b("awd_seen") !== "" : x.id === "measure" ? full(PIPE, b) : x.secs.every(s => full(s, b)));
/** The pipe is fixed before the harvest, so it comes before the survey at the end of the season. The adviser can be asked at any time. */
const nextPart = () => { const all = parts(); return ["reg", "pre", "kyc", "five", "awd", "measure", "end"].map(id => all.find(x => x.id === id)).find(x => isOpen(x.id, a) && !partDone(x)); };
/** When each part happens: before, during or after the monitoring of the fields. */
const STAGES = { pre: () => w("Pre-monitoring"), mid: () => w("Monitoring"), post: () => w("Post-monitoring") };
const stageOf = id => ({ measure: "mid", adviser: "mid", end: "post" })[id] || "pre";
/** Where a farmer stands. */
const stageNow = b => b("done_end") ? "post" : full(PIPE, b) || readings(b).length ? "mid" : "pre";
/** The parts, and what a tap does. */
function steps() { const all = parts(), next = nextPart();
  return all.map((x, i) => { const open = isOpen(x.id, a), before = { five: 3, awd: 3, end: 4, measure: 3 }[x.id] ?? i;
    const tap = () => !open ? talk(full(PRE, a) && ruledOut(a).length ? [w("Your field cannot join the project now."), ...ruledOut(a), w("If an answer is wrong, open the pre-enrollment and change it.")].join(" ") : say("Please complete step {0} first.", before), "lock") : x.id === "awd" ? go("TRAIN") : x.id === "adviser" ? go("ADVISER") : x.secs.length > 1 ? openGroup(x.id) : openSection(x.secs[0]);
    return { ...x, n: i + 1, state: STAGES[stageOf(x.id)](), ok: partDone(x), off: !open, live: x.id === next?.id, tap }; }); }
const tile = x => h("button", { class: "tile" + (x.ok ? " ok" : "") + (x.off ? " off" : "") + (x.live ? " live" : ""), type: "button", "aria-label": [x.name, x.state, x.ok && x.state !== w("Complete") && w("Complete")].filter(Boolean).join(", "), onclick: x.tap }, pic(x.pic), h("span", "name", h("strong", { text: (x.n ? x.n + ". " : "") + x.name }), h("small", { text: x.state })), ico(x.off ? "lock" : x.ok ? "tick" : "next", 24, x.ok ? 3.4 : 2.4));
const greeting = () => !a("name") ? w("Welcome") : say("Hello {0}", shownName(a("name")));
const farmLine = () => a("farm_id") && h("p", { class: "farmid", "data-own": true, text: w("Farm ID") + ": " + a("farm_id") });
const another = () => store.key !== "" && at !== "FARMERS" && line(w("New registration"), "next", newFarmer);
function homePage() { const l = steps(), next = l.find(x => x.live); return h("div", "home", h("header", "photo", h("div", "tools", logo(), h("i", "gap"), farmersPill(), helpPill(), refreshPill(), tongue()), h("div", "hello", h("h1", { text: greeting() }), farmLine(), next && glow(`${next.n}. ${next.name}`, "next", next.tap))), h("div", "page", h("h1", { class: "small", "data-own": true, text: greeting() }), farmLine(), h("div", "tiles", l.map(tile)), another(), offlineLine())); }
/** On a computer the eight steps stay on the left. */
const side = () => h("aside", {}, h("button", { class: "logobtn", type: "button", "aria-label": w("Home"), onclick: () => go("HOME") }, logo()), a("name") && h("h2", { "data-own": true, text: greeting() }), farmLine(), h("nav", {}, steps().map(x => h("button", { class: "step" + (x.ok ? " ok" : "") + (x.off ? " off" : "") + (here(x) ? " here" : ""), type: "button", "aria-current": here(x) ? "step" : undefined, "aria-label": [x.name, x.state, x.ok && w("Complete")].filter(Boolean).join(", "), onclick: x.tap }, h("b", {}, x.ok ? ico("tick", 16, 3.6) : x.off ? ico("lock", 15) : `${x.n}`), h("span", {}, h("strong", { text: x.name }), h("small", { text: x.state }))))), another());
const here = x => at === "TRAIN" ? x.id === "awd" : at === "ADVISER" ? x.id === "adviser" : at === "FARMERS" || at === "FORM" ? false : at === "PROJ" ? x.id === group : at === "YEARS" || at === "SEASONS" ? x.id === "five" : x.secs.includes(section);

/** The top of a page: back, the title, the language; below it where the farmer is, Home and Help. */
const bar = (title, sub, progress) => h("header", "bar", h("div", "top", h("button", { class: "back", type: "button", "aria-label": w("Back"), onclick: goBack }, ico("back", 26)), h("h1", { text: title }), tongue()), progress !== undefined && h("div", "progress", h("i", { style: `width:${progress * 100}%` })), h("div", "tools", h("div", "sub", sub && words(sub), a("farm_id") && at !== "FARMERS" && at !== "FORM" && (at === "PROJ" || (section !== REGISTRATION && section !== PRE)) && words(a("farm_id"), "id")), homePill(), helpPill()));

/* the mother sections: KYC, baseline survey, measurement */
function openGroup(id) { group = id; go("PROJ"); }
function groupPage() { if (group === "measure") return measurePage(); const all = GROUPS[group], next = all.find(s => isOpen(s.id, a) && !full(s, a)); return [bar(group === "kyc" ? "KYC" : w("Baseline survey")), h("div", "tiles", all.map((s, i) => { const open = isOpen(s.id, a), ok = open && full(s, a), n = open ? missing(s, a) : 0;
  return tile({ pic: (group === "kyc" ? ["a_flag", "a_field"] : ["a_farm", "a_t_form", "a_hand"])[i], name: s.text, ok, off: !open, live: s === next, state: s === PROJECT && ok && a("consent") === "no" ? w("You did not agree") : ok ? w("Complete") : s === FIVE ? say("{0} of {1} complete", [1, 2, 3, 4, 5].filter(y => yearDone(year(a) - y)).length, 5) : s === COMING ? w("You can leave answers empty") : n ? say("{0} questions left", n) : w("Open"), tap: () => open ? openSection(s) : talk(w("Please complete the part above first."), "lock") }); }))]; }
const seasonOf = s => pages(FIVE, a).find(p => p[0].id === "crops_" + s.id)[0], seasonDone = s => a("crops_" + s.id) !== "" && wrong(seasonOf(s), a) === null, yearDone = y => fiveYears(a).filter(s => s.y === y).every(seasonDone);
function yearsPage() { const l = [1, 2, 3, 4, 5].map(n => year(a) - n), next = l.find(y => !yearDone(y)); return [bar(FIVE.text), h("h2", { text: w("Choose a year.") }), h("div", "tiles", l.map(y => tile({ pic: "a_farm", name: `${y}`, state: yearDone(y) ? w("Complete") : say("{0} of {1} complete", fiveYears(a).filter(s => s.y === y && a("crops_" + s.id)).length, 3), ok: yearDone(y), live: y === next, tap: () => { openYear = y; go("SEASONS"); } })))]; }
function seasonsPage() { const l = fiveYears(a).filter(s => s.y === openYear), next = l.find(s => !a("crops_" + s.id)); return [bar(`${openYear}`), h("h2", { text: w("Choose a season.") }), h("div", "tiles", l.map(s => { const q = seasonOf(s); return tile({ pic: { k: "a_rain", r: "a_farm", z: "a_seed" }[s.s], name: s.text, state: a(q.id) ? inWords(q) : s.months, ok: a(q.id) !== "" && wrong(q, a) === null, live: s === next, tap: () => openSeason(s) }); })), !next && glow(w("Go on"), "next", () => go("YEARS"))]; }
function openSeason(s) { marks = {}; section = FIVE; pageNo = pages(FIVE, a).findIndex(p => p[0].id === "crops_" + s.id); go("PQ"); }

/* opening a section */
function openSection(s) { section = s; marks = {}; if (s === READ) startReading(); if (s === FIVE) return go("YEARS"); if (full(s, a)) return go("REVIEW"); pageNo = firstOpen(s, a); go("PQ"); }
/** The season was different from the plan: the planned crops are filled in and can be changed. */
function fromPlan() { const y = endSeason(a).id; if (a("end_" + y)) return; put("end_" + y, grown(a, "crops_" + y).join(",")); put(`end_${y}_other`, a(`crops_${y}_other`)); for (const c of grown(a, "crops_" + y)) for (const k of ["a", "v"]) put(`end_${y}_${k}_${c}`, a(`crops_${y}_${k}_${c}`)); }
const groupOf = s => Object.keys(GROUPS).find(g => GROUPS[g].includes(s));
/** After a part is submitted: the page with the next part. When all parts of a mother section are complete, that is the home page. */
const up = () => { const id = groupOf(section); id && !GROUPS[id].every(s => full(s, a)) ? openGroup(id) : go("HOME"); };

/* the answers in words */
/** A name in the letters of the chosen language. The farmer can correct how the own name is written. */
const shownName = (v, id = "name") => (id === "name" && !written(v, lang) && a("name_" + lang)) || nameIn(v, lang);
const kindName = (c, v) => varieties(c).find(o => o.id === v)?.text || v;
const shownDate = v => { const d = dayOf(v); return d === null ? "" : new Intl.DateTimeFormat(lang === "en" ? "en-GB" : lang + "-IN", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC", numberingSystem: "latn" }).format(d * 864e5); };
function inWords(q) { const v = a(q.id), name = id => id === "other" && a(q.id + "_other") ? a(q.id + "_other") : (q.id === "state" ? places.find(s => s[0] === id)?.[1] : q.opts.find(o => o.id === id)?.text) || id; if (!v) return w("Not answered");
  switch (q.kind) { case "YES": return v === "yes" ? w("Yes") : w("No"); case "PICK": case "LIST": case "MANY": return v.split(",").map(name).join(", "); case "COUNT": return say("{0} acres", v); case "DATE": return shownDate(v); case "AMOUNT": return v + " " + unitOf(q, a).text;
    case "CROPS": return v.split(",").map(c => { const k = a(`${q.id}_v_${c}`), n = a(`${q.id}_a_${c}`); return name(c) + (k && k !== "dk" ? ` (${kindName(c, k)})` : "") + (n ? " " + say("{0} acres", n) : ""); }).join(", ");
    case "FOOD": return v === "none" ? name(v) : v.split(",").map(f => { const kg = foodKg(q.id, f, a); return name(f) + (kg === null ? "" : " " + say("{0} kg per acre", short(kg))); }).join(", ");
    case "PHOTO": case "PLACE": case "PIN": case "WHERE": return w("Saved"); case "SIGN": return w("Signed"); case "MAP": return say("{0} acres", short(acres(flat(spots(v))))); default: return ["name", "resp_name", "landowner_name"].includes(q.id) ? shownName(v, q.id) : q.id === "bank_account" ? "✕✕✕✕ " + v.slice(-4) : v; } }
const answerRow = (k, v) => h("div", "row", words(k), words(v, "b"));
/** What was already answered in another part: only shown. */
function toldRows(q) { let last = ""; return h("div", { class: "rows", "data-own": true }, q.list.map(x => x.kind === "HEAD" ? x.text !== last && head(last = x.text) : !told(x) && a(x.id) && answerRow(x.text, inWords(x)))); }
/** The answers of one section. given: only what is answered. */
function answersOf(s, given) { let last = "", next = null; const rows = []; if (s === REGISTRATION && a("phone")) rows.push(answerRow(w("Mobile number"), a("phone")));
  for (const p of pages(s, a)) for (const q of asked(p, a)) if (q.kind === "HEAD") { if (q.text !== last) { last = q.text; next = head(q.text); if (!given) { rows.push(next); next = null; } } } else if (q.kind === "TOLD") given || rows.push(toldRows(q)); else if (!told(q) && (!given || a(q.id) !== "")) { if (next) rows.push(next); next = null; rows.push(answerRow(q.text, inWords(q))); }
  return rows; }
function reviewPage() { const rows = answersOf(section, false); return [bar(section.text), box("mint", head(w("Complete")), a("farm_id") && section !== REGISTRATION && section !== PRE && words(say("Farm ID: {0}", a("farm_id")), "b"), words(device(w("Your answers are saved on this phone.")))), h("div", "pair", glow(w("Go on"), "next", up), line(w("Change the answers"), "pen", () => { pageNo = 0; go("PQ"); })), h("div", { class: "rows", "data-own": true }, rows)]; }

/* ---------- one page of questions ---------- */
const page = () => { const all = pages(section, a); return all[Math.min(Math.max(pageNo, 0), all.length - 1)]; };
const HALF = ["LIST", "DATE", "TEXT", "PHONE", "NUM"];
function questionsPage() { const all = pages(section, a); pageNo = Math.min(Math.max(pageNo, 0), all.length - 1); const qs = asked(all[pageNo], a), hope = id => a(id) || { consent: "yes", respondent: "farmer" }[id] || "";   // hope: so that the number of pages does not grow on the way
  const choice = qs.filter(q => !told(q)), quick = choice.length === 1 && ["PICK", "YES"].includes(choice[0].kind), shot = choice.length === 1 && choice[0].kind === "PHOTO" && choice[0];   // quick: one tap answers the page
  const last = section === FIVE || pageNo === all.length - 1, ready = shot && shot.must ? a(shot.id) && covered(shot, a) : !quick || a(choice[0].id), two = qs.filter(q => HALF.includes(q.kind)).slice(0, qs.filter(q => HALF.includes(q.kind)).length & ~1);
  return [bar(section.text, section !== FIVE && say("Page {0} of {1}", pageNo + 1, Math.max(all.length, pages(section, hope).length)), section === FIVE ? undefined : (pageNo + .5) / all.length),
    h("div", "qs", qs.map(q => h("section", { class: "q" + (two.includes(q) ? " half" : "") + (q.kind === "HEAD" ? " headq" : "") }, question(q, quick), marks[q.id] && h("p", { class: "bad", role: "alert", text: marks[q.id] })))),
    ready && glow(last ? w("Submit") : w("Next"), last ? "send" : "next", () => forward()),
    section === COMING && pageNo === 0 && comingYear(a).every(s => !a("crops_" + s.id)) && line(w("I do not know yet"), "next", submit)]; }
/** The hint about the fertilisers is about a season that is over. */
const hinted = q => q.kind === "FOOD" && !q.must ? "" : q.hint;
const picture = (q, id) => ({ gender: "a_g_" + id, years: id === "none" ? "a_dunno" : "a_farm", water: "a_" + id, before: "a_" + id, other: "a_" + id, plant: "a_" + id })[q.id];
function question(q, quick) { const v = a(q.id), typed = ["TEXT", "PHONE", "NUM"].includes(q.kind), set = x => { put(q.id, x); redraw(); };
  if (typed) return [(q.id === "r_out" || q.id === "r_in") && pipeFigure(q.id), field(q.text, q.kind === "PHONE" ? "phone" : q.digits ? "digits" : q.kind === "NUM" ? "number" : "text", q.kind === "PHONE" ? 10 : q.max, v, x => put(q.id, x), { key: q.id, caps: q.id === "bank_ifsc" || q.id.endsWith("last4") ? "characters" : "words" }), q.hint && words(q.hint, "hint"),
    q.id === "name" && v && !written(v, lang) && field(w("Your name in this language. Correct it if it is wrong."), "text", 80, shownName(v), x => put("name_" + lang, x), { key: "name_" })];
  const top = [h("h2", { class: ["LIST", "AMOUNT", "DATE", "FOOD", "TOLD"].includes(q.kind) ? "less" : "", text: q.text }), q.kind === "CROPS" && q.on && words(q.on.months, "months"), hinted(q) && words(q.hint)];
  const body = { HEAD: () => 0, TOLD: () => box("mint", toldRows(q)), PIN: () => pipeMap(q, v), FIND: () => pipeMap(q, v), WHERE: () => pipeMap(q, v),
    KNOWN: () => own(box("pale", [[w("Name"), shownName(a("name"))], [w("Mobile number"), a("phone")], [w("Village"), [...new Set([a("village"), a("block"), a("district")].filter(Boolean))].join(", ")], [w("Farm ID"), a("farm_id")]].map(([k, x]) => x && words(`${k}: ${x}`, "b")))),
    COUNT: () => { if (!v) put(q.id, "1"); const show = h("div", "fields"), fill = n => show.replaceChildren(...Array.from({ length: Math.min(9, Math.max(1, Math.ceil(n))) }, () => pic("a_farm"))); fill(num(v) || 1);
      const e = h("input", { type: "text", inputmode: "decimal", maxlength: 6, "aria-label": w("acres"), "data-k": q.id }); e.value = v || "1"; const change = () => { e.value = e.value.replace(",", ".").replace(/[^\d.]/g, ""); put(q.id, e.value); fill(num(e.value) || 1); }; e.oninput = change; const by = n => { e.value = String(Math.max(0, (num(e.value) || 0) + n)); change(); };
      return [show, words(w("acres"), "b"), h("div", "stepper", h("button", { type: "button", class: "btn line", "aria-label": w("Less"), text: "−", onclick: () => by(-.5) }), e, h("button", { type: "button", class: "btn line", "aria-label": w("More"), text: "+", onclick: () => by(.5) }))]; },
    PICK: () => h("div", "opts", q.opts.map(o => option(o.text, v === o.id, false, () => { put(q.id, o.id); quick ? forward() : redraw(); }, picture(q, o.id)))),
    YES: () => h("div", "opts", [["yes", w("Yes")], ["no", w("No")]].map(([id, t]) => option(t, v === id, false, () => { put(q.id, id); quick ? forward() : redraw(); }))),
    MANY: () => { const all = q.opts.map(o => o.id).filter(x => x !== "none").join(","), each = t => option(t, v === all, true, () => set(v === all ? "" : all)); return [q.id === "years" && each(w("All of these years")), h("div", "opts", q.opts.map(o => option(o.text, v.split(",").includes(o.id), true, () => set(toggle(q, v, o.id)), picture(q, o.id)))), q.id === "agree_steps" && each(w("I agree to all points"))]; },
    LIST: () => list(q), CROPS: () => crops(q), FOOD: () => feed(q), PLACE: () => place(v), MAP: () => fieldMap(q, v), AMOUNT: () => yieldBox(q), DATE: () => drop(v && shownDate(v), () => calendar(q), w("Choose the date")),
    NOTE: () => { const t = box("pale", h("div", "", note(q.id).map(x => words(x)))); return [q.id === "pipe_note" && pipeFigure(), line(w("Listen"), "speak", () => readPage(t)), t]; },
    PHOTO: () => photo(q), SIGN: () => sign(q, v) }[q.kind]();
  return [...top, body, q.kind === "LIST" && v === "other" && field(w("Write the name"), "text", 60, a(q.id + "_other"), x => put(q.id + "_other", x), { key: q.id + "_other", caps: "sentences" })]; }

/** The yield, its unit, and at once the total of this crop. */
function yieldBox(q) { const total = words("", "good"), u = unitOf(q, a), count = () => { const n = num(a(q.id)), land = num(a(q.land)); total.textContent = n === null || land === null ? "" : say("From {0} acres: {1} quintal", short(land), short(n * land * u.k)); }; count();
  const f = field(q.text, "number", 7, a(q.id), x => { put(q.id, x); count(); }, { key: q.id }); f.firstChild.classList.add("away");
  return [h("div", "amount", f, drop(u.text, () => sheet(h("h2", { text: w("Choose") }), q.units.map(x => option(x.text, x === u, false, () => { closeSheet(); put(q.id + "_unit", x.id); redraw(); }))))), total]; }

/** The crops of one season: each crop has a card with its acres and its variety. */
function crops(q) { const v = a(q.id), s = q.on, prev = `crops_${s.y + 1}_${s.s}`, now = v.split(",").filter(Boolean), alone = now.includes("fallow") || now.includes("dk"), left = q.opts.filter(o => !now.includes(o.id) && (!now.length || !["fallow", "dk"].includes(o.id)));
  return [section === FIVE && !v && a(prev) && line(say("Same as {0}", When(s.y + 1, s.s)), "undo", () => { put(q.id, a(prev)); put(q.id + "_other", a(prev + "_other")); for (const c of grown(a, prev)) for (const k of ["a", "v"]) put(`${q.id}_${k}_${c}`, a(`${prev}_${k}_${c}`)); redraw(); }),
    now.map(c => { const o = q.opts.find(o => o.id === c); if (!o) return 0; const k = a(`${q.id}_v_${c}`);
      return box("mint", h("div", "cardtop", h("h3", { text: o.text }), h("button", { type: "button", class: "x", "aria-label": say("Remove {0}", o), onclick: () => { put(q.id, now.filter(x => x !== c).join(",")); put(`${q.id}_a_${c}`, ""); put(`${q.id}_v_${c}`, ""); redraw(); } }, ico("cross", 24))),
        c !== "fallow" && c !== "dk" && h("div", "two", c === "other" && field(w("Write the name"), "text", 40, a(q.id + "_other"), x => put(q.id + "_other", x), { key: q.id + "_other" }), field(w("How many acres?"), "number", 7, a(`${q.id}_a_${c}`), x => put(`${q.id}_a_${c}`, x), { key: `${q.id}_a_${c}` }),
          h("div", "field", h("span", { text: w("Which variety?") }), drop(k && kindName(c, k), () => chooser(w("Which variety?"), varieties(c).map(o => [o.id, o.text]), k, true, x => { put(`${q.id}_v_${c}`, x); redraw(); }))))); }),
    !alone && left.length > 0 && drop("", () => chooser(w("Choose the crop"), left.map(o => [o.id, o.text]), "", false, x => { put(q.id, toggle(q, v, x)); redraw(); }), now.length ? w("Add another crop") : w("Choose the crop"))]; }
/** A list to choose from. own: at the end the farmer can write a name that is not in the list. */
function chooser(title, l, now, own, set) { const lower = t => t.toLocaleLowerCase(), out = h("div", "opts list"), show = t => out.replaceChildren(...l.filter(([id, n]) => !t || lower(n).includes(lower(t)) || lower(id).includes(lower(t))).slice(0, 60).map(([id, n]) => option(n, id === now, false, () => { closeSheet(); set(id); }))); show("");
  const search = l.length > 16 && field(w("Search"), "text", 30, "", show);
  const b = sheet(h("h2", { text: title }), search, out, own && option(w("Other: write the name"), now !== "" && !l.some(x => x[0] === now), false, () => { let t = ""; const ok = () => { if (t) { closeSheet(); set(t); } }, f = field(w("Write the name"), "text", 60, "", x => { t = x; }, { enter: ok }); b.replaceChildren(h("h2", { text: title }), f, glow(w("OK"), "tick", ok)); f.lastChild.focus(); }));
  if (search && matchMedia("(pointer: fine)").matches) search.lastChild.focus(); }

/** The fertilisers of one crop. For each: how many bags, how heavy is one bag, and at once the total in kg. */
function feed(q) { const v = a(q.id), land = num(a(q.land)); return q.opts.map(o => { const on = v.split(",").includes(o.id), key = k => `${q.id}_${k}_${o.id}`; const top = option(o.text, on, true, () => { put(q.id, toggle(q, v, o.id)); const f = food(o.id); if (f && !on && !a(key("kg"))) put(key("kg"), f.pack); redraw(); }); if (!on || o.id === "none") return top;
  const total = words("", "good"), count = () => { const kg = foodKg(q.id, o.id, a); total.textContent = kg === null ? "" : say("Total: {0} kg for one acre", short(kg)) + (land === null ? "" : "\n" + say("For {0} acres: {1} kg", short(land), short(kg * land))); }; count(); const f = (t, k) => field(t, "number", 5, a(key(k)), x => { put(key(k), x); count(); }, { key: key(k) });
  return [top, box("mint", h("div", "two", f(w("How many bags for one acre?"), "n"), f(w("How many kg is one bag?"), "kg")), total)]; }); }

/** A calendar that opens at the usual time of the season. */
function calendar(q) { const v = a(q.id), had = v && v.split("-").map(Number); let [y, m] = had || (q.id.endsWith("_sown") && q.on.s === "k" ? [q.on.y, 5] : q.on.opens(q.id.endsWith("_cut"), q.id.endsWith("_flower"))); const loc = lang === "en" ? "en-GB" : lang + "-IN", b = sheet(), iso = d => `${y}-${String(m).padStart(2, "0")}-${String(d).padStart(2, "0")}`, name = (o, d) => new Intl.DateTimeFormat(loc, { ...o, timeZone: "UTC", numberingSystem: "latn" }).format(d);
  const step = n => { m += n; if (m < 1) { m = 12; y--; } if (m > 12) { m = 1; y++; } show(); };
  const show = () => { const first = (new Date(Date.UTC(y, m - 1, 1)).getUTCDay() + 6) % 7, days = new Date(Date.UTC(y, m, 0)).getUTCDate();
    b.replaceChildren(h("h2", { text: q.text }), h("div", "month", h("button", { type: "button", class: "back", "aria-label": w("Back"), onclick: () => step(-1) }, ico("back", 26)), h("strong", { text: name({ month: "long", year: "numeric" }, Date.UTC(y, m - 1, 1)) }), h("button", { type: "button", class: "back turn", "aria-label": w("Next"), onclick: () => step(1) }, ico("back", 26))),
      h("div", "days", Array.from({ length: 7 }, (_, i) => h("small", { text: name({ weekday: "short" }, Date.UTC(2024, 0, 1 + i)) })), Array.from({ length: first }, () => h("i")), Array.from({ length: days }, (_, i) => h("button", { type: "button", class: iso(i + 1) === v ? "on" : "", text: `${i + 1}`, onclick: () => { closeSheet(); put(q.id, iso(i + 1)); redraw(); } })))); }; show(); }

/* ---------- places ---------- */
const kept = new Map();
/** The lines of one file of the website. What was read once stays in memory. */
const lines = name => { const f = /^(\w\w)$/.test(name) ? `lang/${name}.txt` : name.startsWith("adviser/") ? name + ".txt" : `villages/${name}.txt`; if (!kept.has(f)) kept.set(f, fetch(f).then(r => { if (!r.ok) throw Error(f); return r.text(); }).then(t => t.split(/\r?\n/).filter(x => x.trim())).catch(e => { kept.delete(f); throw e; })); return kept.get(f); };
let places = [];   // [id, name, [districts]] of every state
const blocks = async () => blocksIn(await lines(a("state")), a("district")).blocks;
async function choices(q) { switch (q.id) { case "state": return places.map(s => [s[0], w(s[1])]); case "district": return (places.find(s => s[0] === a("state"))?.[2] || []).map(d => [d, d]);
  case "block": return [...new Set((await blocks()).map(b => b.name).filter(Boolean))].map(x => [x, x]);
  case "village": { const l = await blocks(), own = l.filter(b => b.name === a("block")); return [...new Set((own.length ? own : l).flatMap(b => b.villages))].sort().map(x => [x, x]); }
  default: return q.opts.map(o => [o.id, o.text]); } }
function list(q) { const v = a(q.id), own = q.id === "block" || q.id === "village", below = { state: ["district", "block", "village"], district: ["block", "village"], block: ["village"] }[q.id] || [];
  return h("div", { "data-own": true }, drop(v && (q.id === "state" ? places.find(s => s[0] === v)?.[1] || v : q.opts.find(o => o.id === v)?.text || v), async () => { if ((q.id === "district" || own) && !a("state")) return talk(w("Choose the state first.")); if (own && !a("district")) return talk(w("Choose the district first."));
    const l = await choices(q).catch(() => []);
    chooser(q.text, l, v, own, async id => { if (id !== v) { put(q.id, id); below.forEach(k => put(k, "")); if (q.id === "village" && !a("block")) put("block", (await blocks().catch(() => [])).find(b => b.villages.includes(id))?.name); } redraw(); }); })); }

/* ---------- where the farmer is ---------- */
let here1 = null, watch = null, placeChanged = null, looking = false, notFound = false, tried = false, walking = false, villages = [], nearOf = "";
const near = most => here1 && here1.acc <= most && Date.now() - here1.t < 600000 ? here1 : null;
function stopGps() { if (watch !== null) navigator.geolocation.clearWatch(watch); watch = null; }
/** Starts the location. failed(true): it is not allowed. median: the app made with Median asks to switch the location on. */
function startGps(failed) { stopGps(); try { window.median?.android?.geoLocation?.promptLocationServices?.(); } catch {} if (!navigator.geolocation) return setTimeout(() => failed(false)); watch = navigator.geolocation.watchPosition(p => { here1 = { lat: p.coords.latitude, lon: p.coords.longitude, acc: p.coords.accuracy, t: Date.now() }; placeChanged?.(); }, e => { if (e.code !== 3) failed(e.code === 1); }, { enableHighAccuracy: true, maximumAge: 0, timeout: 40000 }); }
function notAllowed(again) { sheet(box("gold", head(w("Location is not allowed")), words(w("The app needs it to save the place of your field."))), line(w("Allow location"), "loop", () => { closeSheet(); again(); })); }
let search = 0;
function find() { const mine = ++search, late = (ms, f) => setTimeout(() => { if (mine === search && looking) f(); }, ms), none = () => { const p = near(Infinity); if (p) return found(p); stopGps(); looking = false; notFound = true; if (at === "PQ") redraw(); }; here1 = null; looking = true; notFound = false; redraw();
  placeChanged = () => { const p = near(30); if (p) found(p); }; startGps(denied => { if (mine !== search || !looking) return; denied ? (stopGps(), looking = false, notFound = true, redraw(), notAllowed(find)) : none(); });
  late(4000, () => { const p = near(200); if (p) found(p); }); late(8000, () => { const p = near(3000); if (p) found(p); }); late(navigator.onLine ? 25000 : 70000, none); }   // without internet the phone needs longer to find its place
/** acc: how exact the place is, in metres. A computer without GPS can be wrong by kilometres: then nothing is filled in until the farmer taps the right place on the map. */
async function found(p) { looking = false; if (navigator.onLine) warm(p.lat, p.lon); placeChanged = null; stopGps(); put("spot", `${p.lat.toFixed(6)} ${p.lon.toFixed(6)}`); put("spot_acc", Math.round(p.acc)); redraw(); if (p.acc > 3000) return; const phone = store.key, spot = a("spot"), s = await spotAt(p.lat, p.lon, lines).catch(() => null); if (!s || phone !== store.key || spot !== a("spot")) return; for (const k of ["state", "district", "block", "village"]) put(k, s[k]); if (at === "PQ" && !sheetOpen) redraw(); }
/** The nearest villages, from the lists of the website. */
async function lookAround(spot) { nearOf = spot; villages = []; const [lat, lon] = spot.split(" ").map(Number), l = await around(lat, lon, lines).catch(() => []); if (nearOf === spot) { villages = l; if (at === "PQ" && section === REGISTRATION && !sheetOpen && l.length) redraw(); } }
function place(v) { if (!v && !tried && !a("state")) { tried = true; setTimeout(() => { if (at === "PQ") find(); }); }   // the first time the page opens, the location is asked at once
  const now = a("spot"); if (now && !looking && nearOf !== now) lookAround(now);
  return [looking ? box("gold", h("h3", { text: w("Finding your place…") }), words(w("Stand under the open sky."))) : v && num(a("spot_acc")) > 300 ? box("gold", h("h3", { text: w("This place is only approximate. Tap your right place on the map.") })) : v ? box("mint", h("h3", { text: w("Your place is saved.") }), words(w("Please check the answers below. You can change them."))) : notFound && box("gold", h("h3", { text: w("Your place was not found. Fill in the answers below.") })),
    !looking && line(v ? w("Find my place again") : w("Use my location"), "loop", find),
    now && !looking && placeMap(now),
    now && !looking && villages.length > 0 && !(num(a("spot_acc")) > 3000) && [h("h2", { class: "less", text: w("Which of these is your village?") }), h("div", { class: "opts", "data-own": true }, villages.map(s => option(s.city ? say("{0} (city)", s.village) : `${s.village}, ${say("{0} km", s.km.toFixed(1))}`, a("village") === s.village && a("district") === s.district, false, () => { for (const k of ["state", "district", "block", "village"]) put(k, s[k]); redraw(); }))), words(w("If it is not here, choose it below."))]]; }

/** The own place on the map. A tap on the map corrects it. */
function placeMap(now) { const p = now.split(" ").map(Number), rough = num(a("spot_acc")) > 300, m = map = new FieldMap([], p, () => {}); m.frozen = m.closed = true; m.me = p; m.zoom = rough ? 13.5 : 16; m.draw(); m.pinned = ([lat, lon]) => found({ lat, lon, acc: 1 });
  return [h("div", "mapbox", m.view, zoomer(m)), !rough && words(w("If the point on the map is wrong, tap your right place."))]; }
const zoomer = m => { const by = (t, n, label) => h("button", { type: "button", class: "btn line", "aria-label": label, text: t, onclick: () => m.closer(n) }); return h("div", "zoom", by("+", 1, w("Closer")), by("−", -1, w("Farther"))); };

/* ---------- the field: marked on the satellite map, or walked around ---------- */
function fieldMap(q, v) { const spot = a("spot") ? a("spot").split(" ").map(Number) : null, size = h("h2", "size"), tools = h("div", "maptools"); let walk = false, lock = null;
  const save = () => put(q.id, m.corners.map(p => p.map(x => x.toFixed(6)).join(" ")).join(";")), write = () => { size.textContent = walk ? w("Walk along the edge of the field, once around.") : m.corners.length < 3 ? w("Tap each corner of your field on the map.") : say("Your field: {0} acres", short(acres(flat(m.corners)))); };
  const m = map = new FieldMap(spots(v), spot, () => { save(); write(); }), sorry = again => denied => denied ? notAllowed(again) : brief(w("Your place was not found. Fill in the answers below.").split(/[.।۔]/)[0] + ".");
  const stopWalk = () => { walk = walking = m.frozen = false; lock?.release?.(); placeChanged = null; stopGps(); save(); show(); m.draw(); };
  const startWalk = () => { m.corners.length = 0; walk = walking = m.frozen = true; let last = null, first = null, way = 0; navigator.wakeLock?.request("screen").then(l => { lock = l; if (!walk) l.release(); }).catch(() => {}); m.draw(); show();
    placeChanged = () => { const l = here1; if (l.acc > 25) return; const p = [l.lat, l.lon], d = last ? metres(last.p, p) : 0; if (last && d > 10 + 8 * Math.max((l.t - last.t) / 1000, 1)) return; m.me = p; if (!last) m.goTo(p); m.draw(); if (last && d < 3) return; way += d; last = { p, t: l.t }; first ||= p;   // GPS sometimes jumps: nobody walks that fast
      if (way > 40 && metres(first, p) < 8) { stopWalk(); talk(w("You are back at the start. Your field is marked.")); } else { m.corners.push(p); m.draw(); } };
    startGps(d => { stopWalk(); sorry(startWalk)(d); }); };
  const showMe = () => { const f = () => { const p = near(3000); if (p) { m.me = [p.lat, p.lon]; m.goTo(m.me); if (p.acc <= 60) placeChanged = null; } }; placeChanged = f; startGps(sorry(showMe)); f(); };
  const show = () => { write(); tools.replaceChildren(...(walk ? [line(w("I have walked around the field"), "tick", stopWalk)] : [h("div", "pair", line(w("Undo"), null, () => { m.corners.pop(); m.draw(); save(); write(); }), line(w("Clear"), null, () => { m.corners.length = 0; m.draw(); save(); write(); })), line(w("Show where I am"), "loop", showMe), line(w("Walk around the field instead"), "walk", startWalk)])); };
  show(); const by = (t, n, label) => h("button", { type: "button", class: "btn line", "aria-label": label, text: t, onclick: () => m.closer(n) }); return [!navigator.onLine && box("gold", words(w("There is no internet, so the map pictures can be missing. Walk around your field to mark it."))), size, h("div", "mapbox", m.view, h("div", "zoom", by("+", 1, w("Closer")), by("−", -1, w("Farther")))), tools]; }

/* ---------- the AWD pipe: where it stands, and its readings ---------- */
/** The pipe in the soil, with its sizes. show: r_out = the part above the ground is asked, r_in = the water inside is asked. */
function pipeFigure(show) { const b = h("div", "figure"), dim = (x, y1, y2, t, on) => `<g stroke="${on ? "#ffe9a8" : "#17231d"}" stroke-width="${on ? 3.5 : 2}" fill="none"><path d="M${x - 6} ${y1}h12M${x - 6} ${y2}h12M${x} ${y1}V${y2}"/></g><text x="${x + (x < 150 ? -12 : 12)}" y="${(y1 + y2) / 2 + 6}" text-anchor="${x < 150 ? "end" : "start"}" fill="${on ? "#e2571c" : "#17231d"}" font-size="${on ? 24 : 16}" font-weight="700" ${on ? 'stroke="#fff" stroke-width="5" stroke-linejoin="round" paint-order="stroke"' : ""}>${t}</text>`;
  const holes = Array.from({ length: 15 }, (_, i) => `<circle cx="${135 + i % 3 * 15}" cy="${138 + Math.floor(i / 3) * 19}" r="3.200"/>`).join(""), water = show === "r_in" ? 158 : 0;
  b.innerHTML = `<svg viewBox="0 0 300 244" aria-hidden="true"><path fill="#cfe8d8" d="M0 0h300v124H0z"/><path fill="#a97b50" d="M0 124h300v120H0z"/><path fill="#8d643e" d="M0 124h300v7H0z"/><g fill="none" stroke="#3a8a4d" stroke-width="4" stroke-linecap="round"><path d="M28 124q-3-40-14-58M28 124q0-46 6-72M28 124q5-34 18-48M262 124q-3-40-14-58M262 124q0-46 6-72M262 124q5-34 18-48"/></g><path fill="#fff" stroke="#17231d" stroke-width="2.500" d="M122 24h56v200h-56z"/>${water ? `<path fill="#6db7dc" d="M123.500 ${water}h53V222.500h-53z"/>` : ""}<g fill="#17231d">${holes}</g>${show === "r_in" ? `<path fill="#ffe9a8" stroke="#17231d" stroke-width="1.500" d="M143 8h14v214h-14z"/><path stroke="#17231d" stroke-width="1.500" d="${Array.from({ length: 20 }, (_, i) => `M143 ${212 - i * 10}h${i % 5 === 4 ? 10 : 6}`).join("")}"/>` : ""}${show === "r_in" ? dim(212, water, 222, "? cm", true) : show === "r_out" ? dim(212, 24, 124, "? cm", true) : dim(212, 24, 124, "15 cm") + dim(212, 124, 224, "15 cm") + dim(88, 24, 224, "30 cm")}</svg>`; return b; }
/** The map with the finished field, the pipe and the farmer. PIN: the pipe is marked. FIND: only shown. WHERE: the place of a reading is filled in by itself, the farmer does not choose it. */
function pipeMap(q, v) { const field = spots(a("map")), pipe = spots(q.kind === "PIN" ? v : a("pipe"))[0] || null, home = spots(a("spot"))[0] || null, far = words("", "good"), tools = h("div", "maptools one"); let wait = null, best = Infinity, failed = false;
  const m = map = new FieldMap(field, pipe || home, () => {}); m.frozen = m.closed = true; m.pipe = pipe; if (q.kind === "WHERE") m.me = spots(v)[0] || null; m.draw();
  const alive = () => map === m, way = () => { const p = near(3000); far.textContent = q.kind === "PIN" ? (a(q.id) ? w("The place of the pipe is marked.") : "") : p && m.pipe ? say("You are {0} m away from the pipe.", Math.round(metres(m.pipe, [p.lat, p.lon]))) : ""; };
  const keep = p => { put(q.id, p.map(x => x.toFixed(6)).join(" ")); marks = {}; if (q.kind === "PIN") m.pipe = p; else m.me = p; m.draw(); show(); };
  if (q.kind === "PIN") m.pinned = keep;
  const end = p => { clearTimeout(wait.late); clearTimeout(wait.none); wait = null; if (p) { m.goTo([p.lat, p.lon]); keep([p.lat, p.lon]); } else { show(); brief(w("Your place was not found. Fill in the answers below.").split(/[.।۔]/)[0] + "."); } };
  const watchMe = () => { placeChanged = () => { if (!alive()) return; m.me = [here1.lat, here1.lon]; if (q.kind === "WHERE" && here1.acc < best - 1) { if (best === Infinity) m.goTo(m.me); best = here1.acc; put("r_acc", Math.round(best)); failed = false; keep(m.me); } else m.draw(); way(); if (wait && here1.acc <= 20) end(here1); }; };
  const start = asked => { watchMe(); startGps(denied => { if (!alive()) return; if (wait) { clearTimeout(wait.late); clearTimeout(wait.none); wait = null; show(); } if (q.kind === "WHERE" && best === Infinity) { failed = true; show(); if (denied) notAllowed(() => { failed = false; show(); start(false); }); return; } if (asked) denied ? notAllowed(take) : brief(w("Your place was not found. Fill in the answers below.").split(/[.।۔]/)[0] + "."); }); };
  /** A good place at once; after 6 seconds a place that is good enough. */
  const take = () => { if (wait) return; wait = { late: setTimeout(() => { const p = near(100); if (alive() && wait && p) end(p); }, 6000), none: setTimeout(() => { if (alive() && wait) end(near(DEMO ? 100000 : 200)); }, 25000) }; show(); const p = near(20); p && Date.now() - p.t < 15000 ? end(p) : start(true); };
  const show = () => { way(); tools.replaceChildren(...(q.kind === "FIND" ? [] : q.kind === "WHERE" ? [a(q.id) ? box("mint", h("h3", { text: w("Your place is saved.") }), h("p", { "data-own": true, text: a(q.id).replace(" ", ", ") }), a("r_acc") && words(say("Accurate to {0} m", a("r_acc")))) : failed ? line(w("Use my location"), "loop", () => { failed = false; show(); start(false); }) : box("gold", h("h3", { text: w("Finding your place…") }), words(w("Stand under the open sky.")))] : [wait ? box("gold", h("h3", { text: w("Finding your place…") }), words(w("Stand under the open sky."))) : (a(q.id) ? line : btn.bind(null, "blue"))(w("The pipe is here, where I stand"), "pin", take)])); };
  show(); setTimeout(() => { if (alive()) start(false); }); const by = (t, n, label) => h("button", { type: "button", class: "btn line", "aria-label": label, text: t, onclick: () => m.closer(n) });
  return [q.kind === "FIND" && a("farm_id") && box("pale", words(w("Farm ID"), "less"), h("p", { class: "b", "data-own": true, text: a("farm_id") }), a("village") && h("p", { "data-own": true, text: w("Village") + ": " + a("village") })), field.length < 3 && box("gold", words(w("Your field is not marked on the map yet."))),
    h("div", "mapbox", m.view, h("div", "zoom", by("+", 1, w("Closer")), by("−", -1, w("Farther")))), h("div", "legend", [["f", "Your field"], ["p", "Your pipe"], ["m", "Your place"]].map(([c, t]) => h("span", {}, h("i", { class: c, "aria-hidden": true }), w(t)))), far, tools]; }

const dayNow = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`; };
const DRAFT = ["r_day", "r_start", "r_mud", "r_out", "r_in", "r_photo", "r_around", "r_note", "r_gps", "r_acc"];
const clearReading = () => DRAFT.forEach(k => { put(k, ""); put(k + "_ok", ""); put(k + "_cover", ""); });
/** A reading that was started on another day is not continued. */
function startReading() { if (a("r_day") !== dayNow()) { photos.drop(a("r_photo")); photos.drop(a("r_around")); clearReading(); put("r_day", dayNow()); put("r_start", new Date().toISOString()); } }
function keepReading() { const out = num(a("r_out")), inner = num(a("r_in")), r = { at: new Date().toISOString(), start: a("r_start"), farm: a("farm_id"), out, in: inner, level: waterLevel(out, inner), photo: a("r_photo"), around: a("r_around"), gps: a("r_gps"), acc: num(a("r_acc")), note: a("r_note"), pipe: a("pipe") }; put("readings", JSON.stringify([r, ...readings(a)])); clearReading(); openGroup("measure");
  sheet(h("h2", { text: w("Your reading is saved.") }), box(advice(r) === w("It is time to give water.") ? "gold" : "mint", h("h3", { text: levelText(r) }), words(advice(r))), btn("blue", w("Listen"), "speak", () => speak(levelText(r) + " " + advice(r))), glow(w("OK"), "tick", closeSheet)); }
/** The measurement: first the pipe is fixed, then readings can be taken again and again. */
function measurePage() { const fixed = full(PIPE, a), open = isOpen("read", a), all = readings(a), when = t => new Intl.DateTimeFormat(lang === "en" ? "en-GB" : lang + "-IN", { day: "numeric", month: "long", year: "numeric", hour: "numeric", minute: "2-digit", numberingSystem: "latn" }).format(new Date(t));
  return [bar(w("Measurement")), h("div", "tiles", tile({ n: 1, pic: "pipe", name: PIPE.text, ok: fixed, live: !fixed, state: fixed ? w("Complete") : a("pipe_steps") ? w("Continue") : w("Start here"), tap: () => openSection(PIPE) }),
    tile({ n: 2, pic: "a_t_measure", name: READ.text, off: !open, live: fixed, state: !open ? w("First fix the pipe") : a("r_mud") && a("r_day") === dayNow() ? w("Continue") : w("Open"), tap: () => open ? openSection(READ) : talk(w("First fix the AWD pipe in the field. Then you can take readings."), "lock") })),
    all.length > 0 && [h("h2", { class: "past", text: w("Your readings") }), all.map(r => { const e = h("div", "reading", h("div", {}, words(when(r.at), "less"), h("h3", { text: levelText(r) }), words(say("Outside: {0} cm. Water inside: {1} cm.", short(r.out), short(r.in))), r.note && h("p", { "data-own": true, text: r.note }))); image(r.photo, b => { const i = shown(b); i.className = "small"; e.append(i); }); return e; })]]; }

/* ---------- the enrolled farmers: every form filled on this device. One tap opens, changes or removes a form ---------- */
let gone = null, seek = { text: "", stage: "", village: "", sort: "new" };
const farmersPill = () => h("button", { class: "pill farmers", type: "button", onclick: () => go("FARMERS") }, ico("demo"), h("span", { text: w("Farmers") }));
/** The name on a form: in the letters of the chosen language. */
const formName = (k, o) => o.name ? (!written(o.name, lang) && o["name_" + lang]) || nameIn(o.name, lang) : /^\d+$/.test(k) ? k : w("No name");
function openForm(k, to) { if (store.key !== k) { store.open(k); tried = true; chat = []; } go(to); }
function newFarmer() { store.leave(); tried = false; chat = []; shot = null; openSection(REGISTRATION); }
function dropForm(k) { const name = formName(k, store.peek(k)); gone = { ...store.drop(k), name }; chat = []; shot = null; at === "FARMERS" ? redraw() : go("FARMERS"); }
/** The list: search, the three stages as tabs, the village and the order as lists to choose from. */
function farmersPage() { const all = store.forms().map((k, i) => { const o = store.peek(k); return { k, i, name: formName(k, o), own: o.name || "", phone: /^\d+$/.test(k) ? k : "", village: o.village || o.district || "", id: o.farm_id || "", stage: stageNow(id => o[id] || "") }; });
  const round = (icon, t, f) => h("button", { class: "x", type: "button", "aria-label": t, title: t, onclick: f }, ico(icon, 24)), low = t => t.toLocaleLowerCase(), villages = [...new Set(all.map(x => x.village).filter(Boolean))].sort(); if (!villages.includes(seek.village)) seek.village = "";
  const SORT = [["new", w("Newest first")], ["old", w("Oldest first")], ["az", w("Name: A to Z")], ["za", w("Name: Z to A")]], order = { new: (x, y) => x.i - y.i, old: (x, y) => y.i - x.i, az: (x, y) => x.name.localeCompare(y.name, lang), za: (x, y) => y.name.localeCompare(x.name, lang) }, out = h("div", "tiles"), tabs = h("div", { class: "tabs", role: "group" });
  const show = () => { const base = all.filter(x => (!seek.village || x.village === seek.village) && low([x.name, x.own, x.phone, x.village, x.id].join(" ")).includes(low(seek.text))), l = base.filter(x => !seek.stage || x.stage === seek.stage).sort(order[seek.sort]);
    tabs.replaceChildren(...[["", w("All")], ...Object.entries(STAGES).map(([id, f]) => [id, f()])].map(([id, t]) => h("button", { class: "tab" + (seek.stage === id ? " on" : ""), type: "button", "aria-pressed": seek.stage === id ? "true" : "false", onclick: () => { seek.stage = id; show(); } }, t + " ", h("b", { text: base.filter(x => !id || x.stage === id).length }))));
    out.replaceChildren(...(l.length ? l.map(x => h("div", { class: "formrow", "data-own": true }, tile({ pic: "a_t_profile", name: x.name, state: [[x.phone, x.village].filter(Boolean).join(" · "), STAGES[x.stage]()].filter(Boolean).join("\n"), live: x.k === store.key, tap: () => openForm(x.k, "FORM") }), round("pen", w("Change the answers") + ": " + x.name, () => openForm(x.k, "HOME")), round("cross", say("Remove {0}", x.name), () => dropForm(x.k)))) : [words(all.length ? w("No farmer was found.") : w("No farmers yet."))])); }; show();
  const pick = (now, title, l, id, set) => drop(now, () => chooser(title, l, id, false, x => { set(x); redraw(); }));
  return [bar(w("Farmers")), gone && h("div", { class: "box gold gone", role: "status" }, words(say("Removed: {0}", gone.name), "b"), line(w("Bring it back"), "undo", () => { store.undo(gone); gone = null; redraw(); })),
    h("div", "finder", field(w("Search"), "text", 40, seek.text, x => { seek.text = x; show(); }, { key: "find" }), pick(seek.village || w("All villages"), w("Village"), [["", w("All villages")], ...villages.map(v => [v, v])], seek.village, x => { seek.village = x; }), pick(SORT.find(x => x[0] === seek.sort)[1], w("Choose"), SORT, seek.sort, x => { seek.sort = x; })), tabs, out]; }
/** One form: every answer of all parts. The pen of a part opens its questions. */
function formPage() { const change = s => { marks = {}; section = s; if (s === FIVE) return go("YEARS"); pageNo = 0; go("PQ"); };
  return [bar(formName(store.key, store.all)), a("farm_id") && box("mint", words(say("Farm ID: {0}", a("farm_id")), "b")), h("div", "pair", glow(w("Continue"), "next", () => go("HOME")), line(w("Remove"), "cross", () => dropForm(store.key))),
    parts().flatMap(x => x.secs).filter(s => s !== READ).map(s => { const rows = answersOf(s, true); return rows.length > 0 && h("section", "part", h("div", "cardtop", h("h2", { text: s.text }), h("button", { class: "x", type: "button", "aria-label": w("Change the answers") + ": " + s.text, title: w("Change the answers"), onclick: () => change(s) }, ico("pen", 24))), h("div", { class: "rows", "data-own": true }, rows)); }),
    readings(a).length > 0 && h("section", "part", h("div", "cardtop", h("h2", { text: w("Your readings") }), h("button", { class: "x", type: "button", "aria-label": w("Open") + ": " + w("Your readings"), onclick: () => openGroup("measure") }, ico("next", 24))), h("div", { class: "rows", "data-own": true }, readings(a).map(r => answerRow(r.at.slice(0, 10).split("-").reverse().join("."), levelText(r)))))]; }

/* ---------- the adviser: answers questions about paddy and AWD, and about the farmer's own answers ---------- */
let words1 = null;
/** The answered questions of these sections, each with its answer in words. */
const answered = (...l) => l.flatMap(s => pages(s, a).flatMap(p => { let of = ""; return asked(p, a).flatMap(q => { if (q.kind === "HEAD") of = q.text + ": "; return told(q) || !a(q.id) ? [] : [{ id: q.id, text: of + q.text, a: ["project_land", "parcel_acres"].includes(q.id) ? say("{0} acres", a(q.id)) : inWords(q) }]; }); }));
/** What the farmer has told about this subject: lines, or null when the question is about something else. */
function fromAnswers(text) { if (!words1) return null; const what = asksAbout(text, words1); if (!what) return null; const all = answered(REGISTRATION, PRE, PROJECT, FARM, FIVE, LAST, COMING, END, PIPE), row = (k, v) => v ? [`${k.replace(/[?？؟]\s*$/, "")}: ${v}`] : [], of = f => all.filter(x => f(x.id)).flatMap(x => row(x.text, x.a)), ids = (...l) => l.flatMap(id => of(x => x === id));
  const phone = () => row(w("Mobile number"), a("phone")), place = () => row(w("Village"), [...new Set([a("village"), a("block"), a("district"), a("state") && w(places.find(s => s[0] === a("state"))?.[1] || a("state"))].filter(Boolean))].join(", ")), id = () => row(w("Farm ID"), a("farm_id")), name = () => row(w("Name"), a("name") && shownName(a("name"))), n = nextPart();
  const map = () => spots(a("map")).length > 2 ? [say("Your field: {0} acres", short(acres(flat(spots(a("map"))))))] : [], last = readings(a)[0], done = steps().filter(x => x.ok).map(x => x.name), step = () => [...row(w("Complete"), done.join(", ")), ...(n ? [say("Your next step is: {0}.", n.name)] : [])], reading = () => last ? [say("Readings: {0}", readings(a).length), levelText(last), say("Outside: {0} cm. Water inside: {1} cm.", short(last.out), short(last.in)), advice(last)] : [];
  const l = { about: () => [...name(), ...phone(), ...place(), ...id(), ...ids("gender", "age", "acres", "project_land", "parcel_acres"), ...map(), ...ids("water", "land_holder"), ...of(x => /^last_\d+_.$/.test(x)), ...reading(), ...step()], farm_id: id, project_land: () => [...ids("project_land"), ...map()], map, acres: () => ids("acres"), land: () => [...ids("acres", "project_land", "parcel_acres"), ...map()], yield: () => of(x => x.endsWith("_yield")), food: () => of(x => x.endsWith("_food")), crops: () => of(x => /^(last|crops|end)_\d+_.$/.test(x)), bank: () => ids("bank_holder", "bank_account", "bank_ifsc"), phone, card: () => ids("id_type", "id_last4"), place, name, age: () => ids("age", "gender"), reading, water: () => ids("water"), step,
    me: () => { const x = !findAnswer(text, known20) && closest(text, all); return x ? row(x.text, x.a) : null; } }[what]();
  return l && (l.length ? l : [w("You have not answered this yet.") + (n ? " " + say("Your next step is: {0}.", n.name) : "")]); }

/* The answers of 20 questions are stored in the app and work without internet. Every other question is answered by the advisor on the Padia Horizon server, from the rice book. No name, number or answer of the farmer is sent. */
let faq = false, byVoice = false, shot = null, chat = [], known20 = [], online = false, ear = null, thinking = false, asking = "";
const HEAR = { pa: "pa-Guru-IN" }, ADVISOR = "https://padiahorizon.earth/advisor/ask";
async function loadAdviser() { const had = lang; try { const [l, k] = await Promise.all([lines("adviser/" + had), lines("adviser/words")]); words1 ||= subjects(await lines("adviser/mine")); if (had === lang) known20 = topics(l, k); } catch { known20 = []; loadedFor = ""; return; }
  try { const r = navigator.onLine && await fetch(ADVISOR); online = !!r && r.ok && (await r.json()).on === true; } catch { online = false; } if (at === "ADVISER") redraw(); }
let loadedFor = "";
async function askAdviser(text, spoken) { text = text.trim(); if (!text && !shot || thinking) return; hush(); const e = ear; ear = null; e?.abort(); spoken ||= byVoice; byVoice = false; asking = ""; const pic = shot, about = !pic && fromAnswers(text); shot = null; if (about) { chat.push({ q: text, a: about.join("\n"), own: true }); redraw(); toEnd(); if (spoken) speakOwn(about.join("\n")); return; } thinking = true; const mine = { q: text, pic, a: "", ai: false }; chat.push(mine); redraw(); toEnd(); const who = store.key;
  if (online && navigator.onLine) try { const r = await fetch(ADVISOR, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ question: clean(text), lang, photo: pic || undefined, before: chat.slice(-4, -1).filter(x => x.a && x.ok).map(x => ({ q: [clean(x.q), x.seen && `(${x.seen})`].filter(Boolean).join(" "), a: x.a })) }), signal: AbortSignal.timeout(40000) }); if (r.ok) { const got = await r.json(); mine.a = got.answer || ""; mine.ai = mine.a !== ""; mine.seen = got.photo || ""; if (got.near?.url?.startsWith("https://www.google.com/maps/search/")) mine.near = got.near; } } catch { await new Promise(r => setTimeout(r, 1500)); }   // a refresh of the page also ends the request: the question must then stay open, so that it goes back into the box (keepOpen)
  if (!mine.a && text) mine.a = findAnswer(text, known20)?.a || ""; mine.ok = mine.a !== ""; mine.a ||= w("I did not understand the question. Ask it in other words, or choose one below."); if (!chat.includes(mine)) return; thinking = false; if (who !== store.key || at !== "ADVISER") return; redraw(); toEnd(); if (spoken) speak(mine.a); }
/** A photo for the adviser. It is drawn again and made small, so the place where it was taken is not in it. It is sent with the question and not stored. */
function photoForAdviser() { const e = h("input", { type: "file", accept: "image/*" }); e.onchange = async () => { const f = e.files[0]; if (!f) return; try { const b = await createImageBitmap(f, { imageOrientation: "from-image" }), k = Math.min(1, 1000 / Math.max(b.width, b.height)); shot = canvas(b.width * k, b.height * k, g => g.drawImage(b, 0, 0, b.width * k, b.height * k)).toDataURL("image/jpeg", .82); if (at === "ADVISER") redraw(); } catch { talk(w("The photo was not saved. Try again.")); } }; e.click(); }
/** Own answers are spoken only by a voice of this device, never by a voice from the internet. */
async function speakOwn(text) { hush(); const mine = turn, s = await speaker(true); if (mine !== turn) return; if (!s || !s.v.localService) return brief(noVoice()); queue(text.split("\n").map(x => ({ text: x })), s, mine); }
const toEnd = () => [...document.querySelectorAll(".say.mine")].at(-1)?.scrollIntoView({ block: "start", behavior: calm.matches ? "auto" : "smooth" });
/** Listens in the chosen language and writes the words into the box. Nothing is sent until the farmer taps Ask. The browser does this; not every browser and not every language is possible. */
function listen() { const Ear = window.SpeechRecognition || window.webkitSpeechRecognition, not = () => talk(w("Listening does not work here. Write your question, or use the microphone of your keyboard."), "mic"); if (ear) return ear.stop(); if (!Ear) return not(); hush();
  const e = ear = new Ear(), had = asking.trim(); let got = "", bad = ""; e.lang = HEAR[lang] || lang + "-IN"; e.interimResults = true; e.continuous = !/Android/i.test(navigator.userAgent); e.onresult = x => { if (ear !== e) return; got = [...x.results].map(r => r[0].transcript.trim()).join(" "); asking = [had, got].filter(Boolean).join(" ").slice(0, 300); byVoice = true; const i = $(".ask input"); if (i) i.value = asking; }; e.onerror = x => { bad = x.error; };
  e.onend = () => { if (ear !== e) return; ear = null; if (at !== "ADVISER") return; redraw(); if (bad === "aborted") return; if (got.trim()) return; bad === "not-allowed" ? talk(w("The microphone is not allowed. Allow it in the settings."), "mic") : ["", "no-speech"].includes(bad) ? brief(w("I did not hear anything. Please try again.")) : not(); };
  try { e.start(); redraw(); } catch { ear = null; not(); } }
function adviserPage() { if (loadedFor !== lang) { loadedFor = lang; known20 = []; loadAdviser(); }
  const f = field(w("Write your question"), "text", 300, asking, x => { asking = x; if (!x) byVoice = false; }, { key: "ask", caps: "sentences", enter: () => askAdviser(asking) }); f.firstChild.classList.add("away"); f.lastChild.placeholder = w("Write your question");
  hindi.wake();
  const fresh = () => { hush(); const e = ear; ear = null; e?.abort(); chat = []; shot = null; asking = ""; byVoice = false; thinking = false; redraw(); scrollTo(0, 0); };
  return [bar(w("Adviser")), chat.length > 0 && h("div", "fresh", h("button", { type: "button", onclick: fresh }, ico("loop", 20), h("span", { text: w("New chat") }))), h("div", "says", pic("pipe", "bob"), words(w("Ask me about paddy and AWD, in your own language.") + " " + w("I also know the answers you have given, for example your acres and your farm ID."))),
    h("div", "chat", chat.map(x => [h("div", "say mine", x.pic && h("img", { class: "sent", alt: w("Your photo"), src: x.pic }), x.q && h("p", { "data-own": true, text: x.q })), x.a ? h("div", "say", h("p", { class: "answer", "data-own": x.own, text: x.a }), h("button", { class: "hear", type: "button", onclick: () => x.own ? speakOwn(x.a) : speak(x.a) }, ico("speak", 20), h("span", { text: w("Listen") })), x.near && h("a", { class: "hear near", href: x.near.url, target: "_blank", rel: "noopener" }, ico("pin", 20), h("span", { text: x.near.text }))) : h("div", "say", h("i", "dots"))])),
    h("div", "ask", ear && box("gold", h("h3", { role: "status", text: w("Listening. Please speak now.") })), shot && h("div", "sentbox", h("img", { class: "sent", alt: w("Your photo"), src: shot }), h("button", { class: "x", type: "button", "aria-label": w("Remove"), onclick: () => { shot = null; redraw(); } }, ico("cross", 24))), f, online && line(w("Take photo"), "cam", photoForAdviser), h("div", "pair", btn("blue" + (ear ? " hearing" : ""), w("Speak"), "mic", listen), glow(w("Ask"), "send", () => askAdviser(asking))), online && words(w("Your question goes over the internet to an AI. Do not write your name, phone number, Aadhaar number or bank account."), "less")),
    known20.length > 0 && [h("div", "past", line(faq ? w("Hide frequent questions") : w("Show frequent questions"), "words", () => { faq = !faq; redraw(); })), faq && h("div", "opts", option(w("What have I answered so far?"), false, false, () => { const l = fromAnswers("about me"); if (l) { chat.push({ q: w("What have I answered so far?"), a: l.join("\n"), own: true }); faq = false; redraw(); toEnd(); } }), known20.map(x => option(x.q, false, false, () => { faq = false; chat.push({ q: x.q, a: x.a, ok: true }); redraw(); toEnd(); })))]]; }

/* ---------- photographs and signatures: they stay on this device ---------- */
let camera = null, shootFor = null;
const isId = q => q.id.endsWith("id_photo");
const image = (id, f) => photos.load(id).then(b => { if (b) f(b); });
const shown = blob => h("img", { class: "shot", alt: w("Your photo"), src: URL.createObjectURL(blob), onload: e => URL.revokeObjectURL(e.target.src) });
const toBlob = (c, type = "image/jpeg") => new Promise(ok => c.toBlob(ok, type, .88));
function canvas(wide, high, f) { const c = h("canvas"); c.width = Math.round(wide); c.height = Math.round(high); f(c.getContext("2d")); return c; }
/** Keeps a new photo. Then the page of the question opens again. */
async function added(q, c) { const id = await photos.save(await toBlob(c), a(q.id)).catch(() => null); if (!id) return talk(w("The photo was not saved. Try again.")); put(q.id + "_cover", ""); put(q.id, id); marks = {}; at === "CAMERA" ? go("PQ") : redraw(); }
/** Takes a photo that is already on the phone or on the computer. direct: opens the camera of the phone. */
function pick(q, direct) { const e = h("input", { type: "file", accept: "image/*", capture: direct && "environment" }); e.onchange = async () => { const f = e.files[0]; if (!f) return; try { const b = await createImageBitmap(f, { imageOrientation: "from-image" }), k = Math.min(1, 1500 / Math.max(b.width, b.height)); await added(q, canvas(b.width * k, b.height * k, g => g.drawImage(b, 0, 0, b.width * k, b.height * k))); } catch { talk(w("The photo was not saved. Try again.")); } }; e.click(); }
async function shoot(q) { if (!navigator.mediaDevices?.getUserMedia) return pick(q, true); try { const s = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment", width: { ideal: 1920 }, height: { ideal: 1080 } } }); if (at !== "PQ") return s.getTracks().forEach(t => t.stop()); shootFor = q; go("CAMERA"); camera = s; $("video").srcObject = s; } catch (e) { sheet(box("gold", words(e.name === "NotAllowedError" ? w("The app needs the camera to take the photo. Allow the camera in your phone’s settings.") : w("The camera didn’t open. Close other apps that use it, then try again."), "b")), line(w("Try again"), "cam", () => { closeSheet(); shoot(q); }), line(w("Choose a photo"), "picture", () => { closeSheet(); pick(q); })); } }
/** The camera with a frame for the card or the paper. Only what is inside the frame is kept. */
function cameraPage() { const q = shootFor, v = h("video", { autoplay: true, playsinline: true, muted: true }), frame = h("div", "frame " + (isId(q) ? "card" : "paper"), h("i"), h("i"), h("i"), h("i")); v.muted = true;
  const snap = () => { if (!v.videoWidth) return; const r = v.getBoundingClientRect(), f = frame.getBoundingClientRect(), k = Math.max(r.width / v.videoWidth, r.height / v.videoHeight), room = 10, x = (f.left - r.left - room - (r.width - v.videoWidth * k) / 2) / k, y = (f.top - r.top - room - (r.height - v.videoHeight * k) / 2) / k, wide = (f.width + 2 * room) / k, high = (f.height + 2 * room) / k, z = Math.min(1, 1500 / Math.max(wide, high)); added(q, canvas(wide * z, high * z, g => g.drawImage(v, x, y, wide, high, 0, 0, wide * z, high * z))); };
  return h("div", "camera", v, frame, h("div", "camtop", h("button", { type: "button", class: "back", "aria-label": w("Back"), onclick: goBack }, ico("back", 26)), h("p", { text: isId(q) ? w("Put the card inside the frame") : q.id === "r_photo" ? w("Show the scale and the water") : q.id === "r_around" ? w("Show the field around the pipe") : w("Show the whole paper") })), h("button", { type: "button", class: "snap", "aria-label": w("Take photo"), onclick: snap }, ico("cam", 34))); }
function photo(q) { const id = a(q.id), out = h("div", "photobox"), again = () => h("div", "pair", line(w("Take it again"), "cam", () => shoot(q)), line(w("Choose a photo"), "picture", () => pick(q)));
  if (!id) return [q.id === "r_photo" ? pipeFigure("r_in") : pic(isId(q) ? "a_idcard" : q.id === "r_around" ? "a_field" : "a_t_form", "sample"), (q.must ? glow : line)(w("Take photo"), "cam", () => shoot(q)), line(w("Choose a photo"), "picture", () => pick(q))];
  if (covered(q, a)) { image(id, b => out.append(shown(b))); return [out, again()]; }
  const c = h("canvas", "cover"), boxes = []; let bmp = null, start = null, on = false; const paint = g => { g.drawImage(bmp, 0, 0); g.fillStyle = "#000"; boxes.forEach(b => g.fillRect(...b)); }, spot = e => { const r = c.getBoundingClientRect(); return [(e.clientX - r.left) * c.width / r.width, (e.clientY - r.top) * c.height / r.height]; };
  image(id, async b => { bmp = await createImageBitmap(b); c.width = bmp.width; c.height = bmp.height; paint(c.getContext("2d")); });
  c.onpointerdown = e => { start = spot(e); on = false; try { c.setPointerCapture(e.pointerId); } catch {} };   // sideways covers, up and down moves the page
  c.onpointermove = e => { if (!start || !bmp) return; const [x, y] = spot(e), dx = Math.abs(x - start[0]); if (!on && dx > c.width * .015 && dx > Math.abs(y - start[1])) { on = true; boxes.push([0, 0, 0, 0]); } if (on) { const r = c.width * .032; boxes[boxes.length - 1] = [Math.min(start[0], x), Math.min(start[1], y) - r, dx, Math.abs(y - start[1]) + 2 * r]; paint(c.getContext("2d")); } };
  c.onpointerup = c.onpointercancel = () => { start = null; };
  return [box("gold", words(w("Hide the first 8 numbers of the Aadhaar card. Move your finger over them. Only the last 4 numbers may be seen."), "b")), c,
    glow(w("Save photo"), "tick", async () => { if (!bmp || !boxes.some(b => b[2] > c.width * .04)) return talk(w("First move your finger over the first 8 numbers."), "hand"); const n = await photos.save(await toBlob(c), id).catch(() => null); if (!n) return talk(w("The photo was not saved. Try again.")); put(q.id, n); put(q.id + "_cover", "1"); marks = {}; redraw(); }),   // the old picture is deleted, so the full number is not kept anywhere
    line(w("Clear"), "undo", redraw), again()]; }
function sign(q, had) { const out = h("div", "signed"); if (had) { image(had, b => out.append(shown(b))); return [out, line(w("Sign again"), "undo", () => { photos.drop(had); put(q.id, ""); redraw(); })]; }
  const c = h("canvas", { class: "signbox", "aria-label": q.text }); let ink = [], now = null; const paint = () => { const r = devicePixelRatio || 1, g = c.getContext("2d"); c.width = c.clientWidth * r; c.height = c.clientHeight * r; g.scale(r, r); g.fillStyle = "#fff"; g.fillRect(0, 0, c.width, c.height); g.strokeStyle = "#a9b3ae"; g.lineWidth = 1.5; g.beginPath(); g.moveTo(24, c.clientHeight - 46); g.lineTo(c.clientWidth - 24, c.clientHeight - 46); g.stroke(); draw2(g); };
  const draw2 = g => { g.strokeStyle = "#17231d"; g.lineWidth = 3.4; g.lineCap = g.lineJoin = "round"; for (const l of ink) { g.beginPath(); l.forEach((p, i) => i ? g.lineTo(...p) : g.moveTo(...p)); g.stroke(); } };
  const spot = e => { const r = c.getBoundingClientRect(); return [e.clientX - r.left, e.clientY - r.top]; }; new ResizeObserver(paint).observe(c);
  c.onpointerdown = e => { if (e.button) return; try { c.setPointerCapture(e.pointerId); } catch {} now = [spot(e)]; ink.push(now); }; c.onpointermove = e => { if (now) { for (const x of e.getCoalescedEvents?.() || []) now.push(spot(x)); now.push(spot(e)); paint(); } }; c.onpointerup = c.onpointercancel = () => { now = null; ink = ink.filter(l => l.length > 2); paint(); };
  onNext.push(async () => { if (!ink.some(l => Math.max(...l.map(p => Math.hypot(p[0] - l[0][0], p[1] - l[0][1]))) > 12)) return; const id = await photos.save(await toBlob(canvas(c.clientWidth * 2, c.clientHeight * 2, g => { g.scale(2, 2); g.fillStyle = "#fff"; g.fillRect(0, 0, c.clientWidth, c.clientHeight); draw2(g); }), "image/png")).catch(() => null); if (id) put(q.id, id); });
  return [words(w("Sign in the box with your finger.")), c, line(w("Clear"), "undo", () => { ink = []; paint(); })]; }

/* ---------- Next: first what is missing, then what is unusual ---------- */
let busy = false;
async function forward() { if (busy) return; busy = true; try { closeSheet(); if (walking) return talk(w("First finish the walk around the field."), "walk"); for (const f of onNext) await f(); const now = page(), qs = asked(now, a);
  marks = Object.fromEntries(qs.map(q => [q.id, wrong(q, a)]).filter(x => x[1] !== null)); const bad = Object.values(marks); if (bad.length) { redraw(); $(".bad")?.closest(".q").scrollIntoView({ block: "center" }); return talk(bad.length === 1 ? bad[0] : w("Please look at the red lines."), "pen"); }
  for (const q of qs) { const v = a(q.id), why = v && !told(q) ? q.odd(a, v) : null; if (why && a(q.id + "_ok") !== v + why) return void sheet(h("h2", { text: q.text }), box("gold", words(why)), btn("dark", w("Change the answer"), "pen", () => { closeSheet(); redraw(); }), line(w("Yes, it is right"), "tick", () => { put(q.id + "_ok", v + why); forward(); })); }
  if (section === REGISTRATION && qs.some(q => q.id === "phone") && store.key !== a("phone")) { if (store.known(a("phone"))) { store.enter(a("phone")); go("HOME"); return brief(say("Welcome back, {0}. All your answers are here.", shownName(a("name")))); } store.move(a("phone")); }
  if (section === END && a(`end_${endSeason(a).id}_same`) === "no") fromPlan();
  if (section === FIVE) { if (!missing(FIVE, a)) return submit(); const s = fiveYears(a).find(s => s.y === openYear && !seasonDone(s)); return s ? openSeason(s) : go("YEARS"); }   // the next season of this year opens by itself
  const all = pages(section, a), key = p => p.map(q => q.id).join(), i = all.findIndex(p => key(p) === key(now)); if (i < all.length - 1) { pageNo = i + 1; go("PQ"); } else submit(); } finally { busy = false; } }
function submit() { if (missing(section, a)) { pageNo = firstOpen(section, a); go("PQ"); return talk(w("Some answers are missing. Please fill them in."), "pen"); }
  if (section === READ) return keepReading();
  const d = new Date(), was = section; put("done_" + section.id, `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`); if (section === REGISTRATION) { tried = false; if (!a("fixed")) { put("fixed", "1"); put("base_year", baseYear()); } }
  const fresh = was === PROJECT && a("consent") === "yes" && !a("farm_id"); if (fresh) put("farm_id", farmId(a, s => [...s].some(c => c.codePointAt(0) > 591) ? nameIn(s, "en") : s)); up();
  if (fresh) sheet(h("h2", { text: w("This is your farm ID") }), box("mint", h("h3", { class: "bigid", text: a("farm_id") })), words(w("All your answers belong to this farm ID.")), glow(w("OK"), "tick", closeSheet));
  else if (was === PROJECT && a("consent") === "no") talk(w("You did not agree, so we stop here. You can change this answer later."));
  else if (was === PRE && ruledOut(a).length) talk([w("Your field cannot join the project now."), ...ruledOut(a)].join(" "), "lock");
  else brief(device(say("{0}: complete. Your answers are saved on this phone.", was))); }

/* ---------- AWD training: the training tool of Padia Horizon, loaded in advance so that step 5 opens at once ---------- */
const TRAINING = "https://awd-training-tool.vercel.app/";
let trainer = null, trained = false;
function training() { if (trainer || !navigator.onLine) return; trainer = h("iframe", { id: "trainer", title: w("AWD training"), src: TRAINING, allow: "autoplay; fullscreen", allowfullscreen: true }); const ready = () => { trained = true; if (at === "TRAIN") seen(); }; trainer.onload = ready; setTimeout(ready, 7000); /* its text is there long before the last picture */ document.body.append(trainer); }
const seen = () => { if (!a("awd_seen")) { put("awd_seen", "1"); if (at === "TRAIN") $("aside")?.replaceWith(side()); } };
function trainingPage() { if (trained && trainer) setTimeout(seen); const off = !trainer && !navigator.onLine;
  return [bar(w("AWD training")), h("div", "trainbox", off ? [box("pale", words(w("The training needs internet. Please switch it on and try again."))), glow(w("Try again"), "undo", () => go("TRAIN"))] : h("i", "wait"))]; }
/** The training lies over its place on the page. */
function placeTrainer() { const b = $(".trainbox"); if (at === "TRAIN" && b && trainer) { const r = b.getBoundingClientRect(); Object.assign(trainer.style, { top: r.top + "px", left: r.left + "px", width: r.width + "px", height: r.height + "px" }); } requestAnimationFrame(placeTrainer); }
placeTrainer();

/* ---------- without internet (sw.js) ---------- */
/** ready: everything is stored on this device. update: a new version is stored; it opens with the home page, never in the middle of a question. */
let ready = false, update = false, storing = false;
const offlineLine = () => h("p", { class: "offline", hidden: !ready }, ico("tick", 17, 3.2), h("span", { text: w("Works offline") }));
/** The newest version now, with one tap: what is stored of the old one is thrown away and everything is loaded again. The answers, the photos and the villages stay. */
const refreshPill = () => h("button", { class: "pill refresh", type: "button", "aria-label": w("Refresh"), title: w("Refresh"), onclick: refresh }, ico("loop"));
/** The version on the internet and the version on this device: true when they are the same. */
async function newest() { const get = async r => r && r.ok ? (await r.text()).trim() : ""; const live = await get(await fetch("version.txt?live=" + Date.now(), { cache: "no-store" })); if (!/^\w{10}$/.test(live)) throw Error("version"); return live === await get(await caches.match("version.txt")) ? "" : live; }
async function loadAgain() { for (const k of await caches.keys()) if (k.startsWith("padia-app-")) await caches.delete(k); for (const r of await navigator.serviceWorker?.getRegistrations() || []) await r.unregister(); location.reload(); }
async function refresh() { if (!navigator.onLine) return brief(w("There is no internet. Please try again later.")); brief(w("Loading the latest version")); try { if (!window.caches) return location.reload(); await newest() ? await loadAgain() : brief(w("You have the latest version.")); } catch { brief(w("There is no internet. Please try again later.")); } }
/** If a new version is still not here half a minute after it was seen, it is loaded like with the button, once, and only on the home page. */
async function catchUp() { try { const live = await newest(); if (live && at === "HOME" && !sheetOpen && sessionStorage.getItem("padia.tried") !== live) { sessionStorage.setItem("padia.tried", live); await loadAgain(); } } catch {} }
/** The villages of all states, one after the other. What is already stored is not loaded again. */
async function storeVillages() { if (storing || ready || !navigator.serviceWorker.controller) return; storing = true;
  try { const states = ["boxes", "chandigarh", "lakshadweep", ...new Set((await lines("boxes")).map(x => x.split("\t")[0]))]; for (const s of states) { const f = `villages/${s}.txt`; if (await caches.match(f)) continue; const r = await fetch(f); if (!r.ok) throw Error(f); await r.arrayBuffer(); if (!await caches.match(f)) throw Error(f); }
    ready = true; const l = $(".offline"); if (l) l.hidden = false; } catch {} storing = false; }
function keepOffline() { const sw = navigator.serviceWorker; if (!sw || !isSecureContext) return; let had = !!sw.controller;
  sw.addEventListener("controllerchange", () => { if (!had) { had = true; return storeVillages(); } update = true; if ((at === "HOME" || at === "WELCOME") && !sheetOpen) location.reload(); });
  sw.register("sw.js", { updateViaCache: "none" }).then(r => { const look = () => { if (document.visibilityState === "visible" && navigator.onLine) { r.update().catch(() => {}); storeVillages(); clearTimeout(late); late = setTimeout(catchUp, 30000); } else if (document.hidden && update && !["PQ", "CAMERA"].includes(at)) location.reload(); }; let late = setTimeout(catchUp, 30000); document.addEventListener("visibilitychange", look); addEventListener("online", look); setInterval(look, 600000); }).catch(() => {}); storeVillages(); }

/* ---------- screenshots ---------- */
/** A website cannot forbid screenshots. What it can do: the page is covered as soon as it is not in front, in the list of open apps, when a screenshot key is pressed, and on paper. The Android app blocks screenshots completely. */
const cover = h("div", { id: "cover", hidden: true, "aria-hidden": true }, logo()); document.body.append(cover);
const hide = on => { cover.hidden = !on; };
addEventListener("blur", () => setTimeout(() => { if (!document.hasFocus() && document.activeElement !== trainer) hide(true); })); addEventListener("focus", () => hide(false)); cover.onpointerdown = () => hide(false);
document.addEventListener("visibilitychange", () => hide(document.hidden)); addEventListener("pagehide", () => hide(true)); addEventListener("pageshow", () => hide(false));
const caught = e => { if (e.key === "PrintScreen" || (e.metaKey && e.shiftKey)) { hide(true); navigator.clipboard?.writeText?.("").catch(() => {}); setTimeout(() => { if (document.hasFocus()) hide(false); }, 1500); } }; addEventListener("keydown", caught); addEventListener("keyup", caught);

/* ---------- start ---------- */
store.start(); section = REGISTRATION;
places = await fetch("places.json").then(r => r.json()).then(p => p.states);
if (LANGS.some(l => l[0] === store.lang)) { await speakIn(store.lang, lines); reopen(); } else go("WELCOME");
addEventListener("pagehide", keepOpen); document.addEventListener("visibilitychange", () => { if (document.hidden) keepOpen(); });
keepOffline();
navigator.storage?.persist?.().catch(() => {});
