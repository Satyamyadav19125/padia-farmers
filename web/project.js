/* All questions and rules of Padia Farmers, in order, as data. The same as Project.kt of the Android app: a change there has to be made here too.
   An answer that is not given is "". a(id) reads an answer.
   PIN: the place of the pipe on the map. FIND: the way to the pipe. WHERE: the place of a reading, filled in by itself. TOLD: what was already answered in another part. */
import { w, say } from "./lang.js";

const O = (id, en) => ({ id, en, get text() { return w(en); } });
const FINE = () => null;
/** One question. of: what stands in {0}, {1}. land: the answer with the acres of this crop. need: when it is asked. wrong: the answer is not possible. odd: the answer is unusual and has to be confirmed. */
const P = (id, kind, en, x = {}) => ({ id, kind, opts: [], units: [], max: 80, digits: false, must: true, on: null, land: "", need: () => true, wrong: FINE, odd: FINE, ...x,
  get text() { return say(en, ...(x.of || [])); }, get hint() { return x.hint ? say(x.hint, ...(x.hintOf || [])) : ""; } });
const Sec = (id, en, all) => ({ id, all, get text() { return w(en); } });

/* ---------- time ---------- */
const DAYMS = 86400000;
/** A date is kept as 2026-12-27. */
export function dayOf(s) { const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s || ""); return m ? Date.UTC(+m[1], m[2] - 1, +m[3]) / DAYMS : null; }
export function today(d = new Date()) { return Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / DAYMS; }
/** The year of the next main paddy season: from October on it is next year. */
export const baseYear = (d = new Date()) => d.getFullYear() + (d.getMonth() >= 9 ? 1 : 0);
/** The project year of this farmer. It is fixed when the registration is complete. */
export const year = a => parseInt(a("base_year")) || baseYear();
/** One season. y is the year in which it is harvested: the Rabi harvested in 2026 is Rabi 2025-26. s: k = Kharif, r = Rabi, z = Zaid. */
export function When(y, s) {
  const name = s === "r" ? `${y - 1}-${String(y % 100).padStart(2, "0")}` : `${y}`;
  const span = { k: [`${y}-04-01`, `${y}-12-31`], r: [`${y - 1}-09-01`, `${y}-06-30`], z: [`${y}-01-01`, `${y}-08-31`] }[s].map(dayOf);
  return { y, s, id: `${y}_${s}`, get text() { return say({ k: "Kharif {0}", r: "Rabi {0}", z: "Zaid {0}" }[s], name); }, get months() { return w({ k: "June to October", r: "November to April", z: "March to June" }[s]); },
    fits: d => d >= span[0] && d <= span[1],
    /** The date where the calendar opens. */
    opens: (end, mid) => s === "k" ? (end ? [y, 10, 15] : mid ? [y, 9, 1] : [y, 6, 15]) : s === "r" ? (end ? [y, 4, 15] : [y - 1, 11, 5]) : (end ? [y, 6, 10] : [y, 3, 15]) };
}
export const fiveYears = a => [1, 2, 3, 4, 5].flatMap(ago => [..."krz"].map(s => When(year(a) - ago, s)));
export const lastYear = a => [..."krz"].map(s => When(year(a) - 1, s));
export const comingYear = a => [When(year(a), "k"), When(year(a) + 1, "r"), When(year(a) + 1, "z")];

/* ---------- lists ---------- */
const OTHER = O("other", "Other"), DK = O("dk", "I don’t know"), NONE = O("fallow", "No crop");
const CROP = Object.fromEntries([["paddy", "Paddy"], ["basmati", "Basmati paddy"], ["maize", "Maize"], ["pulses", "Pulses"], ["vegetables", "Vegetables"], ["fodder", "Fodder"], ["cotton", "Cotton"], ["sugarcane", "Sugarcane"], ["soybean", "Soybean"], ["groundnut", "Groundnut"], ["wheat", "Wheat"], ["mustard", "Mustard"], ["potato", "Potato"], ["gram", "Gram"]].map(([i, t]) => [i, O(i, t)]));
export const cropsOf = s => [...({ k: "paddy basmati maize cotton soybean pulses groundnut sugarcane vegetables fodder", r: "wheat mustard gram potato paddy maize pulses sugarcane vegetables fodder", z: "pulses maize paddy vegetables groundnut sugarcane fodder" }[s]).split(" ").map(c => CROP[c]), OTHER, NONE, DK];
const RICE = new Set(["paddy", "basmati"]);
/* The varieties of each crop: those grown most in India, and for Punjab those of the university (PAU, Package of Practices 2025). Their names are the same in every language. */
const named = l => l.split(", ").map(t => ({ id: t.toLowerCase().replaceAll(" ", "_"), text: t }));
const HYBRID = O("hybrid", "Hybrid"), LOCAL = O("local", "Local variety");
const VARIETIES = {
  paddy: [...named("PR 126, PR 121, PR 131, PR 132, PR 128, PR 130, PR 114, Pusa 44, HKR 47, Swarna, MTU 1010, IR 64, BPT 5204"), HYBRID],
  basmati: named("Pusa Basmati 1121, Pusa Basmati 1509, Pusa Basmati 1692, Pusa Basmati 1718, Pusa Basmati 1847, Pusa Basmati 1885, Punjab Basmati 7, CSR 30"),
  wheat: named("PBW 872, PBW 826, PBW 869, PBW 824, PBW 725, PBW 803, PBW 766, Unnat PBW 343, DBW 187, DBW 222, DBW 303, HD 3086, HD 2967, HD 3226, Lok 1, GW 322, GW 496"),
  maize: [...named("PMH 1, PMH 2, PMH 10, PMH 13, PMH 14, DKC 9108, DKC 9144, DHM 117"), HYBRID],
  cotton: [O("bt", "Bt hybrid"), ...named("PAU Bt 2, PAU Bt 3, F 2228, LH 2108, Suraj")],
  soybean: named("JS 335, JS 9560, JS 2034, NRC 37, MACS 1188, SL 958, SL 744, SL 525"),
  groundnut: named("J 87, TG 37A, SG 99, TAG 24, GG 20, Kadiri 6, Girnar 4"),
  sugarcane: named("Co 0238, Co 0118, Co 15023, CoPb 95, CoPb 98, CoPb 92, CoPb 91, CoJ 88, CoJ 85, Co 86032, CoM 0265"),
  mustard: [...named("Giriraj, RH 725, RH 749, RH 30, PBR 357, RLC 3, GSC 7, Pusa Bold, Varuna"), HYBRID],
  gram: named("PBG 10, PBG 8, PBG 7, PBG 5, GPF 2, JG 11, JAKI 9218, GNG 1581, Digvijay"),
  potato: named("Kufri Pukhraj, Kufri Jyoti, Kufri Bahar, Kufri Chipsona 1, Kufri Chandramukhi, Kufri Badshah, Kufri Sindhuri, Kufri Surya"),
  pulses: [O("moong", "Green gram (moong)"), O("urad", "Black gram (urad)"), O("arhar", "Pigeon pea (arhar)"), O("masoor", "Lentil (masoor)")],
  vegetables: [O("tomato", "Tomato"), O("onion", "Onion"), O("chilli", "Chilli"), O("brinjal", "Brinjal"), O("okra", "Okra"), O("cauliflower", "Cauliflower"), O("peas", "Peas")],
  fodder: [O("berseem", "Berseem"), O("sorghum", "Sorghum (jowar)"), O("bajra", "Pearl millet (bajra)"), O("oats", "Oats")],
};
export const varieties = crop => [...(VARIETIES[crop] || []), ...(["pulses", "vegetables", "fodder", "other"].includes(crop) ? [] : [LOCAL]), DK];

