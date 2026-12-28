/* The answers of the adviser that are stored in the app: 20 questions on paddy and AWD in every language (assets/adviser/<language>.txt: a question, then its answer).
   words.txt has for every question the words with which farmers ask it, in all languages, also Hindi in English letters. The same search stands in Adviser.kt. */
/** Letters without marks that people write differently: capital letters, dots below, signs. */
export const plain = t => " " + t.normalize("NFD").toLowerCase().replace(/[\u0300-\u036f\u093c\u09bc\u0a3c\u0abc\u0b3c\u200b-\u200d]/g, "").replace(/[^\p{L}\p{M}\p{N}]+/gu, " ").trim() + " ";
const stems = t => [...new Set(plain(t).split(" ").filter(x => x.length > 1).map(x => x.slice(0, 5)))];
/** lines: the file of the language. words: the file words.txt. Gives [{ q, a, keys }]. */
export const topics = (lines, words) => words.map((x, i) => ({ q: lines[2 * i], a: lines[2 * i + 1], keys: x.split(",").map(k => plain(k).trimEnd()).filter(k => k.trim()) }));
/** The question that fits best, or null. A word that stands in few questions counts more than a word that stands in many. */
export function find(text, all) { const t = plain(text), mine = stems(text), qs = all.map(x => new Set(stems(x.q))), as = all.map(x => new Set(stems(x.a))), rare = (l, s) => 1 / l.filter(x => x.has(s)).length;
  const points = all.map((x, i) => x.keys.reduce((n, k) => n + (t.includes(k) ? k.trim().includes(" ") ? 2.5 : 1.5 : 0), 0) + mine.reduce((n, s) => n + (qs[i].has(s) ? rare(qs, s) : 0) + (as[i].has(s) ? rare(as, s) * .25 : 0), 0));
  const best = points.indexOf(Math.max(...points)); return points[best] >= .9 ? all[best] : null; }
/** Long numbers and email addresses are taken out before a question goes over the internet. */
export const clean = t => t.replace(/\S+@\S+/g, "").replace(/\+?\d(?:[\s-]?\d){7,}/g, "").trim().slice(0, 500);
