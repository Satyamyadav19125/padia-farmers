package earth.padiahorizon.farmer

import java.util.Calendar
import java.util.TimeZone

/* All questions of Padia Farmers, in order, as data. The farmer answers them alone, so the words are short and simple.
   The pages are in ProjectPages.kt. In the store every answer has "p." in front of its name. */
/** HEAD: a heading. KNOWN: what is already known about the farmer. COUNT: a number with plus and minus. CROPS: the crops of one season, each with its acres and its variety. FOOD: the fertilisers of a crop, each with the bags and the weight of a bag. PIN: the place of the pipe on the map. FIND: the way to the pipe. WHERE: the place of a reading, filled in by itself. TOLD: what was already answered in another part. */
enum class K { HEAD, KNOWN, NOTE, PICK, MANY, YES, TEXT, PHONE, NUM, COUNT, AMOUNT, FOOD, DATE, LIST, CROPS, PLACE, MAP, PHOTO, SIGN, PIN, FIND, WHERE, TOLD }

/** The answers. An answer that is not given is "". */
typealias A = (String) -> String

private val ALWAYS: (A) -> Boolean = { true }
private val FINE: (A, String) -> String? = { _, _ -> null }

/** One question. of: what stands in {0}, {1}. land: the answer with the acres of this crop. need: when it is asked. wrong: the answer is not possible. odd: the answer is unusual and has to be confirmed. */
class P(val id: String, val kind: K, private val en: String, private val hi: String, private val hintEn: String = "", private val hintHi: String = "",
        val opts: List<O> = emptyList(), val units: List<Unit1> = emptyList(), val max: Int = 80, val digits: Boolean = false, val must: Boolean = true, private val of: List<Any> = emptyList(), private val hintOf: List<Any> = emptyList(), val on: When? = null, val land: String = "", val list: List<P> = emptyList(),
        val need: (A) -> Boolean = ALWAYS, val wrong: (A, String) -> String? = FINE, val odd: (A, String) -> String? = FINE) {
    val text get() = say(en, hi, *of.toTypedArray()); val hint get() = if (hintOf.any { it == "" }) "" else say(hintEn, hintHi, *hintOf.toTypedArray())
}
/** A unit. k: how much one of it is, in the unit that is compared. */
class Unit1(val id: String, private val en: String, private val hi: String, val k: Double) { val text get() = w(en, hi) }
/** The questions that stand together on one page. */
class Page(val qs: List<P>) { constructor(vararg q: P) : this(q.toList()) }
class Sec(val id: String, private val en: String, private val hi: String, val icon: String, val all: (A) -> List<Page>) { val text get() = w(en, hi) }

/* ---------- time ---------- */
private const val DAYMS = 86_400_000L
private fun utc() = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
/** A date is kept as 2026-12-27. */
fun dayOf(s: String): Long? = Regex("(\\d{4})-(\\d{2})-(\\d{2})").matchEntire(s)?.destructured?.let { (y, m, d) -> utc().apply { clear(); set(y.toInt(), m.toInt() - 1, d.toInt()) }.timeInMillis / DAYMS }
fun today(): Long = Calendar.getInstance().let { c -> utc().apply { clear(); set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)) }.timeInMillis / DAYMS }
/** The year of the next main paddy season: from October on it is next year. */
fun baseYear(c: Calendar = Calendar.getInstance()) = c.get(Calendar.YEAR) + if (c.get(Calendar.MONTH) >= Calendar.OCTOBER) 1 else 0
/** The project year of this farmer. It is fixed when the registration is complete, so the survey at the end is about the same season. */
fun year(a: A) = a("base_year").toIntOrNull() ?: baseYear()
/** One season. y is the year in which it is harvested: the Rabi harvested in 2026 is Rabi 2025-26. s: k = Kharif, r = Rabi, z = Zaid. */
class When(val y: Int, val s: Char) { val id = "${y}_$s"
    private val name get() = if (s == 'r') "${y - 1}-${"%02d".format(java.util.Locale.ENGLISH, y % 100)}" else "$y"
    val text get() = when (s) { 'k' -> say("Kharif {0}", "खरीफ़ {0}", name); 'r' -> say("Rabi {0}", "रबी {0}", name); else -> say("Zaid {0}", "ज़ायद {0}", name) }
    val months get() = when (s) { 'k' -> w("June to October", "जून से अक्टूबर"); 'r' -> w("November to April", "नवंबर से अप्रैल"); else -> w("March to June", "मार्च से जून") }
    /** The first and the last usual day, and the date where the calendar opens. */
    fun fits(day: Long) = day in (if (s == 'k') dayOf("$y-04-01")!!..dayOf("$y-12-31")!! else if (s == 'r') dayOf("${y - 1}-09-01")!!..dayOf("$y-06-30")!! else dayOf("$y-01-01")!!..dayOf("$y-08-31")!!)
    fun opens(end: Boolean, mid: Boolean) = when (s) { 'k' -> if (end) Triple(y, 10, 15) else if (mid) Triple(y, 9, 1) else Triple(y, 6, 15); 'r' -> if (end) Triple(y, 4, 15) else Triple(y - 1, 11, 5); else -> if (end) Triple(y, 6, 10) else Triple(y, 3, 15) }
}
fun fiveYears(a: A) = (1..5).flatMap { ago -> "krz".map { When(year(a) - ago, it) } }
fun lastYear(a: A) = "krz".map { When(year(a) - 1, it) }
fun comingYear(a: A) = listOf(When(year(a), 'k'), When(year(a) + 1, 'r'), When(year(a) + 1, 'z'))

/* ---------- lists ---------- */
private val OTHER = O("other", "Other", "अन्य")
private val DK = O("dk", "I don’t know", "पता नहीं")
private val NONE = O("fallow", "No crop", "कोई फ़सल नहीं")
private val PADDY = O("paddy", "Paddy", "धान"); private val BASMATI = O("basmati", "Basmati paddy", "बासमती धान"); private val MAIZE = O("maize", "Maize", "मक्का"); private val PULSES = O("pulses", "Pulses", "दालें"); private val VEG = O("vegetables", "Vegetables", "सब्ज़ियाँ"); private val FODDER = O("fodder", "Fodder", "चारा")
private val COTTON = O("cotton", "Cotton", "कपास"); private val CANE = O("sugarcane", "Sugarcane", "गन्ना"); private val SOY = O("soybean", "Soybean", "सोयाबीन"); private val NUT = O("groundnut", "Groundnut", "मूँगफली"); private val WHEAT = O("wheat", "Wheat", "गेहूँ"); private val MUSTARD = O("mustard", "Mustard", "सरसों"); private val POTATO = O("potato", "Potato", "आलू"); private val GRAM = O("gram", "Gram", "चना")
fun cropsOf(s: Char) = when (s) { 'k' -> listOf(PADDY, BASMATI, MAIZE, COTTON, SOY, PULSES, NUT, CANE, VEG, FODDER); 'r' -> listOf(WHEAT, MUSTARD, GRAM, POTATO, PADDY, MAIZE, PULSES, CANE, VEG, FODDER); else -> listOf(PULSES, MAIZE, PADDY, VEG, NUT, CANE, FODDER) } + listOf(OTHER, NONE, DK)
private val RICE = setOf("paddy", "basmati")
/* The varieties of each crop: those grown most in India, and for Punjab those of the university (PAU, Package of Practices 2025). At the end of every list the farmer can write another one. */
private fun named(l: String) = l.split(", ").map { O(it.lowercase().replace(' ', '_'), it, it) }
private val HYBRID = O("hybrid", "Hybrid", "हाइब्रिड"); private val LOCAL = O("local", "Local variety", "देसी किस्म")
fun varieties(crop: String): List<O> = (when (crop) {
    "paddy" -> named("PR 126, PR 121, PR 131, PR 132, PR 128, PR 130, PR 114, Pusa 44, HKR 47, Swarna, MTU 1010, IR 64, BPT 5204") + HYBRID
    "basmati" -> named("Pusa Basmati 1121, Pusa Basmati 1509, Pusa Basmati 1692, Pusa Basmati 1718, Pusa Basmati 1847, Pusa Basmati 1885, Punjab Basmati 7, CSR 30")
    "wheat" -> named("PBW 872, PBW 826, PBW 869, PBW 824, PBW 725, PBW 803, PBW 766, Unnat PBW 343, DBW 187, DBW 222, DBW 303, HD 3086, HD 2967, HD 3226, Lok 1, GW 322, GW 496")
    "maize" -> named("PMH 1, PMH 2, PMH 10, PMH 13, PMH 14, DKC 9108, DKC 9144, DHM 117") + HYBRID
    "cotton" -> listOf(O("bt", "Bt hybrid", "बीटी हाइब्रिड")) + named("PAU Bt 2, PAU Bt 3, F 2228, LH 2108, Suraj")
    "soybean" -> named("JS 335, JS 9560, JS 2034, NRC 37, MACS 1188, SL 958, SL 744, SL 525")
    "groundnut" -> named("J 87, TG 37A, SG 99, TAG 24, GG 20, Kadiri 6, Girnar 4")
    "sugarcane" -> named("Co 0238, Co 0118, Co 15023, CoPb 95, CoPb 98, CoPb 92, CoPb 91, CoJ 88, CoJ 85, Co 86032, CoM 0265")
    "mustard" -> named("Giriraj, RH 725, RH 749, RH 30, PBR 357, RLC 3, GSC 7, Pusa Bold, Varuna") + HYBRID
    "gram" -> named("PBG 10, PBG 8, PBG 7, PBG 5, GPF 2, JG 11, JAKI 9218, GNG 1581, Digvijay")
    "potato" -> named("Kufri Pukhraj, Kufri Jyoti, Kufri Bahar, Kufri Chipsona 1, Kufri Chandramukhi, Kufri Badshah, Kufri Sindhuri, Kufri Surya")
    "pulses" -> listOf(O("moong", "Green gram (moong)", "मूंग"), O("urad", "Black gram (urad)", "उड़द"), O("arhar", "Pigeon pea (arhar)", "अरहर"), O("masoor", "Lentil (masoor)", "मसूर"))
    "vegetables" -> listOf(O("tomato", "Tomato", "टमाटर"), O("onion", "Onion", "प्याज़"), O("chilli", "Chilli", "मिर्च"), O("brinjal", "Brinjal", "बैंगन"), O("okra", "Okra", "भिंडी"), O("cauliflower", "Cauliflower", "फूलगोभी"), O("peas", "Peas", "मटर"))
    "fodder" -> listOf(O("berseem", "Berseem", "बरसीम"), O("sorghum", "Sorghum (jowar)", "ज्वार"), O("bajra", "Pearl millet (bajra)", "बाजरा"), O("oats", "Oats", "जई"))
    else -> emptyList() }) + (if (crop in setOf("pulses", "vegetables", "fodder", "other")) emptyList() else listOf(LOCAL)) + DK