/* ---------- fertilisers ---------- */
/** pack: the usual weight of one bag in kg (Government of India: urea 45 kg, the others 50 kg). usual, most: kg for one acre. */
const FOODS = Object.fromEntries([["urea", "Urea", 45, 225, 500], ["dap", "DAP", 50, 110, 300], ["ssp", "Single super phosphate (SSP)", 50, 260, 700], ["mop", "Potash (MOP)", 50, 110, 300], ["zinc", "Zinc", 10, 30, 100], ["gypsum", "Gypsum", 50, 250, 600]].map(([i, t, pack, usual, most]) => [i, { o: O(i, t), pack, usual, most }]));
/** Only what is commonly given to this crop: the recommendations of the Punjab Agricultural University, Package of Practices for Kharif 2025 and Rabi 2024-25. */
export const foods = crop => ({ paddy: "urea dap zinc mop", basmati: "urea dap zinc mop", soybean: "urea dap ssp", pulses: "urea dap ssp", gram: "urea dap ssp", fodder: "urea dap ssp", groundnut: "urea ssp dap mop gypsum", mustard: "urea ssp dap mop gypsum", potato: "urea dap ssp mop", vegetables: "urea dap ssp mop" }[crop] || "urea dap ssp mop zinc").split(" ").map(f => FOODS[f]);
export const food = id => FOODS[id];
/** kg of one fertiliser for one acre: bags times the weight of a bag. */
export function foodKg(q, id, a) { const n = num(a(`${q}_n_${id}`)), k = num(a(`${q}_kg_${id}`)); return n === null || k === null ? null : n * k; }
const IDS = [O("aadhaar", "Aadhaar card"), O("farmer_id", "Farmer ID (AgriStack)"), O("voter", "Voter card"), O("kcc", "Kisan Credit Card"), O("ration", "Ration card"), O("licence", "Driving licence"), O("pan", "PAN card"), OTHER];
/** k: how much one of it is, in the unit that is compared. */
const YIELD = [{ k: 1, id: "qtl_acre", en: "quintal per acre" }, { k: .01, id: "kg_acre", en: "kg per acre" }, { k: 10, id: "t_acre", en: "tonnes per acre" }].map(u => ({ id: u.id, k: u.k, get text() { return w(u.en); } }));

/* ---------- rules ---------- */
export const num = s => s === "" || s === undefined || s === null || !/^\s*[+-]?(\d+\.?\d*|\.\d+)\s*$/.test(s) ? null : Number(s);
/** 4.0 is shown as 4. */
export const short = n => n.toFixed(2).replace(/\.?0+$/, "");
export const unitOf = (q, a) => q.units.find(u => u.id === a(q.id + "_unit")) || q.units[0];
/** The amount in the unit that is compared. */
const amount = (q, a, v) => { const n = num(v); return n === null ? null : n * unitOf(q, a).k; };
const sure = () => w("Is this right?");
/** The land records most used in India. The one of the farmer's own state comes first. */
const RECORDS = [["jamabandi", "Jamabandi (Fard)", "punjab haryana rajasthan himachal_pradesh jammu_and_kashmir chandigarh"], ["khatauni", "Khatauni", "uttar_pradesh uttarakhand"], ["khasra", "Khasra Girdawari", "madhya_pradesh chhattisgarh delhi"], ["satbara", "7/12 extract (Satbara)", "maharashtra gujarat"], ["rtc", "RTC (Pahani)", "karnataka telangana"], ["patta", "Patta or Chitta", "tamil_nadu puducherry assam"], ["khatian", "Khatian (Record of Rights)", "west_bengal odisha bihar jharkhand tripura"], ["adangal", "Adangal or 1-B", "andhra_pradesh"], ["registry", "Registry (sale deed)", ""]];
export const landRecords = state => { const own = r => r[2].split(" ").includes(state) && state !== ""; return [...RECORDS.filter(own), ...RECORDS.filter(r => !own(r))].map(r => O(r[0], r[1])).concat(OTHER); };
const HELPER = a => !["", "farmer"].includes(a("respondent")), CONSENT = a => a("consent") === "yes", NOT_OWNER = a => !["", "owner"].includes(a("land_holder"));
const name3 = (_, v) => v.length < 3 ? w("Write the full name.") : null;

