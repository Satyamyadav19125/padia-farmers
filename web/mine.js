/* The Adviser and the farmer's own answers: "How many acres have I put in the project?" The words are in mine.txt (the same file as in the Android app, Mine.kt).
   This runs on the device. These questions and answers are never sent anywhere. */
import { plain } from "./adviser.js";

/** lines: the file mine.txt. */
export function subjects(lines) { const groups = {}, asks = [];
  for (const x of lines) { const [id, l] = x.split("\t"); if (x[0] === "#" || !l) continue; if (x[0] === "=") asks.push([id.slice(1), l.split(" ")]); else groups[id] = l.split(",").map(k => k.endsWith("_") ? plain(k.slice(0, -1)) : plain(k).trimEnd()); }
  return { groups, asks }; }
/** What this question asks about the farmer: "project_land", "about" ... or "me": something else of the own answers, or "". */
export function asksAbout(text, { groups, asks }) { const t = plain(text), has = g => groups[g].some(k => t.includes(k));
  return asks.find(([, l]) => l.every(g => g[0] === "!" ? !has(g.slice(1)) : has(g)))?.[0] || (has("ME") && !has("SHOULD") && !has("TROUBLE") ? "me" : ""); }
/** The answered question that has most words of this text, or null. all: [{ text, ... }]. */
export function closest(text, all) { const stems = t => new Set(plain(t).split(" ").filter(x => x.length > 2).map(x => x.slice(0, 5))), mine = stems(text), sets = all.map(x => stems(x.text)), n = new Map(); for (const s of sets) for (const x of s) n.set(x, (n.get(x) || 0) + 1);
  let best = null, most = 1.2; sets.forEach((s, i) => { let p = 0; for (const x of mine) if (s.has(x)) p += Math.min(1, 3 / n.get(x)); if (p > most && p >= mine.size * .5) { most = p; best = all[i]; } }); return best; }