/* ---------- fertilisers ---------- */
/** pack: the usual weight of one bag in kg (Government of India: urea 45 kg, the others 50 kg). usual, most: kg for one acre. */
class Food(val o: O, val pack: Int, val usual: Int, val most: Int)
private val UREA = Food(O("urea", "Urea", "यूरिया"), 45, 225, 500); private val DAP = Food(O("dap", "DAP", "डीएपी"), 50, 110, 300); private val SSP = Food(O("ssp", "Single super phosphate (SSP)", "सिंगल सुपर फ़ॉस्फ़ेट (SSP)"), 50, 260, 700)
private val MOP = Food(O("mop", "Potash (MOP)", "पोटाश (MOP)"), 50, 110, 300); private val ZINC = Food(O("zinc", "Zinc", "ज़िंक"), 10, 30, 100); private val GYPSUM = Food(O("gypsum", "Gypsum", "जिप्सम"), 50, 250, 600)
/** Only what is commonly given to this crop: the recommendations of the Punjab Agricultural University, Package of Practices for Kharif 2025 and Rabi 2024-25. */
fun foods(crop: String) = when (crop) { "paddy", "basmati" -> listOf(UREA, DAP, ZINC, MOP); "wheat", "maize", "cotton", "sugarcane" -> listOf(UREA, DAP, SSP, MOP, ZINC); "soybean", "pulses", "gram", "fodder" -> listOf(UREA, DAP, SSP); "groundnut", "mustard" -> listOf(UREA, SSP, DAP, MOP, GYPSUM); "potato", "vegetables" -> listOf(UREA, DAP, SSP, MOP); else -> listOf(UREA, DAP, SSP, MOP, ZINC) }
fun food(id: String) = listOf(UREA, DAP, SSP, MOP, ZINC, GYPSUM).firstOrNull { it.o.id == id }
/** kg of one fertiliser for one acre: bags times the weight of a bag. */
fun foodKg(q: String, id: String, a: A): Double? = num(a("${q}_n_$id"))?.let { n -> num(a("${q}_kg_$id"))?.let { it * n } }
private val IDS = listOf(O("aadhaar", "Aadhaar card", "आधार कार्ड"), O("farmer_id", "Farmer ID (AgriStack)", "किसान आईडी (AgriStack)"), O("voter", "Voter card", "वोटर कार्ड"), O("kcc", "Kisan Credit Card", "किसान क्रेडिट कार्ड"), O("ration", "Ration card", "राशन कार्ड"), O("licence", "Driving licence", "ड्राइविंग लाइसेंस"), O("pan", "PAN card", "पैन कार्ड"), OTHER)
private val YIELD = listOf(Unit1("qtl_acre", "quintal per acre", "क्विंटल प्रति एकड़", 1.0), Unit1("kg_acre", "kg per acre", "किलो प्रति एकड़", .01), Unit1("t_acre", "tonnes per acre", "टन प्रति एकड़", 10.0))

/* ---------- rules ---------- */
private fun num(s: String) = s.toDoubleOrNull()
/** 4.0 is shown as 4. */
fun short(n: Double) = String.format(java.util.Locale.ENGLISH, "%.2f", n).trimEnd('0').trimEnd('.')
/** The amount in the unit that is compared. */
fun amount(q: P, a: A, v: String): Double? = num(v)?.times((q.units.firstOrNull { it.id == a(q.id + "_unit") } ?: q.units.first()).k)
private fun sure() = w("Is this right?", "क्या यह सही है?")
/** The land records most used in India. The one of the farmer's own state comes first. */
fun landRecords(state: String): List<O> { val l = listOf(O("jamabandi", "Jamabandi (Fard)", "जमाबंदी (फ़र्द)"), O("khatauni", "Khatauni", "खतौनी"), O("khasra", "Khasra Girdawari", "खसरा गिरदावरी"), O("satbara", "7/12 extract (Satbara)", "सात-बारह (सातबारा)"), O("rtc", "RTC (Pahani)", "आर.टी.सी. (पहाणी)"), O("patta", "Patta or Chitta", "पट्टा या चिट्टा"), O("khatian", "Khatian (Record of Rights)", "खतियान (अधिकार अभिलेख)"), O("adangal", "Adangal or 1-B", "अडंगल या 1-B"), O("registry", "Registry (sale deed)", "रजिस्ट्री (बैनामा)"))
    val own = when (state) { "punjab", "haryana", "rajasthan", "himachal_pradesh", "jammu_and_kashmir", "chandigarh" -> "jamabandi"; "uttar_pradesh", "uttarakhand" -> "khatauni"; "madhya_pradesh", "chhattisgarh", "delhi" -> "khasra"; "maharashtra", "gujarat" -> "satbara"; "karnataka", "telangana" -> "rtc"; "tamil_nadu", "puducherry", "assam" -> "patta"; "west_bengal", "odisha", "bihar", "jharkhand", "tripura" -> "khatian"; "andhra_pradesh" -> "adangal"; else -> "" }
    return l.sortedBy { it.id != own } + OTHER }
private val HELPER: (A) -> Boolean = { it("respondent") !in setOf("", "farmer") }
private val CONSENT: (A) -> Boolean = { it("consent") == "yes" }
private val NOT_OWNER: (A) -> Boolean = { it("land_holder") !in setOf("", "owner") }
private val name3: (A, String) -> String? = { _, v -> if (v.length < 3) w("Write the full name.", "पूरा नाम लिखिए।") else null }