/** The crops ticked in one season, without "no crop" and "I don't know". key: crops_2026_k. */
export const grown = (a, key) => a(key).split(",").filter(c => c && c !== "fallow" && c !== "dk");
/** The name of a crop. Another crop has the name that the farmer wrote. */
const cropName = (a, key, c) => c === "other" ? a(key + "_other") || OTHER : cropsOf(key.at(-1)).find(o => o.id === c) || OTHER;
const crops = (key, s, en, hint, must = true) => P(key, "CROPS", en, { hint, opts: cropsOf(s.s), of: [s], on: s, must,
  wrong: a => grown(a, key).some(c => { const n = num(a(`${key}_a_${c}`)); return n === null ? must || a(`${key}_a_${c}`) !== "" : n <= 0; }) ? w("Write the acres of each crop.") : null,
  odd: a => { const all = grown(a, key).reduce((n, c) => n + (num(a(`${key}_a_${c}`)) || 0), 0), land = num(a("parcel_acres")); return land !== null && all > land + .1 ? say("All crops together are {0} acres, but your land is {1} acres.", short(all), short(land)) + " " + sure() : null; } });
function feed(id, crop, land, en, must = true) { const more = ["sugarcane", "potato", "vegetables"].includes(crop) ? 2 : 1, on = v => v.split(",").map(food).filter(Boolean), kg = (f, a) => foodKg(id, f.o.id, a) || 0;
  return P(id, "FOOD", en, { hint: "Choose each fertiliser that you gave to this crop.", opts: [...foods(crop).map(f => f.o), O("none", "No fertiliser")], land, must,
    wrong: (a, v) => { if (on(v).some(f => { const n = num(a(`${id}_n_${f.o.id}`)), k = num(a(`${id}_kg_${f.o.id}`)); return (n === null || k === null || n <= 0 || k <= 0) && (must || a(`${id}_n_${f.o.id}`) !== ""); })) return w("Write the number of bags and the weight of one bag.");
      const f = on(v).find(f => kg(f, a) > f.most * more); return f ? say("{0}: this is too much for one acre. Please correct it.", f.o) : null; },
    odd: (a, v) => { const f = on(v).find(f => kg(f, a) > f.usual * more); return f ? say("{0}: this is more than usual for one acre.", f.o) + " " + sure() : null; } }); }
function yieldOf(id, crop, name, land, en, must = true) { const most = ["sugarcane", "vegetables", "fodder", "potato", "other"].includes(crop) ? 800 : 60;
  const q = P(id, "AMOUNT", en, { hint: "Yield means: how much you harvest from one acre. 1 quintal is 100 kg. An estimate is enough.", units: YIELD, must, of: [name], land,
    wrong: (a, v) => (amount(q, a, v) || 0) > most ? w("This is too much. Please correct it.") : null,
    odd: (a, v) => { const n = amount(q, a, v) ?? 20; return RICE.has(crop) && (n < 8 || n > 35) ? w("Usually it is 8 to 35 quintal per acre.") + " " + sure() : null; } });
  return q; }
/** A date of a crop. after: the dates that come before it. past: it cannot be in the future. done: it should not be in the future. */
const date = (id, s, crop, en, { after = [], past = false, must = true, done = false } = {}) => P(id, "DATE", en, { on: s, must,
  wrong: (a, v) => { const d = dayOf(v), first = after.map(x => dayOf(a(x))).find(x => x !== null) ?? null; return d === null ? w("Choose the date.") : past && d > today() ? w("This date is in the future.") : first !== null && d <= first ? w("This date must be later than the date before it.") : null; },
  odd: (_, v) => done && dayOf(v) > today() ? w("This date is in the future.") + " " + sure() : crop !== "sugarcane" && !s.fits(dayOf(v)) ? say("This date is unusual for {0}.", s) + " " + sure() : null });
const head = (a, key, c, s) => { const n = a(`${key}_a_${c}`), name = cropName(a, key, c); return { ...P("", "HEAD", ""), get text() { return `${name.text ?? name}, ${s.text}`; }, get hint() { return n === "" ? "" : say("{0} acres", n); } }; };

/* ---------- 1 to 3: registration, pre-enrollment, project KYC, farmer and farm KYC ---------- */
const PHONE = /^[6-9]\d{9}$/, tenNumbers = () => w("Write a mobile number with 10 numbers. It starts with 6, 7, 8 or 9.");
const registration = () => [
  [P("phone", "PHONE", "Mobile number", { hint: "10 numbers", need: a => a("fixed") === "" }), P("name", "TEXT", "Your full name", { hint: "As on your ID card", wrong: name3 })],
  [P("spot", "PLACE", "Where are you now?", { hint: "Press the button. Your state, district and village are filled in. You can change them.", must: false }), P("state", "LIST", "State"), P("district", "LIST", "District"), P("block", "LIST", "Block"), P("village", "LIST", "Village")]];

