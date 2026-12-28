/* A name in the letters of the chosen language. The same rules as in Names.kt of the Android app; the tables are taken from there.
   Latin letters -> Devanagari -> the other scripts, which are built the same way.
   MUTE stands after a consonant that is spoken without "a" but written without a sign in the north (Gurpreet); the scripts of the south write it. */
const MUTE = "\u0001", HALANT = "\u094D";
const CONS = [["ksh","क्ष"],["chh","छ"],["kh","ख"],["gh","घ"],["ch","च"],["jh","झ"],["th","थ"],["dh","ध"],["ph","फ"],["bh","भ"],["sh","श"],["gy","ज्ञ"],["k","क"],["g","ग"],["c","क"],["j","ज"],["t","त"],["d","द"],["n","न"],["p","प"],["b","ब"],["m","म"],["y","य"],["r","र"],["l","ल"],["v","व"],["w","व"],["s","स"],["h","ह"],["f","फ"],["z","ज"],["q","क"],["x","क्स"]];
/** Sound, the sign after a consonant, the letter at the start. */
const VOWELS = [["aa","ा","आ"],["ai","ै","ऐ"],["au","ौ","औ"],["ee","ी","ई"],["oo","ू","ऊ"],["ou","ू","ऊ"],["ei","ी","ई"],["a","","अ"],["i","ि","इ"],["u","ु","उ"],["e","े","ए"],["o","ो","ओ"]];
/** Common names, as they are really written. "~" at the end: the last letter is spoken with "a". */
const KNOWN = Object.fromEntries("singh सिंह,kaur कौर,kumar कुमार,kumari कुमारी,devi देवी,ram राम,rama रामा,sharma शर्मा,verma वर्मा,varma वर्मा,yadav यादव,patel पटेल,das दास,lal लाल,pal पाल,chand चंद,chandra चंद्र~,prasad प्रसाद,khan ख़ान,ali अली,mohammad मोहम्मद,mohammed मोहम्मद,begum बेगम,bibi बीबी,roy रॉय,ray राय,rai राय,reddy रेड्डी,rao राव,naidu नायडू,nair नायर,pillai पिल्लै,gupta गुप्ता,mishra मिश्रा,pandey पांडे,tiwari तिवारी,chaudhary चौधरी,choudhary चौधरी,chaudhari चौधरी,thakur ठाकुर,joshi जोशी,patil पाटिल,pawar पवार,jadhav जाधव,shinde शिंदे,gill गिल,sidhu सिद्धू,sandhu संधू,dhillon ढिल्लों,grewal ग्रेवाल,brar बराड़,bai बाई,ben बेन,bhai भाई,ajay अजय,vijay विजय,sanjay संजय,anil अनिल,sunil सुनील,suresh सुरेश,ramesh रमेश,mahesh महेश,rajesh राजेश,mukesh मुकेश,dinesh दिनेश,rakesh राकेश,ganesh गणेश,mohan मोहन,sohan सोहन,rohan रोहन,krishna कृष्ण~,krishan कृष्ण~,shyam श्याम,hari हरि,shiv शिव,raj राज,raja राजा,raju राजू,rani रानी,sunita सुनीता,anita अनीता,geeta गीता,gita गीता,sita सीता,seeta सीता,kavita कविता,savita सविता,lakshmi लक्ष्मी,laxmi लक्ष्मी,saraswati सरस्वती,parvati पार्वती,radha राधा,asha आशा,usha उषा,maya माया,kamla कमला,vimla विमला,santosh संतोष,ashok अशोक,arjun अर्जुन,arun अरुण,varun वरुण,amar अमर,amit अमित,sumit सुमित,rohit रोहित,mohit मोहित,rahul राहुल,deepak दीपक,vinod विनोद,pramod प्रमोद,manoj मनोज,naresh नरेश,mahendra महेंद्र~,rajendra राजेंद्र~,surendra सुरेंद्र~,narendra नरेंद्र~,dharmendra धर्मेंद्र~,jitendra जितेंद्र~,virendra वीरेंद्र~,harish हरीश,satish सतीश,jagdish जगदीश,balwant बलवंत,jaswant जसवंत,kulwant कुलवंत,satyam सत्यम,shivam शिवम,priya प्रिया,pooja पूजा,puja पूजा,neha नेहा,rekha रेखा,seema सीमा,meena मीना,rina रीना,aman अमन,karan करन,kiran किरण,suman सुमन,gopal गोपाल,balwinder बलविंदर,baldev बलदेव,gurdev गुरदेव,sukhdev सुखदेव,jagdev जगदेव,gurmeet गुरमीत,manmeet मनमीत,jaspal जसपाल,satpal सतपाल,gurdas गुरदास,farmer फार्मर".split(",").map(x => x.split(" ")));
/** Names that one language writes in its own way. */
const OWN = {"singh":{"pa":"ਸਿੰਘ","bn":"সিং","as":"সিং","or":"ସିଂହ","ta":"சிங்","te":"సింగ్","kn":"ಸಿಂಗ್","ml":"സിങ്","mr":"सिंग","ur":"سنگھ"},"kaur":{"ur":"کور"},"khan":{"ur":"خان"},"ali":{"ur":"علی"},"mohammad":{"ur":"محمد"},"mohammed":{"ur":"محمد"},"begum":{"ur":"بیگم"}};
const ENDS = [["preet","प्रीत"],["jeet","जीत"],["jit","जीत"],["deep","दीप"],["winder","विंदर"],["inder","िंदर"],["indar","िंदर"],["want","वंत"],["pal","पाल"],["nath","नाथ"],["das","दास"],["endra","ेंद्र"],["bhai","भाई"],["ben","बेन"]];
/** Letters with a dot, without it. */
const PLAIN = {"ऩ":"न","ऱ":"र","ऴ":"ळ","क़":"क","ख़":"ख","ग़":"ग","ज़":"ज","ड़":"ड","ढ़":"ढ","फ़":"फ","य़":"य"};
const LETTERS = {"क":"k","ख":"kh","ग":"g","घ":"gh","ङ":"n","च":"ch","छ":"chh","ज":"j","झ":"jh","ञ":"n","ट":"t","ठ":"th","ड":"d","ढ":"dh","ण":"n","त":"t","थ":"th","द":"d","ध":"dh","न":"n","प":"p","फ":"ph","ब":"b","भ":"bh","म":"m","य":"y","र":"r","ल":"l","ळ":"l","व":"v","श":"sh","ष":"sh","स":"s","ह":"h","ा":"a","ि":"i","ी":"i","ु":"u","ू":"u","ृ":"ri","े":"e","ै":"ai","ो":"o","ौ":"au","ॉ":"o","अ":"a","आ":"a","इ":"i","ई":"i","उ":"u","ऊ":"u","ए":"e","ऐ":"ai","ओ":"o","औ":"au","ं":"n","ँ":"n"};
const URDU = {"क":"ک","ख":"کھ","ग":"گ","घ":"گھ","च":"چ","छ":"چھ","ज":"ج","झ":"جھ","ट":"ٹ","ठ":"ٹھ","ड":"ڈ","ढ":"ڈھ","ण":"ن","त":"ت","थ":"تھ","द":"د","ध":"دھ","न":"ن","प":"پ","फ":"پھ","ब":"ب","भ":"بھ","म":"م","य":"ی","र":"ر","ल":"ل","व":"و","श":"ش","ष":"ش","स":"س","ह":"ہ","ञ":"ن","ङ":"ن","ा":"ا","ी":"ی","ू":"و","ृ":"ر","ो":"و","ौ":"و","ॉ":"ا","अ":"ا","आ":"آ","इ":"ا","ई":"ای","उ":"ا","ऊ":"او","ए":"ای","ऐ":"ای","ओ":"او","औ":"او","ं":"ن"};
const TAMIL = {"ख":"क","ग":"क","घ":"क","छ":"च","झ":"ज","ठ":"ट","ड":"ट","ढ":"ट","थ":"त","द":"त","ध":"त","फ":"प","ब":"प","भ":"प","श":"ष"};
const BLOCK = { bn: 0x0980, as: 0x0980, pa: 0x0A00, gu: 0x0A80, or: 0x0B00, ta: 0x0B80, te: 0x0C00, kn: 0x0C80, ml: 0x0D00 };
const SOUTH = ["ta", "te", "kn", "ml"];
const cons = c => c >= "क" && c <= "ह", between = (c, a, b) => c !== undefined && c >= a && c <= b;
const cap = s => s && s[0].toUpperCase() + s.slice(1);
const isLetter = c => c !== undefined && /\p{L}/u.test(c);