/** The crops ticked in one season, without "no crop" and "I don't know". key: crops_2026_k. */
fun grown(a: A, key: String) = a(key).split(",").filter { it.isNotEmpty() && it != "fallow" && it != "dk" }
/** The name of a crop. Another crop has the name that the farmer wrote. */
fun cropName(a: A, key: String, c: String): Any = if (c == "other") a(key + "_other").ifEmpty { OTHER } else cropsOf(key.last()).firstOrNull { it.id == c } ?: OTHER
private fun crops(key: String, s: When, en: String, hi: String, hintEn: String, hintHi: String, must: Boolean = true) = P(key, K.CROPS, en, hi, hintEn, hintHi, opts = cropsOf(s.s), of = listOf(s), on = s, must = must,
    wrong = { a, _ -> if (grown(a, key).any { c -> num(a("${key}_a_$c")).let { if (it == null) must || a("${key}_a_$c") != "" else it <= 0 } }) w("Write the acres of each crop.", "हर फ़सल के एकड़ लिखिए।") else null },
    odd = { a, _ -> val all = grown(a, key).sumOf { num(a("${key}_a_$it")) ?: 0.0 }; val land = num(a("parcel_acres")); if (land != null && all > land + .1) say("All crops together are {0} acres, but your land is {1} acres.", "सब फ़सलें मिलाकर {0} एकड़ हैं, पर आपकी ज़मीन {1} एकड़ है।", short(all), short(land)) + " " + sure() else null })

private fun feed(id: String, crop: String, land: String, en: String, hi: String, must: Boolean = true): P { val l = foods(crop); val more = if (crop in setOf("sugarcane", "potato", "vegetables")) 2 else 1
    return P(id, K.FOOD, en, hi, "Choose each fertiliser that you gave to this crop.", "इस फ़सल में जो-जो खाद डाली, उसे चुनिए।", opts = l.map { it.o } + O("none", "No fertiliser", "कोई खाद नहीं"), land = land, must = must,
        wrong = { a, v -> val on = v.split(",").mapNotNull { food(it) }; if (on.any { f -> val n = num(a("${id}_n_${f.o.id}")); val k = num(a("${id}_kg_${f.o.id}")); (n == null || k == null || n <= 0 || k <= 0) && (must || a("${id}_n_${f.o.id}") != "") }) w("Write the number of bags and the weight of one bag.", "बोरियों की संख्या और एक बोरी का वज़न लिखिए।")
            else on.firstOrNull { (foodKg(id, it.o.id, a) ?: 0.0) > it.most * more }?.let { say("{0}: this is too much for one acre. Please correct it.", "{0}: एक एकड़ के लिए यह बहुत ज़्यादा है। कृपया ठीक कीजिए।", it.o) } },
        odd = { a, v -> v.split(",").mapNotNull { food(it) }.firstOrNull { (foodKg(id, it.o.id, a) ?: 0.0) > it.usual * more }?.let { say("{0}: this is more than usual for one acre.", "{0}: एक एकड़ के लिए यह आम मात्रा से ज़्यादा है।", it.o) + " " + sure() } }) }
private fun yieldOf(id: String, crop: String, name: Any, land: String, en: String, hi: String, must: Boolean = true): P { lateinit var q: P; val most = if (crop in setOf("sugarcane", "vegetables", "fodder", "potato", "other")) 800 else 60
    q = P(id, K.AMOUNT, en, hi, "Yield means: how much you harvest from one acre. 1 quintal is 100 kg. An estimate is enough.", "पैदावार यानी एक एकड़ से कितनी फ़सल निकली। 1 क्विंटल = 100 किलो। अंदाज़ा भी ठीक है।", units = YIELD, must = must, of = listOf(name), land = land,
        wrong = { a, v -> if ((amount(q, a, v) ?: 0.0) > most) w("This is too much. Please correct it.", "यह बहुत ज़्यादा है। कृपया ठीक कीजिए।") else null },
        odd = { a, v -> if (crop in RICE && (amount(q, a, v) ?: 20.0) !in 8.0..35.0) w("Usually it is 8 to 35 quintal per acre.", "आम तौर पर एक एकड़ में 8 से 35 क्विंटल होता है।") + " " + sure() else null }); return q }
/** A date of a crop. after: the dates that come before it. past: it cannot be in the future. done: it should not be in the future. */
private fun date(id: String, s: When, crop: String, en: String, hi: String, after: List<String> = emptyList(), past: Boolean = false, must: Boolean = true, done: Boolean = false) = P(id, K.DATE, en, hi, on = s, must = must,
    wrong = { a, v -> val d = dayOf(v); val first = after.firstNotNullOfOrNull { dayOf(a(it)) }; if (d == null) w("Choose the date.", "तारीख चुनिए।") else if (past && d > today()) w("This date is in the future.", "यह तारीख अभी आई नहीं है।") else if (first != null && d <= first) w("This date must be later than the date before it.", "यह तारीख पिछली तारीख के बाद की होनी चाहिए।") else null },
    odd = { _, v -> if (done && dayOf(v)!! > today()) w("This date is in the future.", "यह तारीख अभी आई नहीं है।") + " " + sure() else if (crop != "sugarcane" && !s.fits(dayOf(v)!!)) say("This date is unusual for {0}.", "{0} के लिए यह तारीख आम नहीं है।", s) + " " + sure() else null })
private fun head(a: A, key: String, c: String, s: When) = P("", K.HEAD, "{0}, {1}", "{0}, {1}", if (a("${key}_a_$c") == "") "" else "{0} acres", "{0} एकड़", of = listOf(cropName(a, key, c), s), hintOf = listOf(a("${key}_a_$c")))

/* ---------- 1 to 4: registration, pre-enrollment, project KYC, farmer and farm KYC ---------- */
private fun registration(a: A) = listOf(
    Page(P("phone", K.PHONE, "Mobile number", "मोबाइल नंबर", "10 numbers", "10 अंक", need = { it("fixed") == "" }, wrong = { _, v -> if (!Regex("[6-9]\\d{9}").matches(v)) w("Write a mobile number with 10 numbers. It starts with 6, 7, 8 or 9.", "10 अंकों का मोबाइल नंबर लिखिए। यह 6, 7, 8 या 9 से शुरू होता है।") else null }),
        P("name", K.TEXT, "Your full name", "आपका पूरा नाम", "As on your ID card", "जैसा पहचान पत्र पर है", need = { it("fixed") == "" }, wrong = name3)),
    Page(P("spot", K.PLACE, "Where are you now?", "आप अभी कहाँ हैं?", "Press the button. Your state, district and village are filled in. You can change them.", "बटन दबाइए। राज्य, ज़िला और गाँव अपने आप भर जाएँगे। आप इन्हें बदल सकते हैं।", must = false),
        P("state", K.LIST, "State", "राज्य"), P("district", K.LIST, "District", "ज़िला"), P("block", K.LIST, "Block", "ब्लॉक"), P("village", K.LIST, "Village", "गाँव")))

private val YESTERYEARS: (A) -> List<O> = { a -> (1..3).map { O("${year(a) - it}", "${year(a) - it}") } }
/** A field that gets only rain water cannot join, so nothing more is asked after this answer. */
private fun preEnrollment(a: A) = allPre(a).let { if (a("water") == "rain") it.take(2) else it }
private fun allPre(a: A) = listOf(
    Page(P("", K.KNOWN, "Your details", "आपकी जानकारी"), P("acres", K.COUNT, "On how many acres do you grow paddy?", "आप कितने एकड़ में धान लगाते हैं?")),
    Page(P("water", K.MANY, "Where does the water for your paddy come from?", "धान में पानी कहाँ से आता है?", "You can choose more than one.", "एक से ज़्यादा चुन सकते हैं।", opts = FORM[1].opts)),
    Page(P("years", K.MANY, "In which years did you grow paddy here?", "आपने यहाँ किस-किस साल धान लगाया?", "You can choose more than one.", "एक से ज़्यादा चुन सकते हैं।", opts = YESTERYEARS(a) + O("none", "In none of them", "किसी साल नहीं"))),
    Page(P("before", K.PICK, "What was on this land 10 years ago?", "10 साल पहले इस ज़मीन पर क्या था?", opts = FORM[3].opts)),
    Page(P("other", K.PICK, "Is this land already in another carbon project?", "क्या यह ज़मीन पहले से किसी दूसरे कार्बन प्रोजेक्ट में है?", opts = FORM[4].opts)),
    Page(P("did_awd", K.YES, "Have you done AWD on this land before?", "क्या आपने इस ज़मीन पर पहले AWD किया है?", "AWD means: the field dries a little before you give water again.", "AWD यानी दोबारा पानी देने से पहले खेत को थोड़ा सूखने देना।")),
    Page(P("plant", K.PICK, "How do you plant your paddy?", "आप धान कैसे लगाते हैं?", opts = FORM.last().opts)))