const allPre = a => [
  [P("", "KNOWN", "Your details"), P("acres", "COUNT", "On how many acres do you grow paddy?")],
  [P("water", "MANY", "Where does the water for your paddy come from?", { hint: "You can choose more than one.", opts: [O("pump", "Pump"), O("canal", "Canal"), O("rain", "Rain")] })],
  [P("years", "MANY", "In which years did you grow paddy here?", { hint: "You can choose more than one.", opts: [...[1, 2, 3].map(n => ({ id: `${year(a) - n}`, text: `${year(a) - n}` })), O("none", "In none of them")] })],
  [P("before", "PICK", "What was on this land 10 years ago?", { opts: [O("farm", "Field"), O("wild", "Forest"), O("wet", "Wetland")] })],
  [P("other", "PICK", "Is this land already in another carbon project?", { opts: [O("free", "No"), O("flag", "Yes"), O("dunno", "I don’t know")] })],
  [P("did_awd", "YES", "Have you done AWD on this land before?", { hint: "AWD means: the field dries a little before you give water again." })],
  [P("plant", "PICK", "How do you plant your paddy?", { opts: [O("hand", "By hand"), O("mach", "By machine"), O("seed", "Direct seeding")] })]];
/** A field that gets only rain water cannot join, so nothing more is asked after this answer. */
const preEnrollment = a => a("water") === "rain" ? allPre(a).slice(0, 2) : allPre(a);

/** The identity document. pre: "" = of the farmer, "resp_" = of the person who answers for the farmer. */
const identity = (pre, need) => [
  [P(pre + "id_type", "LIST", "Which ID card do you have?", { need, opts: IDS }),
    P(pre + "id_last4", "TEXT", "Last 4 numbers or letters of the ID card", { hint: "Do not write the full number.", max: 4, need: a => need(a) && a(pre + "id_type") !== "", wrong: (_, v) => /^[A-Za-z0-9]{4}$/.test(v) ? null : w("Write only the last 4 numbers or letters.") })],
  [P(pre + "id_photo", "PHOTO", "Photo of the ID card", { need })]];

const projectKyc = () => [
  [P("", "KNOWN", "Details of the farmer"), P("respondent", "PICK", "Who is answering?", { opts: [O("farmer", "I am the farmer"), O("family", "Family member"), O("manager", "Farm manager"), OTHER] })],
  [P("resp_name", "TEXT", "Name of the person who is answering", { need: HELPER, wrong: name3 }), P("resp_phone", "PHONE", "Mobile number of this person", { need: HELPER })],
  ...identity("", a => a("respondent") === "farmer"), ...identity("resp_", HELPER),
  [P("carbon_note", "NOTE", "About the AWD project"), P("understood", "YES", "Did you understand this?", { odd: (_, v) => v === "no" ? w("Please press Listen and hear it again before you sign.") : null })],
  [P("project_land", "NUM", "How many acres do you want to put in the project?", { max: 7, wrong: (_, v) => { const n = num(v) || 0; return n < .01 || n > 1000 ? w("Write a number above 0.") : null; },
    odd: (a, v) => { const r = num(a("acres")); return r !== null && num(v) > r + .1 ? say("You said that you grow paddy on {0} acres. This is more.", short(r)) + " " + sure() : null; } })],
  [P("consent_note", "NOTE", "Your consent"), P("consent", "YES", "Do you agree?")],
  [P("refusal_reason", "PICK", "Why do you not agree?", { need: a => a("consent") === "no", opts: [O("not_interested", "I do not want to join"), O("family", "I will ask my family first"), O("data_worry", "I do not want to share my details"), O("trust", "I need more information"), OTHER] })],
  [P("data_sharing", "YES", "An independent auditor checks the project. May the auditor see the records of your farm?", { need: CONSENT, wrong: (_, v) => v !== "yes" ? w("Without this permission the farm cannot join the project.") : null })],
  [P("agree_steps", "MANY", "Read each point and tick it", { need: CONSENT, opts: [O("awd", "I will do AWD on this farm"), O("pipes", "AWD pipes may be put in my field"), O("visits", "The team may visit, measure and take photos"), O("training", "I will take the AWD training"), O("credits", "The carbon credits of this land go to the project"), O("one_project", "This land will not join another carbon project")],
    wrong: (_, v) => v.split(",").length < 6 ? w("Tick all points. Without them the farm cannot join.") : null })],
  [P("agreement_note", "NOTE", "The agreement", { need: CONSENT }), P("agree_sign", "SIGN", "Your signature", { need: CONSENT })]];