/** One word in Latin letters, as Devanagari. */
function toHindi(word, part = false) { const x = word.toLowerCase(), k = KNOWN[x]; if (k) return k.endsWith("~") ? k.slice(0, -1) : cons(k.at(-1)) ? k + MUTE : k;
  for (const [end, own] of ENDS) { const sign = "िे".includes(own[0]); if (x.length > end.length + 1 && x.endsWith(end) && (!sign || !"aeiou".includes(x[x.length - end.length - 1]))) { let first = toHindi(x.slice(0, -end.length), true); if (sign) while (first.endsWith(MUTE)) first = first.slice(0, -1); return first + own + (end === "endra" ? "" : MUTE); } }
  let out = "", i = 0, after = false;   // after: the last thing written was a consonant without its vowel yet
  const beats = (x.match(/[aeiou]+/g) || []).length, firstVowel = x.search(/[aeiou]/);
  while (i < x.length) { const v = VOWELS.find(t => x.startsWith(t[0], i));
    if (v) { const s = v[0], end = i + s.length === x.length, long = s === "a" && after && ((end && beats > 1) || (beats === 1 && !end && !part) || (beats === 2 && i === firstVowel && x.endsWith("a") && i + 3 === x.length));
      out += !after ? (s === "a" && end ? "आ" : v[2]) : long ? "ा" : end && s === "i" ? "ी" : end && s === "u" ? "ू" : v[1]; after = false; i += s.length; continue; }
    if (x[i] === "y" && i === x.length - 1 && after) { out += "ी"; after = false; i++; continue; }
    const c = CONS.find(t => x.startsWith(t[0], i)); if (!c) { if (after) out += MUTE; after = false; out += x[i++]; continue; }
    const twin = i + 1 < x.length && x[i] === x[i + 1] && c[0].length === 1 && !"aeiou".includes(x[i]);
    const next = i + c[0].length < x.length && !"aeiouyhrvw".includes(x[i + c[0].length]);
    if (after) out += c[0] === "r" || c[0] === "y" || twin || "सश".includes(out.at(-1)) ? HALANT : MUTE;
    if ((c[0] === "n" || c[0] === "m") && next && !twin && out) { out += "ं"; after = false; } else { out += c[1]; after = true; }
    i += c[0].length; }
  return after ? out + MUTE : out; }