/** The identity document. pre: "" = of the farmer, "resp_" = of the person who answers for the farmer. */
private fun identity(pre: String, need: (A) -> Boolean): List<Page> = listOf(
    Page(P("${pre}id_type", K.LIST, "Which ID card do you have?", "आपके पास कौन सा पहचान पत्र है?", need = need, opts = IDS),
        P("${pre}id_last4", K.TEXT, "Last 4 numbers or letters of the ID card", "पहचान पत्र के नंबर के आखिरी 4 अंक या अक्षर", "Do not write the full number.", "पूरा नंबर मत लिखिए।", max = 4, need = { need(it) && it("${pre}id_type") != "" }, wrong = { _, v -> if (!Regex("[A-Za-z0-9]{4}").matches(v)) w("Write only the last 4 numbers or letters.", "केवल आखिरी 4 अंक या अक्षर लिखिए।") else null })),
    Page(P("${pre}id_photo", K.PHOTO, "Photo of the ID card", "पहचान पत्र की फ़ोटो", need = need)))

private fun projectKyc() = listOf(
    Page(P("", K.KNOWN, "Details of the farmer", "किसान की जानकारी"), P("respondent", K.PICK, "Who is answering?", "जवाब कौन दे रहा है?", opts = listOf(O("farmer", "I am the farmer", "मैं किसान हूँ"), O("family", "Family member", "परिवार का सदस्य"), O("manager", "Farm manager", "खेत का मैनेजर"), OTHER))),
    Page(P("resp_name", K.TEXT, "Name of the person who is answering", "जवाब देने वाले का नाम", need = HELPER, wrong = name3), P("resp_phone", K.PHONE, "Mobile number of this person", "इनका मोबाइल नंबर", need = HELPER))) +
    identity("") { it("respondent") == "farmer" } + identity("resp_", HELPER) + listOf(
    Page(P("carbon_note", K.NOTE, "About the AWD project", "AWD प्रोजेक्ट के बारे में"), P("understood", K.YES, "Did you understand this?", "क्या आपको यह समझ आ गया?", odd = { _, v -> if (v == "no") w("Please press Listen and hear it again before you sign.", "साइन करने से पहले “सुनिए” दबाकर इसे फिर से सुनिए।") else null })),
    Page(P("project_land", K.NUM, "How many acres do you want to put in the project?", "आप कितने एकड़ ज़मीन प्रोजेक्ट में देना चाहते हैं?", max = 7, wrong = { _, v -> if ((num(v) ?: 0.0) !in .01..1000.0) w("Write a number above 0.", "0 से ज़्यादा संख्या लिखिए।") else null },
        odd = { a, v -> val r = num(a("acres")); if (r != null && num(v)!! > r + .1) say("You said that you grow paddy on {0} acres. This is more.", "आपने बताया था कि आप {0} एकड़ में धान लगाते हैं। यह उससे ज़्यादा है।", short(r)) + " " + sure() else null })),
    Page(P("consent_note", K.NOTE, "Your consent", "आपकी सहमति"), P("consent", K.YES, "Do you agree?", "क्या आप सहमत हैं?")),
    Page(P("refusal_reason", K.PICK, "Why do you not agree?", "आप सहमत क्यों नहीं हैं?", need = { it("consent") == "no" }, opts = listOf(O("not_interested", "I do not want to join", "मुझे नहीं जुड़ना"), O("family", "I will ask my family first", "पहले परिवार से पूछूँगा"), O("data_worry", "I do not want to share my details", "मैं अपनी जानकारी नहीं देना चाहता"), O("trust", "I need more information", "मुझे और जानकारी चाहिए"), OTHER))),
    Page(P("data_sharing", K.YES, "An independent auditor checks the project. May the auditor see the records of your farm?", "एक स्वतंत्र ऑडिटर प्रोजेक्ट की जाँच करता है। क्या वह आपके खेत के रिकॉर्ड देख सकता है?", need = CONSENT, wrong = { _, v -> if (v != "yes") w("Without this permission the farm cannot join the project.", "इस अनुमति के बिना खेत प्रोजेक्ट में नहीं आ सकता।") else null })),
    Page(P("agree_steps", K.MANY, "Read each point and tick it", "हर बात पढ़कर टिक कीजिए", need = CONSENT, opts = listOf(O("awd", "I will do AWD on this farm", "मैं इस खेत में AWD करूँगा"), O("pipes", "AWD pipes may be put in my field", "मेरे खेत में AWD पाइप लग सकते हैं"), O("visits", "The team may visit, measure and take photos", "टीम खेत पर आकर नाप और फ़ोटो ले सकती है"), O("training", "I will take the AWD training", "मैं AWD ट्रेनिंग लूँगा"), O("credits", "The carbon credits of this land go to the project", "इस ज़मीन के कार्बन क्रेडिट प्रोजेक्ट को मिलेंगे"), O("one_project", "This land will not join another carbon project", "यह ज़मीन किसी दूसरे कार्बन प्रोजेक्ट में नहीं जाएगी")),
        wrong = { _, v -> if (v.split(",").size < 6) w("Tick all points. Without them the farm cannot join.", "सब बातें टिक कीजिए। इनके बिना खेत शामिल नहीं हो सकता।") else null })),
    Page(P("agreement_note", K.NOTE, "The agreement", "समझौता", need = CONSENT), P("agree_sign", K.SIGN, "Your signature", "आपके साइन", need = CONSENT)))