const farmKyc = a => [
  [P("", "KNOWN", "Your details"), P("gender", "PICK", "Are you a man or a woman?", { opts: [O("m", "Man"), O("f", "Woman"), O("o", "Other")] })],
  [P("age", "NUM", "How old are you?", { max: 3, digits: true, wrong: (_, v) => { const n = num(v) || 0; return n < 18 || n > 100 ? w("The age must be from 18 to 100.") : null; } })],
  ...identity("", HELPER),
  [P("bank_holder", "TEXT", "Name on the bank account", { hint: "The project money comes to this account.", max: 120, wrong: name3 }),
    P("bank_account", "TEXT", "Bank account number", { max: 34, digits: true, wrong: (_, v) => /^\d{6,20}$/.test(v) ? null : w("Write only the numbers of the account.") }),
    P("bank_ifsc", "TEXT", "IFSC code", { hint: "It is in the passbook, for example SBIN0001234.", max: 11, wrong: (_, v) => /^[A-Za-z]{4}0[A-Za-z0-9]{6}$/.test(v) ? null : w("An IFSC code has 11 letters and numbers. The fifth is 0.") })],
  [P("bank_photo", "PHOTO", "Photo of the passbook")],
  [P("parcel_acres", "NUM", "How many acres is this land in all?", { hint: "In the project: {0} acres", hintOf: [a("project_land")], max: 7, wrong: (a, v) => (num(v) || 0) <= 0 ? w("Write a number above 0.") : num(v) + .001 < (num(a("project_land")) || 0) ? w("This is less than the land you put in the project.") : null })],
  [P("map", "MAP", "Mark your field", { hint: "Mark the project land on the map, or walk around it.",
    wrong: (_, v) => { const l = spots(v); return l.length < 3 || acres(flat(l)) < .02 ? w("Mark all corners of the field.") : crosses(flat(l)) ? w("The lines cross. Mark the corners one after the other, around the field.") : null; },
    odd: (a, v) => { const m = acres(flat(spots(v))), r = num(a("project_land")); return r !== null && (m > r * 1.25 + .1 || m < r * .75 - .1) ? say("On the map the field is {0} acres. You wrote {1} acres.", short(m), short(r)) + " " + sure() : null; } })],
  [P("land_holder", "PICK", "Whose land is it?", { opts: [O("owner", "My own land"), O("family", "Family land, in another name"), O("tenant", "Rented or shared land"), O("mixed", "Some my own, some rented")] })],
  [P("landowner_name", "TEXT", "Name of the land owner", { need: NOT_OWNER, wrong: name3 }), P("landowner_phone", "PHONE", "Mobile number of the land owner", { need: NOT_OWNER })],
  [P("lease_season", "YES", "Will you farm this land for the whole season?", { need: a => ["tenant", "mixed"].includes(a("land_holder")), odd: (_, v) => v === "no" ? w("The project needs the same farmer for the whole season.") + " " + sure() : null })],
  [P("carbon_to", "PICK", "Who gets the project money?", { need: NOT_OWNER, opts: [O("farmer", "Me"), O("owner", "The land owner"), O("shared", "Both of us")] })],
  [P("noc_note", "NOTE", "Letter of the land owner (NOC)", { need: NOT_OWNER }), P("noc_agrees", "PICK", "Does the land owner agree?", { need: NOT_OWNER, opts: [O("yes", "Yes"), O("no", "No"), O("later", "I have not asked yet")], odd: (_, v) => v !== "yes" ? w("The farm can join only when the land owner agrees.") + " " + sure() : null })],
  [P("noc_sign", "SIGN", "Signature of the land owner", { need: a => NOT_OWNER(a) && a("noc_agrees") === "yes" })],
  [P("land_record_type", "LIST", "Name of the land record", { hint: "Choose it from the list. If it is not there, choose Other and write it.", opts: landRecords(a("state")) }),
    P("land_record_no", "TEXT", "Number of the land record", { hint: "Khasra, khata, khewat or plot number", max: 60 }), P("land_record_name", "TEXT", "Whose name is on the land record?", { max: 120 })],
  [P("land_record_photo", "PHOTO", "Photo of the land record")]];

/* ---------- 4 and 6: baseline survey and the survey at the end of the season ---------- */
const GREW = "{0}: which crops did you grow?", HOW = "Choose the crop, then its acres and its variety. You can add more than one crop.", GOT = "What was the yield of {0} from one acre?", USED = "Which fertilisers did you use?";
const fiveYearCrops = a => fiveYears(a).map(s => [crops("crops_" + s.id, s, GREW, HOW)]);
/** Every season of the last year is asked by itself. Nothing is taken over from the five years. */
const lastYearCrops = a => lastYear(a).flatMap(s => lastSeason(a, s));
const lastSeason = (a, s) => { const key = "last_" + s.id; return [[crops(key, s, GREW, HOW)], ...grown(a, key).flatMap(c => { const id = `${key}_${c}`, land = `${key}_a_${c}`, past = true;
  return [[head(a, key, c, s), date(id + "_sown", s, c, "When did you sow?", { past }), ...(RICE.has(c) ? [date(id + "_planted", s, c, "When did you transplant?", { after: [id + "_sown"], past })] : []), date(id + "_cut", s, c, "When did you harvest?", { after: [id + "_planted", id + "_sown"], past }), yieldOf(id + "_yield", c, cropName(a, key, c), land, GOT)],
    [head(a, key, c, s), feed(id + "_food", c, land, USED)]]; })]; };
/** The season has not started yet, so no answer is compulsory. */
const comingYearCrops = a => comingYear(a).flatMap(s => planSeason(a, s));
const planSeason = (a, s) => { const key = "crops_" + s.id; return [[crops(key, s, "{0}: which crops will you grow?", "Fill in only what you know today. You can leave everything empty.", false)], ...grown(a, key).flatMap(c => { const id = `plan_${s.id}_${c}`, land = `${key}_a_${c}`, rice = RICE.has(c), must = false;
  return [[head(a, key, c, s), date(id + "_planted", s, c, rice ? "When will you transplant?" : "When will you sow?", { must }), feed(id + "_food", c, land, "Which fertilisers will you use?", false)],
    [head(a, key, c, s), ...(rice ? [date(id + "_flower", s, c, "When will it flower?", { after: [id + "_planted"], must })] : []), date(id + "_cut", s, c, "When will you harvest?", { after: [id + "_flower", id + "_planted"], must }), yieldOf(id + "_yield", c, cropName(a, key, c), land, "What yield of {0} do you expect from one acre?", false)]]; })]; };
