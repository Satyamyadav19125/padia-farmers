package earth.padiahorizon.farmer

/* A name in the letters of the chosen language. The name on the ID card stays as it was written; this is only for the screen, and the farmer can correct it.
   Everything is worked out on the phone: Latin letters -> Devanagari -> the other scripts, which are built the same way.
   MUTE stands after a consonant that is spoken without "a" but written without a sign in the north (Gurpreet); the scripts of the south write it. */
private const val MUTE = '\u0001'; private const val HALANT = '\u094D'
private val CONS = listOf("ksh" to "क्ष", "chh" to "छ", "kh" to "ख", "gh" to "घ", "ch" to "च", "jh" to "झ", "th" to "थ", "dh" to "ध", "ph" to "फ", "bh" to "भ", "sh" to "श", "gy" to "ज्ञ", "k" to "क", "g" to "ग", "c" to "क", "j" to "ज", "t" to "त", "d" to "द", "n" to "न", "p" to "प", "b" to "ब", "m" to "म", "y" to "य", "r" to "र", "l" to "ल", "v" to "व", "w" to "व", "s" to "स", "h" to "ह", "f" to "फ", "z" to "ज", "q" to "क", "x" to "क्स")
/** Sound, the sign after a consonant, the letter at the start. */
private val VOWELS = listOf(Triple("aa", "ा", "आ"), Triple("ai", "ै", "ऐ"), Triple("au", "ौ", "औ"), Triple("ee", "ी", "ई"), Triple("oo", "ू", "ऊ"), Triple("ou", "ू", "ऊ"), Triple("ei", "ी", "ई"), Triple("a", "", "अ"), Triple("i", "ि", "इ"), Triple("u", "ु", "उ"), Triple("e", "े", "ए"), Triple("o", "ो", "ओ"))
/** Common names, as they are really written. "~" at the end: the last letter is spoken with "a". "." : MUTE. */
private val KNOWN = ("singh सिंह,kaur कौर,kumar कुमार,kumari कुमारी,devi देवी,ram राम,rama रामा,sharma शर्मा,verma वर्मा,varma वर्मा,yadav यादव,patel पटेल,das दास,lal लाल,pal पाल,chand चंद,chandra चंद्र~,prasad प्रसाद,khan ख़ान,ali अली,mohammad मोहम्मद,mohammed मोहम्मद,begum बेगम,bibi बीबी,roy रॉय,ray राय,rai राय,reddy रेड्डी,rao राव,naidu नायडू,nair नायर,pillai पिल्लै,gupta गुप्ता,mishra मिश्रा,pandey पांडे,tiwari तिवारी,chaudhary चौधरी,choudhary चौधरी,chaudhari चौधरी,thakur ठाकुर,joshi जोशी,patil पाटिल,pawar पवार,jadhav जाधव,shinde शिंदे,gill गिल,sidhu सिद्धू,sandhu संधू,dhillon ढिल्लों,grewal ग्रेवाल,brar बराड़,bai बाई,ben बेन,bhai भाई," +
    "ajay अजय,vijay विजय,sanjay संजय,anil अनिल,sunil सुनील,suresh सुरेश,ramesh रमेश,mahesh महेश,rajesh राजेश,mukesh मुकेश,dinesh दिनेश,rakesh राकेश,ganesh गणेश,mohan मोहन,sohan सोहन,rohan रोहन,krishna कृष्ण~,krishan कृष्ण~,shyam श्याम,hari हरि,shiv शिव,raj राज,raja राजा,raju राजू,rani रानी,sunita सुनीता,anita अनीता,geeta गीता,gita गीता,sita सीता,seeta सीता,kavita कविता,savita सविता,lakshmi लक्ष्मी,laxmi लक्ष्मी,saraswati सरस्वती,parvati पार्वती,radha राधा,asha आशा,usha उषा,maya माया,kamla कमला,vimla विमला,santosh संतोष,ashok अशोक,arjun अर्जुन,arun अरुण,varun वरुण,amar अमर,amit अमित,sumit सुमित,rohit रोहित,mohit मोहित,rahul राहुल,deepak दीपक,vinod विनोद,pramod प्रमोद,manoj मनोज,naresh नरेश,mahendra महेंद्र~,rajendra राजेंद्र~,surendra सुरेंद्र~,narendra नरेंद्र~,dharmendra धर्मेंद्र~,jitendra जितेंद्र~,virendra वीरेंद्र~,harish हरीश,satish सतीश,jagdish जगदीश,balwant बलवंत,jaswant जसवंत,kulwant कुलवंत,satyam सत्यम,shivam शिवम,priya प्रिया,pooja पूजा,puja पूजा,neha नेहा,rekha रेखा,seema सीमा,meena मीना,rina रीना,aman अमन,karan करन,kiran किरण,suman सुमन,gopal गोपाल,balwinder बलविंदर,baldev बलदेव,gurdev गुरदेव,sukhdev सुखदेव,jagdev जगदेव,gurmeet गुरमीत,manmeet मनमीत,jaspal जसपाल,satpal सतपाल,gurdas गुरदास,farmer फार्मर")
    .split(",").associate { it.split(" ").let { (a, b) -> a to b } }
