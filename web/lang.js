/* The languages. The English text stands in the code; the others come from lang/<code>.txt: line 12 of pa.txt is line 12 of en.txt in Punjabi.
   build.mjs copies these files from the Android app, so both versions always have the same words. */
export const LANGS = [["hi", "हिन्दी"], ["en", "English"], ["pa", "ਪੰਜਾਬੀ"], ["bn", "বাংলা"], ["or", "ଓଡ଼ିଆ"], ["te", "తెలుగు"], ["ta", "தமிழ்"], ["mr", "मराठी"], ["gu", "ગુજરાતી"], ["kn", "ಕನ್ನಡ"], ["ml", "മലയാളം"], ["as", "অসমীয়া"], ["ur", "اردو"]];
export let lang = "en";
let words = new Map();
export const missed = new Set();   // sentences without a translation, for the test

/** read(name) gives the lines of one language file. */
export async function speakIn(code, read) {
  const all = code === "en" ? [] : await Promise.all([read("en"), read(code)]);
  words = new Map(code === "en" ? [] : all[0].map((x, i) => [x, all[1][i]]));
  lang = code;
}
export function w(en) { if (lang === "en" || !en) return en; const x = words.get(en); if (!x) missed.add(en); return x || en; }
/** The same with something put in: {0}, {1}. */
export const say = (en, ...of) => of.reduce((s, x, i) => s.replaceAll(`{${i}}`, x && x.text !== undefined ? x.text : `${x}`), w(en));
/** The text in sentences, each with its own end sign. Spoken one after the other, the first one starts sooner. */
export function sentences(t) { const l = (t.match(/(?:[^.।?!۔]|[.।?!۔](?!\s|$))+[.।?!۔]?(\s+|$)/g) || []).filter(x => /[\p{L}\p{N}]/u.test(x)); return l.length ? l : [t]; }