private fun farmKyc(a: A) = listOf(
    Page(P("", K.KNOWN, "Your details", "आपकी जानकारी"), P("gender", K.PICK, "Are you a man or a woman?", "आप पुरुष हैं या महिला?", opts = listOf(O("m", "Man", "पुरुष"), O("f", "Woman", "महिला"), O("o", "Other", "अन्य")))),
    Page(P("age", K.NUM, "How old are you?", "आपकी उम्र कितनी है?", max = 3, digits = true, wrong = { _, v -> if ((num(v) ?: 0.0) !in 18.0..100.0) w("The age must be from 18 to 100.", "उम्र 18 से 100 के बीच होनी चाहिए।") else null }))) +
    identity("", HELPER) + listOf(
    Page(P("bank_holder", K.TEXT, "Name on the bank account", "बैंक खाते पर नाम", "The project money comes to this account.", "प्रोजेक्ट का पैसा इसी खाते में आएगा।", max = 120, wrong = name3),
        P("bank_account", K.TEXT, "Bank account number", "बैंक खाता नंबर", max = 34, digits = true, wrong = { _, v -> if (!Regex("\\d{6,20}").matches(v)) w("Write only the numbers of the account.", "खाते के केवल अंक लिखिए।") else null }),
        P("bank_ifsc", K.TEXT, "IFSC code", "IFSC कोड", "It is in the passbook, for example SBIN0001234.", "यह पासबुक में लिखा होता है, जैसे SBIN0001234।", max = 11, wrong = { _, v -> if (!Regex("[A-Za-z]{4}0[A-Za-z0-9]{6}").matches(v)) w("An IFSC code has 11 letters and numbers. The fifth is 0.", "IFSC कोड में 11 अक्षर और अंक होते हैं। पाँचवाँ 0 होता है।") else null })),
    Page(P("bank_photo", K.PHOTO, "Photo of the passbook", "पासबुक की फ़ोटो")),
    Page(P("parcel_acres", K.NUM, "How many acres is this land in all?", "यह ज़मीन कुल कितने एकड़ है?", "In the project: {0} acres", "प्रोजेक्ट में: {0} एकड़", hintOf = listOf(a("project_land")), max = 7, wrong = { a, v -> if ((num(v) ?: 0.0) <= 0) w("Write a number above 0.", "0 से ज़्यादा संख्या लिखिए।") else if (num(v)!! + .001 < (num(a("project_land")) ?: 0.0)) w("This is less than the land you put in the project.", "यह प्रोजेक्ट में दी गई ज़मीन से कम है।") else null })),
    Page(P("map", K.MAP, "Mark your field", "अपना खेत बनाइए", "Mark the project land on the map, or walk around it.", "प्रोजेक्ट वाली ज़मीन नक्शे पर बनाइए, या उसके चारों ओर चलिए।",
        wrong = { _, v -> val l = spots(v); if (l.size < 3 || acres(flat(l)) < .02) w("Mark all corners of the field.", "खेत के सब कोने लगाइए।") else if (crosses(flat(l))) w("The lines cross. Mark the corners one after the other, around the field.", "लाइनें एक-दूसरे को काट रही हैं। कोने एक के बाद एक, खेत के चारों ओर लगाइए।") else null },
        odd = { a, v -> val m = acres(flat(spots(v))); val r = num(a("project_land")); if (r != null && (m > r * 1.25 + .1 || m < r * .75 - .1)) say("On the map the field is {0} acres. You wrote {1} acres.", "नक्शे पर खेत {0} एकड़ है। आपने {1} एकड़ लिखा है।", short(m), short(r)) + " " + sure() else null })),
    Page(P("land_holder", K.PICK, "Whose land is it?", "यह ज़मीन किसकी है?", opts = listOf(O("owner", "My own land", "मेरी अपनी"), O("family", "Family land, in another name", "परिवार की, किसी और के नाम पर"), O("tenant", "Rented or shared land", "किराए या बँटाई की"), O("mixed", "Some my own, some rented", "कुछ अपनी, कुछ किराए की")))),
    Page(P("landowner_name", K.TEXT, "Name of the land owner", "ज़मीन के मालिक का नाम", need = NOT_OWNER, wrong = name3), P("landowner_phone", K.PHONE, "Mobile number of the land owner", "ज़मीन के मालिक का मोबाइल नंबर", need = NOT_OWNER)),
    Page(P("lease_season", K.YES, "Will you farm this land for the whole season?", "क्या आप पूरे सीज़न इस ज़मीन पर खेती करेंगे?", need = { it("land_holder") in setOf("tenant", "mixed") }, odd = { _, v -> if (v == "no") w("The project needs the same farmer for the whole season.", "प्रोजेक्ट में पूरे सीज़न एक ही किसान होना चाहिए।") + " " + sure() else null })),
    Page(P("carbon_to", K.PICK, "Who gets the project money?", "प्रोजेक्ट का पैसा किसे मिलेगा?", need = NOT_OWNER, opts = listOf(O("farmer", "Me", "मुझे"), O("owner", "The land owner", "ज़मीन के मालिक को"), O("shared", "Both of us", "दोनों को")))),
    Page(P("noc_note", K.NOTE, "Letter of the land owner (NOC)", "ज़मीन के मालिक की चिट्ठी (NOC)", need = NOT_OWNER), P("noc_agrees", K.PICK, "Does the land owner agree?", "क्या ज़मीन के मालिक सहमत हैं?", need = NOT_OWNER, opts = listOf(O("yes", "Yes", "हाँ"), O("no", "No", "नहीं"), O("later", "I have not asked yet", "अभी पूछा नहीं")),
        odd = { _, v -> if (v != "yes") w("The farm can join only when the land owner agrees.", "मालिक की सहमति के बिना खेत शामिल नहीं हो सकता।") + " " + sure() else null })),
    Page(P("noc_sign", K.SIGN, "Signature of the land owner", "ज़मीन के मालिक के साइन", need = { NOT_OWNER(it) && it("noc_agrees") == "yes" })),
    Page(P("land_record_type", K.LIST, "Name of the land record", "ज़मीन के काग़ज़ का नाम", "Choose it from the list. If it is not there, choose Other and write it.", "सूची में से चुनिए। न मिले, तो “अन्य” चुनकर लिखिए।", opts = landRecords(a("state"))),
        P("land_record_no", K.TEXT, "Number of the land record", "ज़मीन के काग़ज़ का नंबर", "Khasra, khata, khewat or plot number", "खसरा, खाता, खेवट या प्लॉट नंबर", max = 60), P("land_record_name", K.TEXT, "Whose name is on the land record?", "ज़मीन के काग़ज़ पर किसका नाम है?", max = 120)),
    Page(P("land_record_photo", K.PHOTO, "Photo of the land record", "ज़मीन के काग़ज़ की फ़ोटो")))

/* ---------- 5 and 7: baseline survey and the survey at the end of the season ---------- */
private fun fiveYearCrops(a: A) = fiveYears(a).map { s -> Page(crops("crops_${s.id}", s, "{0}: which crops did you grow?", "{0}: आपने कौन सी फ़सलें लगाईं?", "Choose the crop, then its acres and its variety. You can add more than one crop.", "फ़सल चुनिए, फिर उसके एकड़ और किस्म। एक से ज़्यादा फ़सल जोड़ सकते हैं।")) }
/** Every season of the last year is asked by itself. Nothing is taken over from the five years. */
private fun lastYearCrops(a: A): List<Page> = lastYear(a).flatMap { lastSeason(a, it) }
private fun lastSeason(a: A, s: When): List<Page> { val key = "last_${s.id}"; return listOf(Page(crops(key, s, "{0}: which crops did you grow?", "{0}: आपने कौन सी फ़सलें लगाईं?", "Choose the crop, then its acres and its variety. You can add more than one crop.", "फ़सल चुनिए, फिर उसके एकड़ और किस्म। एक से ज़्यादा फ़सल जोड़ सकते हैं।"))) + grown(a, key).flatMap { c -> val id = "last_${s.id}_$c"; val rice = c in RICE; val before = listOf("${id}_sown"); val land = "${key}_a_$c"
        listOf(Page(listOf(head(a, key, c, s), date("${id}_sown", s, c, "When did you sow?", "बुवाई कब की?", past = true)) + (if (rice) listOf(date("${id}_planted", s, c, "When did you transplant?", "रोपाई कब की?", before, true)) else emptyList()) + date("${id}_cut", s, c, "When did you harvest?", "कटाई कब की?", listOf("${id}_planted") + before, true) + yieldOf("${id}_yield", c, cropName(a, key, c), land, "What was the yield of {0} from one acre?", "एक एकड़ से {0} की पैदावार कितनी हुई?")),
            Page(head(a, key, c, s), feed("${id}_food", c, land, "Which fertilisers did you use?", "कौन सी खाद डाली?"))) } }
/** The season has not started yet, so no answer is compulsory. */
private fun comingYearCrops(a: A) = comingYear(a).flatMap { planSeason(a, it) }
private fun planSeason(a: A, s: When): List<Page> { val key = "crops_${s.id}"; return listOf(Page(crops(key, s, "{0}: which crops will you grow?", "{0}: आप कौन सी फ़सलें लगाएँगे?", "Fill in only what you know today. You can leave everything empty.", "आज जो पता हो, वही भरिए। सब कुछ खाली भी छोड़ सकते हैं।", must = false))) + grown(a, key).flatMap { c -> val id = "plan_${s.id}_$c"; val rice = c in RICE; val land = "${key}_a_$c"
    listOf(Page(head(a, key, c, s), if (rice) date("${id}_planted", s, c, "When will you transplant?", "रोपाई कब करेंगे?", must = false) else date("${id}_planted", s, c, "When will you sow?", "बुवाई कब करेंगे?", must = false), feed("${id}_food", c, land, "Which fertilisers will you use?", "कौन सी खाद डालेंगे?", must = false)),
        Page(listOf(head(a, key, c, s)) + (if (rice) listOf(date("${id}_flower", s, c, "When will it flower?", "फूल कब आएँगे?", listOf("${id}_planted"), must = false)) else emptyList()) + date("${id}_cut", s, c, "When will you harvest?", "कटाई कब करेंगे?", listOf("${id}_flower", "${id}_planted"), must = false) + yieldOf("${id}_yield", c, cropName(a, key, c), land, "What yield of {0} do you expect from one acre?", "एक एकड़ से {0} की कितनी पैदावार की उम्मीद है?", false))) } }