/** Names that one language writes in its own way. */
private val OWN = mapOf("singh" to mapOf("pa" to "ਸਿੰਘ", "bn" to "সিং", "as" to "সিং", "or" to "ସିଂହ", "ta" to "சிங்", "te" to "సింగ్", "kn" to "ಸಿಂಗ್", "ml" to "സിങ്", "mr" to "सिंग", "ur" to "سنگھ"), "kaur" to mapOf("ur" to "کور"), "khan" to mapOf("ur" to "خان"), "ali" to mapOf("ur" to "علی"), "mohammad" to mapOf("ur" to "محمد"), "mohammed" to mapOf("ur" to "محمد"), "begum" to mapOf("ur" to "بیگم"))
private val BLOCK = mapOf("bn" to 0x0980, "as" to 0x0980, "pa" to 0x0A00, "gu" to 0x0A80, "or" to 0x0B00, "ta" to 0x0B80, "te" to 0x0C00, "kn" to 0x0C80, "ml" to 0x0D00)
private val SOUTH = setOf("ta", "te", "kn", "ml")
private fun cons(c: Char) = c in 'क'..'ह'

/** One word in Latin letters, as Devanagari. */
private fun toHindi(word: String, part: Boolean = false): String { val w = word.lowercase(); KNOWN[w]?.let { return if (it.endsWith("~")) it.dropLast(1) else if (cons(it.last())) it + MUTE else it }
    for ((end, own) in listOf("preet" to "प्रीत", "jeet" to "जीत", "jit" to "जीत", "deep" to "दीप", "winder" to "विंदर", "inder" to "िंदर", "indar" to "िंदर", "want" to "वंत", "pal" to "पाल", "nath" to "नाथ", "das" to "दास", "endra" to "ेंद्र", "bhai" to "भाई", "ben" to "बेन")) if (w.length > end.length + 1 && w.endsWith(end) && (own[0] !in "िे" || w[w.length - end.length - 1] !in "aeiou")) { val first = toHindi(w.dropLast(end.length), true).let { if (own[0] in "िे") it.trimEnd(MUTE) else it }; return first + own + if (end == "endra") "" else MUTE }
    val out = StringBuilder(); var i = 0; var after = false   // after: the last thing written was a consonant without its vowel yet
    val beats = Regex("[aeiou]+").findAll(w).count()
    while (i < w.length) { val v = VOWELS.firstOrNull { w.startsWith(it.first, i) }; val end = i + (v?.first?.length ?: 0) == w.length
        if (v != null) { val s = v.first; val long = s == "a" && after && ((end && beats > 1) || (beats == 1 && !end && !part) || (beats == 2 && i == Regex("[aeiou]").find(w)!!.range.first && w.endsWith("a") && i + 3 == w.length))
            out.append(if (!after) (if (s == "a" && end) "आ" else v.third) else if (long) "ा" else if (end && s == "i") "ी" else if (end && s == "u") "ू" else v.second); after = false; i += s.length; continue }
        if (w[i] == 'y' && i == w.lastIndex && after) { out.append("ी"); after = false; i++; continue }
        val c = CONS.firstOrNull { w.startsWith(it.first, i) }; if (c == null) { if (after) out.append(MUTE); after = false; out.append(w[i++]); continue }
        val twin = i + 1 < w.length && w[i] == w[i + 1] && c.first.length == 1 && w[i] !in "aeiou"
        val next = i + c.first.length < w.length && w[i + c.first.length] !in "aeiouyhrvw"
        if (after) out.append(if (c.first in setOf("r", "y") || twin || out.last() in "सश") HALANT else MUTE)
        if ((c.first == "n" || c.first == "m") && next && !twin && out.isNotEmpty()) { out.append("ं"); after = false } else { out.append(c.second); after = true }
        i += c.first.length }
    if (after) out.append(MUTE); return out.toString() }

