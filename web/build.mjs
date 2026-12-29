/* Puts the website together in web/site: the pages of this folder, and the texts, places and pictures of the Android app.
   Nothing of the Android app is changed. Vercel starts this by itself (vercel.json). On a computer: "Open website.bat". */
import { cpSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { createHash } from "node:crypto";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url)), app = join(here, "../app/src/main"), site = join(here, "site");
rmSync(site, { recursive: true, force: true }); mkdirSync(join(site, "lang"), { recursive: true }); mkdirSync(join(site, "img"));
for (const f of readdirSync(here)) if (/\.(html|css|js|png|svg|webmanifest)$/.test(f)) cpSync(join(here, f), join(site, f));
cpSync(join(app, "assets/villages"), join(site, "villages"), { recursive: true }); cpSync(join(app, "assets/places.json"), join(site, "places.json")); cpSync(join(here, "adviser"), join(site, "adviser"), { recursive: true }); cpSync(join(app, "assets/mine.txt"), join(site, "adviser/mine.txt"));
for (const f of readdirSync(join(app, "res/drawable-nodpi"))) if (/^a_/.test(f) || /^(bg_farmer|p_farm)\./.test(f)) cpSync(join(app, "res/drawable-nodpi", f), join(site, "img", f));

/* The languages: line 1 of each file is the translation of line 1 of en.txt, and so on. */
const texts = join(here, "../languages"), lines = f => readFileSync(join(texts, f), "utf8").split(/\r?\n/).filter(x => x.trim());
const own = JSON.parse(readFileSync(join(here, "words.json"), "utf8")), en = lines("en.txt");
const write = (code, l) => writeFileSync(join(site, "lang", code + ".txt"), [...l, ...Object.values(own).map(x => x[code])].join("\n"));
writeFileSync(join(site, "lang/en.txt"), [...en, ...Object.keys(own)].join("\n"));
for (const f of readdirSync(texts)) if (/^[a-z]{2}\.txt$/.test(f) && f !== "en.txt") { const l = lines(f); if (l.length !== en.length) throw Error(f + " has " + l.length + " lines, en.txt has " + en.length); write(f.slice(0, 2), l); }

/* What the device stores for use without internet (sw.js). The version changes only when a file changes. */
const files = readdirSync(site, { recursive: true, withFileTypes: true }).filter(f => f.isFile()).map(f => relative(site, join(f.parentPath, f.name)).replaceAll("\\", "/")).sort(), land = files.filter(f => f.startsWith("villages/")), pages = files.filter(f => !land.includes(f) && f !== "sw.js");
const sign = l => { const s = createHash("sha256"); for (const f of l) s.update(f).update(readFileSync(join(site, f))); return s.digest("hex").slice(0, 10); };
const version = sign([...pages, "sw.js"]); writeFileSync(join(site, "version.txt"), version); pages.push("version.txt");   // app.js compares it with the version on the internet
const worker = readFileSync(join(here, "sw.js"), "utf8").replace("app-VERSION", "app-" + version).replace("villages-LANDS", "villages-" + sign(land)).replace("FILES = []", "FILES = " + JSON.stringify(["./", ...pages.filter(f => f !== "index.html")]));
writeFileSync(join(site, "sw.js"), worker);
console.log(`Website ready: ${files.length} files in web/site`);