/** The survey at the end of the season is about the paddy season of this year, never about one that comes later. */
fun endSeason(a: A) = When(minOf(year(a), Calendar.getInstance().get(Calendar.YEAR)), 'k')
/** Nothing is asked twice: what the baseline survey already has is only shown. A plan counts when the farmer says that the season went like it. */
private fun endOfSeason(a: A): List<Page> { val s = endSeason(a); val key = "end_${s.id}"; val was = "last_${s.id}"; val plan = "crops_${s.id}"
    fun shown(l: List<Page>, nothing: Boolean = false) = P("", K.TOLD, "You have already told us this", "यह आप पहले बता चुके हैं", if (nothing) "There is nothing more to ask for this season." else "", if (nothing) "इस सीज़न के लिए और कोई सवाल नहीं है।" else "", list = l.flatMap { it.qs })
    fun bloom(c: String, vararg after: String) = date("${key}_${c}_flower", s, c, "When did it flower?", "फूल कब आए?", after.toList(), done = true)
    if (s.y < year(a) && a(was) != "") { val more = grown(a, was).filter { it in RICE }.map { c -> Page(head(a, was, c, s), bloom(c, "${was}_${c}_planted", "${was}_${c}_sown")) }; return listOf(Page(shown(lastSeason(a, s), more.isEmpty()))) + more }
    val planned = s.y == year(a) && grown(a, plan).isNotEmpty(); val same = a("${key}_same")
    val first = Page(shown(planSeason(a, s)), P("${key}_same", K.YES, "Did the season go as you planned?", "क्या सीज़न आपकी योजना के अनुसार रहा?", "If you tap Yes, we do not ask these things again.", "हाँ दबाने पर ये बातें फिर नहीं पूछी जाएँगी।"))
    if (planned && same == "") return listOf(first)
    if (planned && same == "yes") return listOf(first) + grown(a, plan).flatMap { c -> val p = "plan_${s.id}_$c"; val id = "${key}_$c"; val land = "${plan}_a_$c"; fun gap(k: String, q: () -> P) = if (a("${p}_$k") == "") listOf(q()) else emptyList()
    fun had(k: String) = arrayOf("${id}_$k", "${p}_$k")
        val days = (if (c in RICE) listOf(date("${id}_sown", s, c, "When did you sow?", "बुवाई कब की?", done = true)) + gap("planted") { date("${id}_planted", s, c, "When did you transplant?", "रोपाई कब की?", listOf("${id}_sown"), done = true) } + gap("flower") { bloom(c, *had("planted")) } else gap("planted") { date("${id}_planted", s, c, "When did you sow?", "बुवाई कब की?", done = true) }) +
            gap("cut") { date("${id}_cut", s, c, "When did you harvest?", "कटाई कब की?", listOf(*had("flower"), *had("planted"), "${id}_sown"), done = true) }
        listOf(days, gap("food") { feed("${id}_food", c, land, "Which fertilisers did you use?", "कौन सी खाद डाली?") }, gap("yield") { yieldOf("${id}_yield", c, cropName(a, plan, c), land, "What was the yield of {0} from one acre?", "एक एकड़ से {0} की पैदावार कितनी हुई?") }).filter { it.isNotEmpty() }.map { Page(listOf(head(a, plan, c, s)) + it) } }
    return (if (planned) listOf(first) else emptyList()) + listOf(Page(crops(key, s, "{0}: which crops did you grow?", "{0}: आपने कौन सी फ़सलें लगाईं?", "Choose the crop, then its acres and its variety. You can add more than one crop.", "फ़सल चुनिए, फिर उसके एकड़ और किस्म। एक से ज़्यादा फ़सल जोड़ सकते हैं।"))) + grown(a, key).flatMap { c -> val id = "${key}_$c"; val rice = c in RICE; val land = "${key}_a_$c"
    listOf(Page(listOf(head(a, key, c, s), date("${id}_sown", s, c, "When did you sow?", "बुवाई कब की?", done = true)) + (if (rice) listOf(date("${id}_planted", s, c, "When did you transplant?", "रोपाई कब की?", listOf("${id}_sown"), done = true), date("${id}_flower", s, c, "When did it flower?", "फूल कब आए?", listOf("${id}_planted"), done = true)) else emptyList()) + date("${id}_cut", s, c, "When did you harvest?", "कटाई कब की?", listOf("${id}_flower", "${id}_sown"), done = true)),
        Page(head(a, key, c, s), feed("${id}_food", c, land, "Which fertilisers did you use?", "कौन सी खाद डाली?")),
        Page(head(a, key, c, s), yieldOf("${id}_yield", c, cropName(a, key, c), land, "What was the yield of {0} from one acre?", "एक एकड़ से {0} की पैदावार कितनी हुई?"))) } }

val REGISTRATION = Sec("reg", "Your place", "आपकी जगह", "card", ::registration)
val PRE = Sec("pre", "Pre-enrollment", "प्री-एनरोलमेंट", "words", ::preEnrollment)
val PROJECT = Sec("project", "Project KYC", "प्रोजेक्ट KYC", "pen") { projectKyc() }
val FARM = Sec("farm", "Farmer and Farm KYC", "किसान और खेत KYC", "loop", ::farmKyc)
val FIVE = Sec("five", "Crops of the last 5 years", "पिछले 5 साल की फ़सलें", "undo", ::fiveYearCrops)
val LAST = Sec("last", "Last year", "पिछला साल", "down", ::lastYearCrops)
val COMING = Sec("coming", "Coming year", "आने वाला साल", "walk", ::comingYearCrops)
val END = Sec("end", "End of season survey", "सीज़न के अंत का सर्वे", "tick", ::endOfSeason)
val BASELINE = listOf(FIVE, LAST, COMING)

/* ---------- 6: the AWD pipe and its readings ---------- */
/** The pipe is 30 cm long: 15 cm with holes in the soil, 15 cm above it. */
const val PIPE_CM = 30.0
private fun tooLong(v: String) = if ((num(v) ?: 0.0) > PIPE_CM) w("The pipe is only 30 cm long.", "पाइप केवल 30 सेमी लंबा है।") else null
val PIPE = Sec("pipe", "How to fix the AWD pipe", "AWD पाइप कैसे लगाएँ", "pin") { listOf(
    Page(P("pipe_note", K.NOTE, "The AWD pipe", "AWD पाइप")),
    Page(P("pipe_steps", K.MANY, "Tick each step that you have done", "जो काम कर लिया है, उस पर टिक कीजिए", opts = listOf(O("ready", "My pipe is 30 cm long and has holes in the lower half", "मेरा पाइप 30 सेमी लंबा है और नीचे के आधे हिस्से में छेद हैं"), O("below", "15 cm of the pipe are in the soil", "पाइप का 15 सेमी हिस्सा मिट्टी में है"), O("above", "15 cm of the pipe are above the ground", "पाइप का 15 सेमी हिस्सा ज़मीन के ऊपर है"), O("mud", "I have taken the mud out of the pipe", "मैंने पाइप के अंदर की मिट्टी निकाल दी है")),
        wrong = { _, v -> if (v.split(",").size < 4) w("Do all the steps first. Then tick them.", "पहले सारे काम कीजिए। फिर उन पर टिक कीजिए।") else null })),
    Page(P("pipe", K.PIN, "Where is your pipe?", "आपका पाइप कहाँ है?", "Stand next to the pipe and press the button, or tap its place on the map.", "पाइप के पास खड़े होकर बटन दबाइए, या नक्शे पर उसकी जगह छुइए।", odd = { a, v -> val f = spots(a("map")); val p = spots(v).firstOrNull(); if (p != null && f.size > 2 && !inside(p, f)) w("The pipe lies outside your field on the map.", "नक्शे पर पाइप आपके खेत के बाहर है।") + " " + w("Is this right?", "क्या यह सही है?") else null }))) }
/** One reading. The answers r_... are a draft: after Submit they are kept in the list of readings. */
val READ = Sec("read", "Take a reading", "नाप लीजिए", "pen") { listOf(
    Page(P("", K.FIND, "Go to your pipe", "अपने पाइप के पास जाइए"), P("r_mud", K.YES, "Did you take the mud out of the pipe?", "क्या आपने पाइप के अंदर की मिट्टी निकाल दी?", "Do this before every reading.", "हर नाप से पहले यह कीजिए।", wrong = { _, v -> if (v != "yes") w("First take the mud out of the pipe.", "पहले पाइप के अंदर की मिट्टी निकालिए।") else null })),
    Page(P("r_out", K.NUM, "How many cm of the pipe are above the ground?", "पाइप ज़मीन के ऊपर कितने सेमी है?", "Measure outside, from the ground to the top of the pipe, for example 14, 15 or 18 cm.", "बाहर से नापिए, ज़मीन से पाइप के ऊपरी सिरे तक, जैसे 14, 15 या 18 सेमी।", max = 4, wrong = { _, v -> tooLong(v) }, odd = { _, v -> if ((num(v) ?: 15.0) !in 10.0..20.0) w("Usually 15 cm of the pipe are above the ground.", "आम तौर पर पाइप का 15 सेमी हिस्सा ज़मीन के ऊपर होता है।") + " " + w("Is this right?", "क्या यह सही है?") else null })),
    Page(P("r_in", K.NUM, "How many cm of water are in the pipe?", "पाइप के अंदर कितने सेमी पानी है?", "Put the scale into the pipe, down to the bottom. Read the number where the water ends. Write 0 if there is no water.", "स्केल को पाइप में नीचे तक डालिए। जहाँ तक पानी है, वह नंबर पढ़िए। पानी न हो, तो 0 लिखिए।", max = 4, wrong = { _, v -> tooLong(v) })),
    Page(P("r_photo", K.PHOTO, "Photo of the scale inside the pipe", "पाइप के अंदर स्केल की फ़ोटो")),
    Page(P("r_around", K.PHOTO, "Photo of the field around the pipe", "पाइप के आसपास के खेत की फ़ोटो", "You can leave this empty.", "आप इसे खाली छोड़ सकते हैं।", must = false), P("r_note", K.TEXT, "Do you want to add something?", "क्या आप कुछ और बताना चाहते हैं?", "You can leave this empty.", "आप इसे खाली छोड़ सकते हैं।", must = false, max = 200)),
    Page(P("r_gps", K.WHERE, "The place of this reading", "इस नाप की जगह", "Stay next to the pipe. The place is filled in by itself.", "पाइप के पास रहिए। जगह अपने आप भर जाएगी।", odd = { a, v -> val p = spots(a("pipe")).firstOrNull(); val here = spots(v).firstOrNull(); val m = if (p == null || here == null) 0.0 else metres(p, here); if (m > 50) say("You are {0} m away from the pipe.", "आप पाइप से {0} मीटर दूर हैं।", Math.round(m)) + " " + w("Is this right?", "क्या यह सही है?") else null }))) }