/** Letters with a dot, without it. */
private val PLAIN = mapOf('\u0929' to 'न', '\u0931' to 'र', '\u0934' to 'ळ', '\u0958' to 'क', '\u0959' to 'ख', '\u095A' to 'ग', '\u095B' to 'ज', '\u095C' to 'ड', '\u095D' to 'ढ', '\u095E' to 'फ', '\u095F' to 'य')
private val LETTERS = mapOf('क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "n", 'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "n", 'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n", 'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n", 'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m", 'य' to "y", 'र' to "r", 'ल' to "l", 'ळ' to "l", 'व' to "v", 'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h",
    'ा' to "a", 'ि' to "i", 'ी' to "i", 'ु' to "u", 'ू' to "u", 'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au", 'ॉ' to "o", 'अ' to "a", 'आ' to "a", 'इ' to "i", 'ई' to "i", 'उ' to "u", 'ऊ' to "u", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au", 'ं' to "n", 'ँ' to "n")
/** A word of any Indian script, moved into Devanagari. */
private fun home(s: String) = s.map { c -> val b = BLOCK.values.firstOrNull { c.code in it until it + 0x80 }; when { c == '\u0A70' -> 'ं'; c == '\u0A71' -> MUTE; c == '\u09F0' -> 'र'; c == '\u09F1' -> 'व'; b == null -> c; else -> (c.code - b + 0x0900).toChar() } }.joinToString("").replace("$MUTE", "")
private fun toLatin(word: String): String { val s = home(word).filter { it != '\u093C' }.map { PLAIN[it] ?: it }.joinToString(""); KNOWN.entries.firstOrNull { it.value.trimEnd('~') == s || (it.key == "singh" && s in setOf("सिंघ", "सिंग")) }?.let { return it.key.replaceFirstChar(Char::uppercase) }
    val out = StringBuilder(); var cut = false; s.forEachIndexed { i, c -> if (c != HALANT) { out.append(LETTERS[c] ?: "$c"); val n = s.getOrNull(i + 1)
        if (cons(c) && n != null && (cons(n) || n == 'ं')) { val mute = i > 0 && !cut && s[i - 1] != HALANT && cons(n) && i + 2 < s.length; if (!mute) out.append("a"); cut = mute } else cut = false } }
    return out.toString().replaceFirstChar(Char::uppercase) }

private fun toUrdu(s: String): String { val m = mapOf('क' to "ک", 'ख' to "کھ", 'ग' to "گ", 'घ' to "گھ", 'च' to "چ", 'छ' to "چھ", 'ज' to "ج", 'झ' to "جھ", 'ट' to "ٹ", 'ठ' to "ٹھ", 'ड' to "ڈ", 'ढ' to "ڈھ", 'ण' to "ن", 'त' to "ت", 'थ' to "تھ", 'द' to "د", 'ध' to "دھ", 'न' to "ن", 'प' to "پ", 'फ' to "پھ", 'ब' to "ب", 'भ' to "بھ", 'म' to "م", 'य' to "ی", 'र' to "ر", 'ल' to "ل", 'व' to "و", 'श' to "ش", 'ष' to "ش", 'स' to "س", 'ह' to "ہ", 'ञ' to "ن", 'ङ' to "ن",
        'ा' to "ا", 'ी' to "ی", 'ू' to "و", 'ृ' to "ر", 'ो' to "و", 'ौ' to "و", 'ॉ' to "ا", 'अ' to "ا", 'आ' to "آ", 'इ' to "ا", 'ई' to "ای", 'उ' to "ا", 'ऊ' to "او", 'ए' to "ای", 'ऐ' to "ای", 'ओ' to "او", 'औ' to "او", 'ं' to "ن")
    val t = s.filter { it != MUTE }; return t.mapIndexed { i, c -> if (c == 'े' || c == 'ै') (if (i == t.lastIndex) "ے" else "ی") else if (c in "िु़$HALANT") "" else m[c] ?: "$c" }.joinToString("") }

/** Devanagari in the letters of another language. */
private fun moved(s0: String, to: String): String { if (to == "hi" || to == "mr") return s0.filter { it != MUTE }; if (to == "ur") return toUrdu(s0); val b = BLOCK[to] ?: return s0
    var s = s0.map { PLAIN[it] ?: it }.joinToString("").replace("\u093C", "").replace('ॉ', 'ा').replace("$MUTE", if (to in SOUTH) "$HALANT" else "")
    if (to == "pa") s = Regex("$HALANT(?![रहव])").replace(Regex("मम|म${HALANT}म").replace(Regex("([कगचजटडतदपबलस])$HALANT\\1").replace(s) { "\u0002" + it.groupValues[1] }, "ंम"), "").replace("ृ", "्रि").replace('ष', 'श')
    if (to in setOf("bn", "as", "or", "ml")) s = Regex("ं([क-म])").replace(s) { val n = it.groupValues[1]; (when (n[0]) { in 'क'..'ङ' -> "ङ"; in 'च'..'ञ' -> "ञ"; in 'ट'..'ण' -> "ण"; in 'त'..'न' -> "न"; else -> "म" }) + HALANT + n }
    if (to == "ta") { s = s.replace("ृ", "्रु"); s = Regex("[खगघछझठडढथदधफबभश]").replace(s) { mapOf('ख' to "क", 'ग' to "क", 'घ' to "क", 'छ' to "च", 'झ' to "ज", 'ठ' to "ट", 'ड' to "ट", 'ढ' to "ट", 'थ' to "त", 'द' to "त", 'ध' to "त", 'फ' to "प", 'ब' to "प", 'भ' to "प", 'श' to "ष")[it.value[0]]!! }
        s = Regex("ं(.?)").replace(s) { val n = it.groupValues[1]; (when (n) { "क" -> "ङ"; "च", "ज" -> "ञ"; "ट" -> "ण"; "त" -> "न"; "प" -> "म"; else -> "न" }) + HALANT + n } }
    val out = StringBuilder(); s.forEachIndexed { i, c -> val first = i == 0 || !(s[i - 1].isLetter() || s[i - 1] in '\u0900'..'\u097F')
        out.append(when { c == '\u0002' -> "ੱ"; c !in '\u0901'..'\u0963' -> "$c"; c == 'व' && to == "bn" -> "ব"; c == 'व' && to == "as" -> "ৱ"; c == 'व' && to == "or" -> "ୱ"; c == 'र' && to == "as" -> "ৰ"; c == 'य' && !first && to in setOf("bn", "as") && s[i - 1] != HALANT -> "য়"; c == 'य' && !first && to == "or" -> "ୟ"
            c == 'ं' && to == "pa" && i > 0 && (cons(s[i - 1]) || s[i - 1] in "िुू") -> "ੰ"; to == "ta" && c == 'न' && !first && s.getOrNull(i + 1).let { it != HALANT || s.getOrNull(i + 2) != 'त' } -> "ன"; else -> "${(c.code - 0x0900 + b).toChar()}" }) }
    var r = out.toString(); if (to == "ml") r = r.replace(Regex("ര്(?![യവ])"), "ർ"); if (to == "ml") r = Regex("([നരലണ])്(?=\\s|$)").replace(r) { mapOf("ന" to "ൻ", "ര" to "ർ", "ല" to "ൽ", "ണ" to "ൺ")[it.groupValues[1]]!! }
    return r }

private fun inLatin(s: String) = s.all { it.code < 592 }
private fun script(s: String): String? = s.firstOrNull { it.isLetter() }?.let { c -> if (c.code < 592) "en" else if (c in '\u0900'..'\u097F') "hi" else if (c in '\u0600'..'\u06FF') "ur" else BLOCK.entries.firstOrNull { c.code in it.value until it.value + 0x80 }?.key }
/** Is this name already in the letters of the language? */
fun written(name: String, to: String): Boolean { val s = script(name) ?: return true; return s == to || (s == "hi" && to == "mr") || (s == "bn" && to == "as") }
/** The name in the letters of the language. */
fun nameIn(name: String, to: String): String = if (written(name, to) || script(name) == "ur") name else name.split(" ").joinToString(" ") { x -> if (x.isEmpty()) x else if (to == "en") toLatin(x) else OWN[if (inLatin(x)) x.lowercase() else toLatin(x).lowercase()]?.get(to) ?: moved(if (inLatin(x)) toHindi(x) else home(x).let { h -> if (cons(h.last())) h + MUTE else h }, to) }
/** Any Indian script in Devanagari, so that a Hindi voice can read it when the phone has no voice for the language. */
fun forHindiVoice(s: String) = home(s)