/** The survey at the end of the season is about the paddy season of this year, never about one that comes later. */
export const endSeason = a => When(Math.min(year(a), new Date().getFullYear()), "k");
/** Nothing is asked twice: what the baseline survey already has is only shown. A plan counts when the farmer says that the season went like it. */
const endOfSeason = a => { const s = endSeason(a), key = "end_" + s.id, was = "last_" + s.id, plan = "crops_" + s.id, done = true, told = (l, x = {}) => P("", "TOLD", "You have already told us this", { list: l.flat(), ...x }), grew = "When did it flower?";
  if (s.y < year(a) && a(was) !== "") { const more = grown(a, was).filter(c => RICE.has(c)).map(c => [head(a, was, c, s), date(`${key}_${c}_flower`, s, c, grew, { after: [`${was}_${c}_planted`, `${was}_${c}_sown`], done })]);
    return [[told(lastSeason(a, s), more.length ? {} : { hint: "There is nothing more to ask for this season." })], ...more]; }
  const planned = s.y === year(a) && grown(a, plan).length > 0, same = a(key + "_same");
  const first = [told(planSeason(a, s)), P(key + "_same", "YES", "Did the season go as you planned?", { hint: "If you tap Yes, we do not ask these things again." })];
  if (planned && !same) return [first];
  if (planned && same === "yes") return [first, ...grown(a, plan).flatMap(c => { const p = `plan_${s.id}_${c}`, id = `${key}_${c}`, land = `${plan}_a_${c}`, rice = RICE.has(c), gap = (k, q) => a(p + "_" + k) === "" ? [q] : [], had = k => [`${id}_${k}`, `${p}_${k}`];
    return [[...(rice ? [date(id + "_sown", s, c, "When did you sow?", { done }), ...gap("planted", date(id + "_planted", s, c, "When did you transplant?", { after: [id + "_sown"], done })), ...gap("flower", date(id + "_flower", s, c, grew, { after: had("planted"), done }))] : gap("planted", date(id + "_planted", s, c, "When did you sow?", { done }))), ...gap("cut", date(id + "_cut", s, c, "When did you harvest?", { after: [...had("flower"), ...had("planted"), id + "_sown"], done }))],
      gap("food", feed(id + "_food", c, land, USED)), gap("yield", yieldOf(id + "_yield", c, cropName(a, plan, c), land, GOT))].filter(l => l.length).map(l => [head(a, plan, c, s), ...l]); })];
  return [...(planned ? [first] : []), [crops(key, s, GREW, HOW)], ...grown(a, key).flatMap(c => { const id = `${key}_${c}`, land = `${key}_a_${c}`;
    return [[head(a, key, c, s), date(id + "_sown", s, c, "When did you sow?", { done }), ...(RICE.has(c) ? [date(id + "_planted", s, c, "When did you transplant?", { after: [id + "_sown"], done }), date(id + "_flower", s, c, grew, { after: [id + "_planted"], done })] : []), date(id + "_cut", s, c, "When did you harvest?", { after: [id + "_flower", id + "_sown"], done })],
      [head(a, key, c, s), feed(id + "_food", c, land, USED)],
      [head(a, key, c, s), yieldOf(id + "_yield", c, cropName(a, key, c), land, GOT)]]; })]; };

export const REGISTRATION = Sec("reg", "Registration", registration), PRE = Sec("pre", "Pre-enrollment", preEnrollment), PROJECT = Sec("project", "Project KYC", projectKyc), FARM = Sec("farm", "Farmer and Farm KYC", farmKyc);
export const FIVE = Sec("five", "Crops of the last 5 years", fiveYearCrops), LAST = Sec("last", "Last year", lastYearCrops), COMING = Sec("coming", "Coming year", comingYearCrops), END = Sec("end", "End of season survey", endOfSeason);
export const BASELINE = [FIVE, LAST, COMING];

/* ---------- 8: the AWD pipe and its readings ---------- */
/** The pipe is 30 cm long: 15 cm with holes in the soil, 15 cm above it. */
export const PIPE_CM = 30;
const pipeWork = () => [
  [P("pipe_note", "NOTE", "The AWD pipe")],
  [P("pipe_steps", "MANY", "Tick each step that you have done", { opts: [O("ready", "My pipe is 30 cm long and has holes in the lower half"), O("below", "15 cm of the pipe are in the soil"), O("above", "15 cm of the pipe are above the ground"), O("mud", "I have taken the mud out of the pipe")],
    wrong: (_, v) => v.split(",").length < 4 ? w("Do all the steps first. Then tick them.") : null })],
  [P("pipe", "PIN", "Where is your pipe?", { hint: "Stand next to the pipe and press the button, or tap its place on the map.", odd: (a, v) => { const f = spots(a("map")); return f.length > 2 && !inside(spots(v)[0], f) ? w("The pipe lies outside your field on the map.") + " " + sure() : null; } })]];