/** A word of any Indian script, moved into Devanagari. */
const home = s => [...s].map(c => { const n = c.codePointAt(0), b = Object.values(BLOCK).find(b => n >= b && n < b + 0x80); return c === "\u0A70" ? "ं" : c === "\u0A71" ? MUTE : c === "\u09F0" ? "र" : c === "\u09F1" ? "व" : b === undefined ? c : String.fromCharCode(n - b + 0x0900); }).join("").replaceAll(MUTE, "");
function toLatin(word) { const s = [...home(word)].filter(c => c !== "\u093C").map(c => PLAIN[c] || c).join("");
  const k = Object.entries(KNOWN).find(([k, v]) => v.replace(/~+$/, "") === s || (k === "singh" && ["सिंघ", "सिंग"].includes(s))); if (k) return cap(k[0]);
  let out = "", cut = false; [...s].forEach((c, i) => { if (c === HALANT) return; out += LETTERS[c] || c; const n = s[i + 1];
    if (cons(c) && n && (cons(n) || n === "ं")) { const mute = i > 0 && !cut && s[i - 1] !== HALANT && cons(n) && i + 2 < s.length; if (!mute) out += "a"; cut = mute; } else cut = false; });
  return cap(out); }
function toUrdu(s) { const t = [...s].filter(c => c !== MUTE); return t.map((c, i) => c === "े" || c === "ै" ? (i === t.length - 1 ? "ے" : "ی") : "िु़".includes(c) || c === HALANT ? "" : URDU[c] ?? c).join(""); }