/** How many cm the water stands above the ground. Below the ground it is less than 0. */
fun waterLevel(out: Double, inner: Double) = Math.round((inner - (PIPE_CM - out)) * 10) / 10.0
fun levelText(level: Double, inner: Double) = if (inner == 0.0) w("There is no water in the pipe.", "पाइप में पानी नहीं है।") else if (Math.abs(level) < .5) w("The water is level with the ground.", "पानी ज़मीन के बराबर है।") else if (level > 0) say("The water is {0} cm above the ground.", "पानी ज़मीन से {0} सेमी ऊपर है।", short(level)) else say("The water is {0} cm below the ground.", "पानी ज़मीन से {0} सेमी नीचे है।", short(-level))
/** Safe AWD (International Rice Research Institute): water is given when it stands about 15 cm below the ground. */
fun dry(level: Double, inner: Double) = inner == 0.0 || level <= -14
fun advice(level: Double, inner: Double) = if (dry(level, inner)) w("It is time to give water.", "अब पानी देने का समय है।") else w("You do not need to give water yet. When the paddy flowers, keep water in the field.", "अभी पानी देने की ज़रूरत नहीं है। जब धान में फूल आएँ, तब खेत में पानी रखिए।")

/* ---------- what is asked, what is missing, what is open ---------- */
private val TOLD = setOf(K.HEAD, K.KNOWN, K.NOTE, K.FIND, K.TOLD)
/** Something that is only shown, not asked. */
fun told(q: P) = q.kind in TOLD
/** Only in the demo: a question that was skipped still opens the pages behind it, as if it had this answer. No answer is written down. */
val SEEN = mapOf("respondent" to "farmer", "consent" to "yes", "land_holder" to "tenant", "noc_agrees" to "yes")
fun asked(p: Page, a: A): List<P> { val b: A = { k -> a(k).ifEmpty { if (k in SEEN && a("seen_$k") != "") SEEN.getValue(k) else "" } }; return p.qs.filter { it.need(b) } }
fun pages(s: Sec, a: A) = s.all(a).filter { asked(it, a).isNotEmpty() }
/** Why an answer cannot stay as it is, or null. */
fun wrong(q: P, a: A): String? { val v = a(q.id)
    if (told(q)) return null
    if (v.isEmpty()) return if (q.must) w("Please answer this.", "कृपया इसका जवाब दीजिए।") else null
    if ("other" in v.split(",") && (q.kind == K.CROPS || q.kind == K.LIST) && a(q.id + "_other").isBlank()) return w("Write the name.", "नाम लिखिए।")
    if (q.kind == K.PHONE && q.wrong === FINE && !Regex("[6-9]\\d{9}").matches(v)) return w("Write a mobile number with 10 numbers. It starts with 6, 7, 8 or 9.", "10 अंकों का मोबाइल नंबर लिखिए। यह 6, 7, 8 या 9 से शुरू होता है।")
    if (q.kind == K.NUM || q.kind == K.AMOUNT || q.kind == K.COUNT) { val n = num(v); if (n == null || n < 0) return w("Write a number.", "संख्या लिखिए।") }
    if (!covered(q, a)) return w("Cover the first 8 numbers and save the photo.", "पहले 8 अंक छिपाकर फ़ोटो सहेजिए।")
    return q.wrong(a, v) }
/** The photo of an Aadhaar card counts only when its first 8 digits are covered. */
fun covered(q: P, a: A) = !q.id.endsWith("id_photo") || a(q.id.replace("photo", "type")) != "aadhaar" || a(q.id + "_cover") == "1"
fun missing(s: Sec, a: A) = pages(s, a).sumOf { p -> asked(p, a).count { wrong(it, a) != null } }
/** The first page of a section that still needs an answer, or 0. A page that is only to be read before it is shown too. */
fun firstOpen(s: Sec, a: A): Int { val all = pages(s, a); var i = all.indexOfFirst { p -> asked(p, a).any { wrong(it, a) != null } }.coerceAtLeast(0)
    while (i > 0 && asked(all[i - 1], a).all { told(it) }) i--
    return i }
/** These answers stand alone: picking one of them takes the others away. */
private val ALONE = setOf("none", "rain", "fallow", "dk")
fun toggle(q: P, now: String, id: String): String { val had = now.split(",").filter { it.isNotEmpty() }.toSet(); val new = if (id in had) had - id else if (id in ALONE && !(q.id == "water")) setOf(id) else had - (ALONE - if (q.id == "water") setOf("rain") else emptySet()) + id
    return q.opts.map { it.id }.filter { it in new }.joinToString(",") }

/** Submitted, and still complete. skip_ exists only while DEMO is true: a part can be left without filling it in. */
fun full(s: Sec, a: A) = a("done_${s.id}") != "" && (missing(s, a) == 0 || a("skip_${s.id}") != "")
/** While DEMO is true every part is open from the start, in any order. For real farmers the sections open one after the other. The farm ID comes with the project KYC, and the training opens with it. */
fun isOpen(id: String, a: A, all: Boolean = BuildConfig.DEMO): Boolean = all || if (id == "read") isOpen("pipe", a, false) && full(PIPE, a) else when (id) { "reg" -> full(PRE, a) && ruledOut(a).isEmpty(); "project", "kyc" -> isOpen("reg", a, false) && full(REGISTRATION, a); "farm" -> isOpen("project", a, false) && full(PROJECT, a) && (a("consent") == "yes" || a("skip_project") != "")
    "five", "awd", "pipe", "measure" -> isOpen("farm", a, false) && full(FARM, a); "last" -> isOpen("five", a, false) && full(FIVE, a); "coming" -> isOpen("last", a, false) && full(LAST, a); "end" -> isOpen("coming", a, false) && full(COMING, a); else -> false }

/** Why a field cannot join. These answers rule it out under the rice protocol of Isometric (irrigated fields only, paddy in the years before,
 *  no forest or wetland cleared in the last 10 years) and Verra VM0051 (AWD must be new). Everything that is only unclear stays open. */
fun ruledOut(a: A): List<String> { val l = mutableListOf<String>()
    if (a("water") == "rain") l += w("Your field gets only rain water. AWD needs a pump or a canal.", "आपके खेत में केवल बारिश का पानी आता है। AWD के लिए पंप या नहर चाहिए।")
    if (a("years") == "none") l += w("No paddy was grown here in the last three years.", "पिछले तीन साल में यहाँ धान नहीं लगाया गया।")
    if (a("before") == "wild" || a("before") == "wet") l += w("This land was forest or wetland 10 years ago.", "10 साल पहले यह ज़मीन जंगल या दलदल थी।")
    if (a("other") == "flag") l += w("This land is already in another carbon project.", "यह ज़मीन पहले से दूसरे कार्बन प्रोजेक्ट में है।")
    if (a("did_awd") == "yes") l += w("AWD is already done on this land.", "इस ज़मीन पर पहले से AWD हो रहा है।")
    return l }