/** One reading. The answers r_... are a draft: after Submit they are kept in the list of readings. */
const oneReading = () => [
  [P("", "FIND", "Go to your pipe"), P("r_mud", "YES", "Did you take the mud out of the pipe?", { hint: "Do this before every reading.", wrong: (_, v) => v !== "yes" ? w("First take the mud out of the pipe.") : null })],
  [P("r_out", "NUM", "How many cm of the pipe are above the ground?", { hint: "Measure outside, from the ground to the top of the pipe, for example 14, 15 or 18 cm.", max: 4, wrong: (_, v) => num(v) > PIPE_CM ? w("The pipe is only 30 cm long.") : null, odd: (_, v) => num(v) < 10 || num(v) > 20 ? w("Usually 15 cm of the pipe are above the ground.") + " " + sure() : null })],
  [P("r_in", "NUM", "How many cm of water are in the pipe?", { hint: "Put the scale into the pipe, down to the bottom. Read the number where the water ends. Write 0 if there is no water.", max: 4, wrong: (_, v) => num(v) > PIPE_CM ? w("The pipe is only 30 cm long.") : null })],
  [P("r_photo", "PHOTO", "Photo of the scale inside the pipe")],
  [P("r_around", "PHOTO", "Photo of the field around the pipe", { hint: "You can leave this empty.", must: false }), P("r_note", "TEXT", "Do you want to add something?", { hint: "You can leave this empty.", must: false, max: 200 })],
  [P("r_gps", "WHERE", "The place of this reading", { hint: "Stay next to the pipe. The place is filled in by itself.", odd: (a, v) => { const p = spots(a("pipe"))[0], m = p ? metres(p, spots(v)[0]) : 0; return m > 50 ? say("You are {0} m away from the pipe.", Math.round(m)) + " " + sure() : null; } })]];
export const PIPE = Sec("pipe", "How to fix the AWD pipe", pipeWork), READ = Sec("read", "Take a reading", oneReading);
/** The readings of this farmer, the newest first: { at, start, farm, out, in, level, photo, around, gps, note, pipe }. */
export function readings(a) { try { return JSON.parse(a("readings") || "[]"); } catch { return []; } }
/** How many cm the water stands above the ground. Below the ground it is less than 0. */
export const waterLevel = (out, inner) => Math.round((inner - (PIPE_CM - out)) * 10) / 10;
export const levelText = r => r.in === 0 ? w("There is no water in the pipe.") : Math.abs(r.level) < .5 ? w("The water is level with the ground.") : say(r.level > 0 ? "The water is {0} cm above the ground." : "The water is {0} cm below the ground.", short(Math.abs(r.level)));
/** Safe AWD (International Rice Research Institute): water is given when it stands about 15 cm below the ground. */
export const advice = r => r.in === 0 || r.level <= -14 ? w("It is time to give water.") : w("You do not need to give water yet. When the paddy flowers, keep water in the field.");

/* ---------- what is asked, what is missing, what is open ---------- */
/** Something that is only shown, not asked. */
export const told = q => ["HEAD", "KNOWN", "NOTE", "FIND", "TOLD"].includes(q.kind);
export const asked = (p, a) => p.filter(q => q.need(a));
export const pages = (s, a) => s.all(a).filter(p => asked(p, a).length);
/** Why an answer cannot stay as it is, or null. */
export function wrong(q, a) { const v = a(q.id);
  if (told(q)) return null;
  if (!v) return q.must ? w("Please answer this.") : null;
  if (v.split(",").includes("other") && ["CROPS", "LIST"].includes(q.kind) && !a(q.id + "_other").trim()) return w("Write the name.");
  if (q.kind === "PHONE" && !PHONE.test(v)) return tenNumbers();
  if (["NUM", "AMOUNT", "COUNT"].includes(q.kind) && !(num(v) >= 0 && num(v) !== null)) return w("Write a number.");
  if (!covered(q, a)) return w("Cover the first 8 numbers and save the photo.");
  return q.wrong(a, v); }
/** The photo of an Aadhaar card counts only when its first 8 digits are covered. */
export const covered = (q, a) => !q.id.endsWith("id_photo") || a(q.id.replace("photo", "type")) !== "aadhaar" || a(q.id + "_cover") === "1";
export const missing = (s, a) => pages(s, a).reduce((n, p) => n + asked(p, a).filter(q => wrong(q, a) !== null).length, 0);
/** The first page of a section that still needs an answer, or 0. A page that is only to be read before it is shown too. */
export function firstOpen(s, a) { const all = pages(s, a); let i = Math.max(0, all.findIndex(p => asked(p, a).some(q => wrong(q, a) !== null))); while (i > 0 && asked(all[i - 1], a).every(told)) i--; return i; }
/** These answers stand alone: picking one of them takes the others away. */
const ALONE = ["none", "rain", "fallow", "dk"];
export function toggle(q, now, id) { const had = now.split(",").filter(Boolean), alone = q.id === "water" ? ALONE.filter(x => x !== "rain") : ALONE;
  const next = had.includes(id) ? had.filter(x => x !== id) : alone.includes(id) && q.id !== "water" ? [id] : [...had.filter(x => !alone.includes(x)), id];
  return q.opts.map(o => o.id).filter(x => next.includes(x)).join(","); }

/** Submitted, and still complete. */
export const full = (s, a) => a("done_" + s.id) !== "" && missing(s, a) === 0;
/** true: every part is open from the start, in any order. false: the parts open one after the other, for real farmers. */
export const DEMO = true;
/** The order when DEMO is false: the farm ID comes with the project KYC, after the whole KYC the baseline survey, the training and the measurement open, and the pipe comes before the readings. The adviser is always open. */
export function isOpen(id, a, all = DEMO) { const open = x => isOpen(x, a, all); if (all) return true; if (id === "read") return open("pipe") && full(PIPE, a);
  switch (id) { case "reg": case "adviser": return true; case "pre": return full(REGISTRATION, a); case "project": case "kyc": return full(PRE, a) && !ruledOut(a).length;
  case "farm": return open("project") && full(PROJECT, a) && a("consent") === "yes"; case "five": case "awd": case "pipe": case "measure": return open("farm") && full(FARM, a); case "last": return open("five") && full(FIVE, a);
  case "coming": return open("last") && full(LAST, a); case "end": return open("coming") && full(COMING, a); default: return false; } }

