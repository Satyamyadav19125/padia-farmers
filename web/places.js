/* All villages of India, from the Local Government Directory of the Government of India. The same lists as in the Android app:
   villages/boxes.txt : state, district, and the box around it (west, south, width, height).
   villages/<state>.txt : "#district" and its box, then one line for each block: name, villages, and where they lie (four letters for each village).
   villages/towns.txt : state, district, block, town, its middle, and how far it reaches in km. Towns, city areas and places that the directory does not have, or has without a position, come from GeoNames (geonames.org, CC BY 4.0).
   open(name) gives the lines of one list. Only the lists of the own state are loaded. */
const AZ = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
const part = (a, i) => (AZ.indexOf(a[i]) * 64 + AZ.indexOf(a[i + 1])) / 4095;

/** Reads one district out of the list of its state. */
export function blocksIn(lines, district) { let box = [], on = false; const blocks = [];
  for (const x of lines) { if (x.startsWith("#")) { if (on) break; const p = x.slice(1).split("\t"); on = p[0] === district; if (on && p.length === 5) box = p.slice(1).map(Number); } else if (on && x) { const p = x.split("\t"); blocks.push({ name: p[0], villages: p[1].split("|"), at: p[2] || "" }); } }
  return { box, blocks }; }
function* distances({ box: [w, s, wide, high], blocks }, lat, lon) { if (high === undefined) return; const k = 111.32 * Math.cos(lat * Math.PI / 180);
  for (const b of blocks) for (let i = 0; i < Math.floor(b.at.length / 4); i++) yield { block: b.name, village: b.villages[i], km: Math.hypot((w + part(b.at, i * 4) * wide - lon) * k, (s + part(b.at, i * 4 + 2) * high - lat) * 110.57) }; }
function nearest(d, lat, lon) { let best = null; for (const x of distances(d, lat, lon)) if (!best || x.km < best.km) best = x; return best; }
const boxes = async open => (await open("boxes")).map(x => x.split("\t")).filter(p => p.length === 6).map(p => ({ state: p[0], district: p[1], box: p.slice(2).map(Number) }));
const inside = ([w, s, wide, high], lat, lon, room) => lon >= w - room && lon <= w + wide + room && lat >= s - room && lat <= s + high + room;

/** The town in which a position lies, or null. */
export async function cityAt(lat, lon, open) { const k = 111.32 * Math.cos(lat * Math.PI / 180); return (await open("towns")).map(x => x.split("\t")).filter(p => p.length === 7).map(([state, district, block, village, la, lo, r]) => ({ state, district, block: block || village, village, km: Math.hypot((la - lat) * 110.57, (lo - lon) * k), r: +r, city: true })).filter(t => t.km <= t.r).sort((a, b) => a.km / a.r - b.km / b.r)[0] || null; }

/** The town of a position, then the villages around it, the nearest first, with the distance in km. Also those of the next block and the next district. */
export async function around(lat, lon, open, n = 6) { const city = await cityAt(lat, lon, open), l = [], seen = new Set(city ? [city.district + "|" + city.village] : []);
  for (const d of (await boxes(open)).filter(d => inside(d.box, lat, lon, .1))) for (const x of distances(blocksIn(await open(d.state), d.district), lat, lon)) if (x.km <= 10) l.push({ state: d.state, district: d.district, ...x });
  return [...(city ? [city] : []), ...l.sort((a, b) => a.km - b.km).filter(x => { const k = x.district + "|" + x.village; return !seen.has(k) && seen.add(k); }).slice(0, n)]; }

/** State, district, block and village of a position. Far from every village (a big city): only the state and the district. */
export async function spotAt(lat, lon, open) { const all = await boxes(open);
  const best = async room => { let b = null; for (const d of all.filter(d => inside(d.box, lat, lon, room))) { const x = nearest(blocksIn(await open(d.state), d.district), lat, lon); if (x && (!b || x.km < b.km)) b = { state: d.state, district: d.district, ...x }; } return b; };
  const found = await best(.05); if (!found || found.km > .5) { const city = await cityAt(lat, lon, open); if (city) return city; } if (found && found.km <= 5) return found;
  const own = all.filter(d => inside(d.box, lat, lon, 0)).sort((a, b) => a.box[2] * a.box[3] - b.box[2] * b.box[3])[0]; if (own) return { state: own.state, district: own.district, block: "", village: "" };
  const far = await best(.3); return far && far.km < 40 ? { state: far.state, district: far.district, block: "", village: "" } : null; }