/* ---------- the farm ID ---------- */
private fun letters(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).uppercase(java.util.Locale.ENGLISH).filter { it in 'A'..'Z' }
private val TITLES = setOf("S", "SH", "SHRI", "SMT", "SARDAR", "SARDARNI", "DR", "MR", "MRS", "MS")
/** The same form as in Padia Field: LA_PA_PA_GURSE_PLT_2001 = village, block, district, the first name and a number.
 *  There is no server yet to count, so the number comes from the mobile number: the same farmer gets the same farm ID on every phone. */
fun farmId(a: A, latin: (String) -> String = { it }): String { fun two(s: String) = (letters(latin(s)) + "XX").take(2)
    val first = latin(a("name")).split(Regex("\\s+")).map { letters(it) }.firstOrNull { it.isNotEmpty() && it !in TITLES } ?: "FARM"
    var n = 7L; a("phone").forEach { n = (n * 31 + it.code) % 1_000_003 }; return "${two(a("village"))}_${two(a("block"))}_${two(a("district"))}_${first.take(5)}_PLT_${2001 + n % 7999}" }

/* ---------- the field ---------- */
/** "30.1 76.2;30.2 76.2" as places. */
fun spots(v: String) = v.split(";").mapNotNull { x -> x.split(" ").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }?.let { it[0] to it[1] } }
/** Places as metres from the first one. */
fun flat(l: List<Pair<Double, Double>>): List<Pair<Float, Float>> { val z = l.firstOrNull() ?: return emptyList(); val k = 111_320 * Math.cos(Math.toRadians(z.first)); return l.map { ((it.second - z.second) * k).toFloat() to ((z.first - it.first) * 110_540).toFloat() } }
/** The other way round: the field of the app (metres from its first point) as places on the earth. */
fun onEarth(org: String, map: String): String { val (lat, lon) = org.split(" ").map { it.toDouble() }; val k = 111_320 * Math.cos(Math.toRadians(lat)); return shape(map).joinToString(";") { (x, y) -> String.format(java.util.Locale.ENGLISH, "%.6f %.6f", lat - y / 110_540, lon + x / k) } }
/** The way between two places in metres. */
fun metres(p: Pair<Double, Double>, q: Pair<Double, Double>): Double { val x = Math.toRadians(q.second - p.second) * Math.cos(Math.toRadians((p.first + q.first) / 2)); return Math.hypot(x, Math.toRadians(q.first - p.first)) * 6_371_000 }
/** Is this place inside the field? */
fun inside(p: Pair<Double, Double>, l: List<Pair<Double, Double>>): Boolean { var is1 = false; var j = l.lastIndex; for (i in l.indices) { val (a, b) = l[i]; val (c, d) = l[j]; if ((a > p.first) != (c > p.first) && p.second < (d - b) * (p.first - a) / (c - a) + b) is1 = !is1; j = i }; return is1 }
/** Do two sides of the shape cross each other? */
fun crosses(p: List<Pair<Float, Float>>): Boolean { val n = p.size; fun side(a: Pair<Float, Float>, b: Pair<Float, Float>, c: Pair<Float, Float>) = (b.first - a.first).toDouble() * (c.second - a.second) - (b.second - a.second).toDouble() * (c.first - a.first)
    for (i in 0 until n) for (j in i + 2 until n) { if (i == 0 && j == n - 1) continue; val a = p[i]; val b = p[i + 1]; val c = p[j]; val d = p[(j + 1) % n]; if (side(a, b, c) * side(a, b, d) < 0 && side(c, d, a) * side(c, d, b) < 0) return true }
    return false }

/* ---------- the texts to read. A lawyer must check them; the name of the project developer is still an empty line. ---------- */
fun note(id: String): List<String> = when (id) {
    "pipe_note" -> listOf(w("The AWD pipe is 30 cm long. The lower half has holes, the upper half has no holes.", "AWD पाइप 30 सेमी लंबा है। नीचे के आधे हिस्से में छेद हैं, ऊपर के आधे हिस्से में छेद नहीं हैं।"), w("Put the half with the holes into the soil: 15 cm below the ground.", "छेद वाला आधा हिस्सा मिट्टी में डालिए: ज़मीन के 15 सेमी नीचे।"), w("The other half stays above the ground: 15 cm.", "दूसरा आधा हिस्सा ज़मीन के ऊपर रहता है: 15 सेमी।"),
        w("Take the mud out of the pipe, down to the bottom. Then the pipe shows the water in the soil.", "पाइप के अंदर की मिट्टी नीचे तक निकाल दीजिए। तब पाइप मिट्टी का पानी दिखाता है।"), w("Choose a place that is easy to reach, about 1 metre away from the bund.", "ऐसी जगह चुनिए जहाँ पहुँचना आसान हो, मेड़ से लगभग 1 मीटर दूर।"))
    "carbon_note" -> listOf(w("You are joining an AWD project: Alternate Wetting and Drying. You will need to flood the field up to a maximum level, and then let the water go below the surface of the soil before you flood it again.", "आप एक AWD प्रोजेक्ट में जुड़ रहे हैं: बारी-बारी से गीला करना और सुखाना। आपको खेत में अधिकतम स्तर तक पानी भरना होगा, और फिर दोबारा पानी भरने से पहले पानी को मिट्टी की सतह से नीचे जाने देना होगा।"),
        w("It saves water. It saves electricity, and it reduces methane emissions from your field.", "इससे पानी बचता है। इससे बिजली बचती है, और आपके खेत से मीथेन गैस कम निकलती है।"),
        w("Successfully implementing AWD can give you methane reduction credits that reward you with money.", "AWD को सफलतापूर्वक अपनाने पर आपको मीथेन घटाने के क्रेडिट मिल सकते हैं, जिनसे आपको पैसा मिलता है।"),
        w("Joining this project is completely voluntary.", "इस प्रोजेक्ट में जुड़ना पूरी तरह आपकी इच्छा पर है।"))
    "consent_note" -> listOf(w("We ask about you, your farm and your crops, and we mark your field on a map.", "हम आपसे आपके, आपके खेत और फ़सलों के बारे में पूछते हैं, और खेत को नक्शे पर बनाते हैं।"),
        w("During the season our team visits the field and measures the water.", "सीज़न के दौरान हमारी टीम खेत पर आकर पानी नापती है।"),
        w("We use this information only for the project. Your name and your ID are kept private.", "यह जानकारी केवल प्रोजेक्ट के लिए है। आपका नाम और पहचान पत्र गुप्त रखे जाते हैं।"),
        w("The programme is completely voluntary.", "यह कार्यक्रम पूरी तरह से आपकी इच्छा पर है।"))
    "agreement_note" -> listOf(w("This agreement is between you and ____________ (project developer).", "यह समझौता आपके और ____________ (प्रोजेक्ट डेवलपर) के बीच है।"),
        w("1. I join by my own choice and do AWD on the land in this form.", "1. मैं अपनी मर्ज़ी से जुड़ रहा हूँ और इस फ़ॉर्म की ज़मीन पर AWD करूँगा।"),
        w("2. AWD pipes, visits, measuring and photos are allowed on this land.", "2. इस ज़मीन पर AWD पाइप, टीम का आना, नाप और फ़ोटो की अनुमति है।"),
        w("3. The carbon credits of this land go to the project developer. The land joins no other carbon project.", "3. इस ज़मीन के कार्बन क्रेडिट प्रोजेक्ट डेवलपर के होंगे। यह ज़मीन किसी दूसरे कार्बन प्रोजेक्ट में नहीं जाएगी।"),
        w("4. The project developer gives training and help, and pays me the agreed part of the money.", "4. प्रोजेक्ट डेवलपर ट्रेनिंग और मदद देगा, और पैसे का तय हिस्सा मुझे देगा।"),
        w("5. What I have written here is true.", "5. मैंने यहाँ जो लिखा है, वह सच है।"))
    else -> listOf(w("I own this land. This land may join the AWD project.", "मैं इस ज़मीन का मालिक हूँ। यह ज़मीन AWD प्रोजेक्ट में शामिल हो सकती है।"),
        w("AWD pipes and visits of the team are allowed on it.", "इस पर AWD पाइप लगाने और टीम के आने की अनुमति है।"),
        w("The project money is paid as written in this form. I will not ask for anything more.", "प्रोजेक्ट का पैसा इस फ़ॉर्म के अनुसार दिया जाएगा। मैं इससे ज़्यादा कुछ नहीं माँगूँगा।"))
}