/** Why a field cannot join. These answers rule it out under the rice protocol of Isometric (irrigated fields only, paddy in the years before,
 *  no forest or wetland cleared in the last 10 years) and Verra VM0051 (AWD must be new). Everything that is only unclear stays open. */
export const ruledOut = a => [
  a("water") === "rain" && w("Your field gets only rain water. AWD needs a pump or a canal."),
  a("years") === "none" && w("No paddy was grown here in the last three years."),
  ["wild", "wet"].includes(a("before")) && w("This land was forest or wetland 10 years ago."),
  a("other") === "flag" && w("This land is already in another carbon project."),
  a("did_awd") === "yes" && w("AWD is already done on this land.")].filter(Boolean);

/* ---------- the farm ID ---------- */
const letters = s => s.normalize("NFD").toUpperCase().replace(/[^A-Z]/g, "");
const TITLES = ["S", "SH", "SHRI", "SMT", "SARDAR", "SARDARNI", "DR", "MR", "MRS", "MS"];
/** The same as on the phone: LA_PA_PA_GURSE_PLT_2001 = village, block, district, the first name and a number from the mobile number.
 *  The same farmer gets the same farm ID in the Android app and on the website. */
export function farmId(a, latin = s => s) { const two = s => (letters(latin(s)) + "XX").slice(0, 2);
  const first = latin(a("name")).split(/\s+/).map(letters).find(x => x && !TITLES.includes(x)) || "FARM";
  let n = 7; for (const c of a("phone")) n = (n * 31 + c.charCodeAt(0)) % 1000003;
  return `${two(a("village"))}_${two(a("block"))}_${two(a("district"))}_${first.slice(0, 5)}_PLT_${2001 + n % 7999}`; }

/* ---------- the field ---------- */
/** "30.1 76.2;30.2 76.2" as places. */
export const spots = v => v.split(";").map(x => x.split(" ").filter(Boolean).map(Number)).filter(x => x.length === 2 && x.every(Number.isFinite));
/** Places as metres from the first one. */
export function flat(l) { if (!l.length) return []; const [la, lo] = l[0], k = 111320 * Math.cos(la * Math.PI / 180); return l.map(p => [(p[1] - lo) * k, (la - p[0]) * 110540]); }
export const acres = p => Math.abs(p.reduce((s, [x, y], i) => { const [u, v] = p[(i + 1) % p.length]; return s + x * v - u * y; }, 0)) / 2 / 4046.86;
/** The way between two places in metres. */
export const metres = (p, q) => { const r = Math.PI / 180, x = (q[1] - p[1]) * r * Math.cos((p[0] + q[0]) / 2 * r), y = (q[0] - p[0]) * r; return Math.hypot(x, y) * 6371000; };
/** Is this place inside the field? */
export function inside([y, x], l) { let is = false; for (let i = 0, j = l.length - 1; i < l.length; j = i++) if (l[i][0] > y !== l[j][0] > y && x < (l[j][1] - l[i][1]) * (y - l[i][0]) / (l[j][0] - l[i][0]) + l[i][1]) is = !is; return is; }
/** Do two sides of the shape cross each other? */
export function crosses(p) { const n = p.length, side = (a, b, c) => (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
  for (let i = 0; i < n; i++) for (let j = i + 2; j < n; j++) { if (i === 0 && j === n - 1) continue; const a = p[i], b = p[i + 1], c = p[j], d = p[(j + 1) % n]; if (side(a, b, c) * side(a, b, d) < 0 && side(c, d, a) * side(c, d, b) < 0) return true; }
  return false; }

/* ---------- the texts to read. A lawyer must check them; the name of the project developer is still an empty line. ---------- */
const NOTES = {
  pipe_note: ["The AWD pipe is 30 cm long. The lower half has holes, the upper half has no holes.", "Put the half with the holes into the soil: 15 cm below the ground.", "The other half stays above the ground: 15 cm.", "Take the mud out of the pipe, down to the bottom. Then the pipe shows the water in the soil.", "Choose a place that is easy to reach, about 1 metre away from the bund."],
  carbon_note: ["You are joining an AWD project: Alternate Wetting and Drying. You will need to flood the field up to a maximum level, and then let the water go below the surface of the soil before you flood it again.", "It saves water. It saves electricity, and it reduces methane emissions from your field.", "Successfully implementing AWD can give you methane reduction credits that reward you with money.", "Joining this project is completely voluntary."],
  consent_note: ["We ask about you, your farm and your crops, and we mark your field on a map.", "During the season our team visits the field and measures the water.", "We use this information only for the project. Your name and your ID are kept private.", "The programme is completely voluntary."],
  agreement_note: ["This agreement is between you and ____________ (project developer).", "1. I join by my own choice and do AWD on the land in this form.", "2. AWD pipes, visits, measuring and photos are allowed on this land.", "3. The carbon credits of this land go to the project developer. The land joins no other carbon project.", "4. The project developer gives training and help, and pays me the agreed part of the money.", "5. What I have written here is true."],
  noc_note: ["I own this land. This land may join the AWD project.", "AWD pipes and visits of the team are allowed on it.", "The project money is paid as written in this form. I will not ask for anything more."],
};
export const note = id => NOTES[id].map(t => w(t));