/** Devanagari in the letters of another language. */
function moved(s0, to) { if (to === "hi" || to === "mr") return s0.replaceAll(MUTE, ""); if (to === "ur") return toUrdu(s0); const b = BLOCK[to]; if (!b) return s0;
  let s = [...s0].map(c => PLAIN[c] || c).join("").replaceAll("\u093C", "").replaceAll("ॉ", "ा").replaceAll(MUTE, SOUTH.includes(to) ? HALANT : "");
  if (to === "pa") s = s.replace(/([कगचजटडतदपबलस])\u094D\1/g, "\u0002$1").replace(/मम|म\u094Dम/g, "ंम").replace(/\u094D(?![रहव])/g, "").replaceAll("ृ", "्रि").replaceAll("ष", "श");
  if (["bn", "as", "or", "ml"].includes(to)) s = s.replace(/ं([क-म])/g, (_, n) => (between(n, "क", "ङ") ? "ङ" : between(n, "च", "ञ") ? "ञ" : between(n, "ट", "ण") ? "ण" : between(n, "त", "न") ? "न" : "म") + HALANT + n);
  if (to === "ta") s = s.replaceAll("ृ", "्रु").replace(/[खगघछझठडढथदधफबभश]/g, c => TAMIL[c]).replace(/ं(.?)/g, (_, n) => ({ "क": "ङ", "च": "ञ", "ज": "ञ", "ट": "ण", "त": "न", "प": "म" }[n] || "न") + HALANT + n);
  let r = [...s].map((c, i) => { const p = s[i - 1], first = i === 0 || !(isLetter(p) || between(p, "\u0900", "\u097F"));
    if (c === "\u0002") return "ੱ"; if (!between(c, "\u0901", "\u0963")) return c;
    if (c === "व") { const o = { bn: "ব", as: "ৱ", or: "ୱ" }[to]; if (o) return o; }
    if (c === "र" && to === "as") return "ৰ"; if (c === "य" && !first && (to === "bn" || to === "as") && p !== HALANT) return "য়"; if (c === "य" && !first && to === "or") return "ୟ";
    if (c === "ं" && to === "pa" && i > 0 && (cons(p) || "िुू".includes(p))) return "ੰ";
    if (to === "ta" && c === "न" && !first && (s[i + 1] !== HALANT || s[i + 2] !== "त")) return "ன";
    return String.fromCharCode(c.charCodeAt(0) - 0x0900 + b); }).join("");
  if (to === "ml") r = r.replace(/ര്(?![യവ])/g, "ർ").replace(/([നരലണ])്(?=\s|$)/g, (_, c) => ({ "ന": "ൻ", "ര": "ർ", "ല": "ൽ", "ണ": "ൺ" }[c]));
  return r; }

const inLatin = s => [...s].every(c => c.codePointAt(0) < 592);
function script(s) { const c = [...s].find(isLetter); if (!c) return null; const n = c.codePointAt(0); return n < 592 ? "en" : n >= 0x900 && n <= 0x97F ? "hi" : n >= 0x600 && n <= 0x6FF ? "ur" : Object.keys(BLOCK).find(k => n >= BLOCK[k] && n < BLOCK[k] + 0x80); }
/** Is this name already in the letters of the language? */
export function written(name, to) { const s = script(name); return s === null || s === to || (s === "hi" && to === "mr") || (s === "bn" && to === "as"); }
/** The name in the letters of the language. */
export function nameIn(name, to) { if (written(name, to) || script(name) === "ur") return name;
  return name.split(" ").map(x => { if (!x) return x; if (to === "en") return toLatin(x); const key = (inLatin(x) ? x : toLatin(x)).toLowerCase(); if (OWN[key]?.[to]) return OWN[key][to];
    const h = inLatin(x) ? toHindi(x) : home(x); return moved(!inLatin(x) && cons(h.at(-1)) ? h + MUTE : h, to); }).join(" "); }
/** Any Indian script in Devanagari, so that a Hindi voice can read it when there is no voice for the language. */
export const forHindiVoice = home;
