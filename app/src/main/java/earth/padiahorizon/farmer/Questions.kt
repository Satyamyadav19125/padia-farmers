package earth.padiahorizon.farmer

import kotlin.math.abs

/** The questions, the same as in Padia Carbon Forms. */
enum class Kind { ID, PICK, MULTI, YESNO, NUM, FIELDS, PHONE, MAP, PHOTO, NOTE, CHECK, TEACH, PAPER, SHARE, MONTHS }
class O(val id: String, private val en: String, private val hi: String = en) { val text get() = w(en, hi); fun named(n: String) = O(n, en, hi) }
/** One thing to type or count. first = where the counting starts. */
class F(val id: String, private val en: String, private val hi: String, val first: String = "", val step: Double = 1.0, val digits: Boolean = false, val max: Int = 40) { val text get() = w(en, hi); fun of(y: Int) = F("$id@$y", en, hi, first, step, digits, max) }
class Q(val id: String, val kind: Kind, private val en: String, private val hi: String, val opts: List<O> = emptyList(), val fields: List<F> = emptyList(), private val subEn: String = "", private val subHi: String = "",
        val short: O = O(id, en, hi), val stop: String = "", val stopHi: String = "", val none: Boolean = false, val year: Int = 0, val level: Int = 0, val need: String = "") {
    val text get() = (if (year > 0) "$year. " else "") + w(en, hi); val sub get() = w(subEn, subHi)
    /** The same question, said to the farmer. */
    fun say(en: String, hi: String, subEn: String = "", subHi: String = "") = Q(id, kind, en, hi, opts, fields, subEn, subHi, short, stop, stopHi, none, year, level, need)
    fun of(y: Int) = Q("$id@$y", kind, en, hi, opts, fields.map { it.of(y) }, subEn, subHi, short, stop, stopHi, none, y, level, need)
}
private const val SUBS = "Choose all that are true"; private const val SUBH = "जितने सही हों, सब चुनिए"
val YEARS = listOf(2025, 2024, 2023)

/** Registration is only the phone number and the name (welcomePage). The card belongs to the project enrollment. The field is measured once: before the advisor opens, or with the pre-enrollment. */
val CARD = Q("idc", Kind.ID, "Scan any one ID proof", "अपना कोई भी एक ID proof स्कैन कीजिए", short = O("", "ID proof", "ID proof"))
val LAND = Q("map", Kind.MAP, "Walk around your rice field", "अपने धान के खेत का चक्कर लगाइए", short = O("", "Rice field", "धान का खेत"))
/** The pre-enrollment form on the home page. */
val FORM = listOf(
    Q("acres", Kind.NUM, "How many acres of rice do you grow?", "आप कितने एकड़ में धान लगाते हैं?", fields = listOf(F("acres", "acres", "एकड़", "1", .5)), short = O("", "Rice area", "धान की ज़मीन")),
    Q("water", Kind.MULTI, "Where does the water for your rice come from?", "धान में पानी कहाँ से आता है?", listOf(O("pump", "Pump", "पंप"), O("canal", "Canal", "नहर"), O("rain", "Rain", "बारिश")), subEn = SUBS, subHi = SUBH, short = O("", "Water", "पानी")),
    Q("years", Kind.MULTI, "In which years did you grow rice here?", "आपने यहाँ किस-किस साल धान लगाया?", YEARS.map { O("$it", "$it") }, subEn = SUBS, subHi = SUBH, none = true, short = O("", "Years of rice", "धान के साल")),
    Q("before", Kind.PICK, "What was here 10 years ago?", "10 साल पहले यहाँ क्या था?", listOf(O("farm", "Field", "खेत"), O("wild", "Forest", "जंगल"), O("wet", "Wetland", "दलदल")), short = O("", "10 years ago", "10 साल पहले")),
    Q("other", Kind.PICK, "Is this field already in a carbon project?", "क्या यह खेत पहले से किसी कार्बन प्रोजेक्ट में है?", listOf(O("free", "No", "नहीं"), O("flag", "Yes", "हाँ"), O("dunno", "I don’t know", "पता नहीं")), short = O("", "Other carbon project", "दूसरा कार्बन प्रोजेक्ट")),
    Q("did_awd", Kind.YESNO, "Have you done AWD on this field before?", "क्या आपने इस खेत में पहले AWD किया है?", subEn = "AWD means: the field dries a little before you give water again.", subHi = "AWD यानी दोबारा पानी देने से पहले खेत को थोड़ा सूखने देना।", short = O("", "AWD before", "पहले AWD")),
    Q("plant", Kind.PICK, "How do you plant your rice?", "आप धान कैसे लगाते हैं?", listOf(O("hand", "By hand", "हाथ से"), O("mach", "By machine", "मशीन से"), O("seed", "Direct seeding", "सीधी बिजाई")), short = O("", "Planting", "धान की रोपाई")))
/** Asked again by the field assistant. */
val ALARM = FORM.filter { it.id != "acres" && it.id != "did_awd" }
val SOCIAL = listOf(
    Q("photo", Kind.PHOTO, "Your picture", "आपकी फ़ोटो"),
    Q("age", Kind.NUM, "How old are you?", "आपकी उम्र कितनी है?", fields = listOf(F("age", "years", "साल", "")), short = O("", "Age", "उम्र")),
    Q("gender", Kind.PICK, "Are you a man or a woman?", "आप पुरुष हैं या महिला?", listOf(O("m", "Man", "पुरुष"), O("f", "Woman", "महिला"), O("o", "Other", "अन्य"))),
    Q("school", Kind.PICK, "How far did you study?", "आप कहाँ तक पढ़े हैं?", listOf(O("0", "Never went", "नहीं गए"), O("5", "Up to class 5", "5वीं तक"), O("10", "Up to class 10", "10वीं तक"), O("12", "Up to class 12", "12वीं तक"), O("c", "College", "कॉलेज"))),
    Q("wa", Kind.YESNO, "Do you use WhatsApp?", "क्या आप WhatsApp चलाते हैं?"))

private val PAST = listOf(
    Q("crops", Kind.PICK, "How many rice crops did you grow?", "साल में कितनी बार धान लगाया?", listOf(O("1", "One", "एक बार"), O("2", "Two", "दो बार"), O("3", "Three", "तीन बार")), short = O("", "Rice crops", "धान की फ़सलें")),
    Q("dry", Kind.PICK, "How many times did it go dry?", "खेत कितनी बार सूखा?", listOf(O("0", "Never", "कभी नहीं"), O("1", "One time", "एक बार"), O("2", "Many times", "कई बार")), short = O("", "Drying", "खेत सूखना")),
    Q("pre", Kind.PICK, "The month before planting?", "रोपाई से एक महीना पहले खेत कैसा था?", listOf(O("wet", "Water in it", "पानी भरा था"), O("dry", "Dry", "सूखा था")), short = O("", "Water before planting", "रोपाई से पहले पानी")),
    Q("variety", Kind.MULTI, "Which variety?", "कौन सी किस्म लगाई?", listOf(O("PR 126", "PR 126"), O("PR 121", "PR 121"), O("PR 114", "PR 114"), O("Pusa 44", "Pusa 44", "पूसा 44"), O("Basmati", "Basmati", "बासमती")), listOf(F("variety2", "Another variety", "दूसरी किस्म")), short = O("", "Variety", "किस्म")),
    Q("dates", Kind.MONTHS, "Planted and harvested when?", "कब लगाया, कब काटा?", fields = listOf(F("planted", "Planted in", "कब लगाया?"), F("cut", "Harvested in", "कब काटा?")), short = O("", "Months", "महीने")),
    Q("yield", Kind.NUM, "How much rice did you get?", "कितना धान निकला?", fields = listOf(F("yield", "quintals per acre", "क्विंटल प्रति एकड़", "")), short = O("", "Rice yield", "पैदावार")),
    Q("fert", Kind.NUM, "How many bags did you use?", "कितनी बोरी डाली?", fields = listOf(F("urea", "Urea, bags per acre", "यूरिया, बोरी प्रति एकड़", "0", .5), F("dap", "DAP, bags per acre", "डीएपी, बोरी प्रति एकड़", "0", .5)), short = O("", "Fertiliser", "खाद")),
    Q("manure", Kind.PICK, "Which manure did you use?", "कौन सी देसी खाद डाली?", listOf(O("no", "None", "कोई नहीं"), O("fym", "Farmyard manure", "गोबर की खाद"), O("green", "Green manure", "हरी खाद")), short = O("", "Manure", "गोबर या हरी खाद")),
    Q("mamt", Kind.NUM, "How many trolleys?", "कितनी ट्रॉली डाली?", fields = listOf(F("mamt", "trolleys per acre", "ट्रॉली प्रति एकड़", "", .5)), need = "manure"),
    Q("straw", Kind.PICK, "What happened to the straw?", "पराली का क्या किया?", listOf(O("stay", "Stayed in the field", "खेत में रही"), O("take", "Taken away", "बाहर ले गए"), O("burn", "Burned", "जला दी")), short = O("", "Straw", "पराली")),
    Q("used", Kind.MULTI, "Which of these did you use?", "इनमें से क्या-क्या इस्तेमाल किया?", listOf(O("tractor", "Tractor", "ट्रैक्टर"), O("lime", "Lime", "चूना"), O("diesel", "Diesel pump", "डीज़ल पंप")), subEn = SUBS, subHi = SUBH, short = O("", "Tractor, lime, diesel", "ट्रैक्टर, चूना, डीज़ल"), none = true))
private const val EXE = "The phone can’t read the photo yet. Please type it."; private const val EXH = "फ़ोन अभी फ़ोटो नहीं पढ़ सकता। कृपया खुद लिखिए।"

/** What the field assistant asks. Some steps come only after certain answers. */
fun enrollment(a: Map<String, String>): List<Q> {
    val l = mutableListOf<Q>(); val name = a["name"].orEmpty()
    fun past(q: Q, y: Int) { if (q.need.isEmpty() || a["${q.need}@$y"] == "fym") l += q.of(y) }
    l += Q("join", Kind.YESNO, "Does this farmer want to join?", "क्या किसान जुड़ना चाहते हैं?")
    if (a["join"] == "n") { l += Q("note", Kind.NOTE, "What did the farmer say?", "किसान ने क्या कहा?"); return l }
    l += Q("check", Kind.CHECK, "Ask again, tick each one", "फिर से पूछिए, हर एक पर टिक कीजिए")
    l += CARD   // only when the farmer is alone
    if (a["idc"] != "typed") l += Q("idn", Kind.FIELDS, "What is on the ID card?", "कार्ड पर क्या लिखा है?", fields = listOf(F("name", "Name", "नाम"), F("four", "Last 4 characters", "आखिरी 4 अंक", max = 4)), subEn = "The farmer’s phone can’t read the card yet. Please type it.", subHi = "किसान का फ़ोन अभी कार्ड नहीं पढ़ सकता। कृपया खुद लिखिए।")
    l += Q("idm", Kind.YESNO, "Does the ID card match the farmer?", "क्या यह कार्ड इन्हीं किसान का है?", stop = "The ID card is not this farmer’s.", stopHi = "यह कार्ड इन किसान का नहीं है।")
    l += Q("land", Kind.PHOTO, "Photo of the land ownership record", "ज़मीन के मालिकाना हक़ के काग़ज़ की फ़ोटो")
    l += Q("landf", Kind.FIELDS, "What is on the land record?", "ज़मीन के काग़ज़ पर क्या लिखा है?", fields = listOf(F("landno", "Record number", "खसरा नंबर", ""), F("landname", "Name on it", "किसका नाम है", name)), subEn = EXE, subHi = EXH)
    l += Q("own", Kind.YESNO, "Is the land in the farmer’s name?", "क्या ज़मीन किसान के नाम है?")
    if (a["own"] == "n") {
        l += Q("owner", Kind.FIELDS, "Who owns the land?", "ज़मीन का मालिक कौन है?", fields = listOf(F("oname", "Name", "नाम"), F("ophone", "Phone number", "फ़ोन नंबर", digits = true, max = 10)))
        l += Q("share", Kind.SHARE, "How is the money shared?", "पैसा कैसे बँटेगा?")
        l += Q("noc", Kind.PAPER, "The owner’s letter (NOC)", "मालिक की चिट्ठी (NOC)", stop = "The owner did not agree.", stopHi = "मालिक ने मना किया।")
    }
    l += Q("bank", Kind.PHOTO, "Photo of the passbook", "पासबुक की फ़ोटो")
    l += Q("bankf", Kind.FIELDS, "What is on the passbook?", "पासबुक पर क्या लिखा है?", fields = listOf(F("bname", "Name", "नाम", name), F("bacc", "Account number", "खाता नंबर", "", digits = true, max = 18), F("ifsc", "IFSC", "IFSC", "", max = 11)), subEn = EXE, subHi = EXH)
    l += Q("t1", Kind.TEACH, "The pipe shows the water", "पाइप पानी दिखाता है", subEn = "Put the ruler in the pipe to measure it.", subHi = "पाइप में रूलर डालकर पानी नापिए।", level = 20)
    l += Q("t0", Kind.TEACH, "First 3 weeks: keep water in", "पहले 3 हफ़्ते पानी रखिए", subEn = "The young plants need it.", subHi = "छोटे पौधों को इसकी ज़रूरत है।", level = 20)
    l += Q("t2", Kind.TEACH, "Then let the water go down", "फिर पानी को नीचे जाने दीजिए", subEn = "The roots still have water.", subHi = "जड़ों को पानी मिलता रहता है।", level = 11)
    l += Q("t3", Kind.TEACH, "Ruler says 5? Water again", "रूलर पर 5 आए, तो फिर पानी दीजिए", subEn = "The water is now 10 cm below the soil. Fill until 5 cm stands in the field.", subHi = "अब पानी मिट्टी से 10 सेंटीमीटर नीचे है। खेत में 5 सेंटीमीटर पानी भरिए।", level = 5)
    l += Q("t4", Kind.TEACH, "Flowering? Keep the water in", "फूल आएँ, तो पानी रखिए", subEn = "From 10 days before to 10 days after.", subHi = "फूल आने से 10 दिन पहले से 10 दिन बाद तक।", level = 20)
    l += Q("quiz", Kind.PICK, "When will you water again?", "आप फिर पानी कब देंगे?", listOf(O("20", "Ruler says 20", "रूलर पर 20"), O("10", "Ruler says 10", "रूलर पर 10"), O("5", "Ruler says 5", "रूलर पर 5")))
    l += Q("tphoto", Kind.PHOTO, "Photo of the training", "ट्रेनिंग की फ़ोटो")
    l += Q("awd", Kind.PAPER, "Paper 1 of 2: AWD training", "काग़ज़ 1: AWD ट्रेनिंग", stop = "The farmer did not agree to do AWD.", stopHi = "किसान ने AWD के लिए मना किया।")
    l += Q("shape", Kind.YESNO, "Is this map right?", "क्या यह नक्शा सही है?")
    l += Q("inout", Kind.YESNO, "Can water come in and go out?", "क्या पानी आ और निकल सकता है?", stop = "The water can’t be controlled.", stopHi = "खेत का पानी काबू में नहीं रहता।")
    PAST.forEach { past(it, YEARS[0]) }
    l += Q("same", Kind.YESNO, "Same in 2024 and 2023?", "क्या 2024 और 2023 में भी ऐसा ही था?")
    if (a["same"] == "n") { l += Q("diff", Kind.MULTI, "What was different?", "क्या अलग था?", PAST.filter { it.need.isEmpty() }.map { it.short.named(it.id) })
        val d = a["diff"].orEmpty().split(","); YEARS.drop(1).forEach { y -> PAST.forEach { q -> if (q.need.ifEmpty { q.id } in d) past(q, y) } } }
    l += Q("consent", Kind.PAPER, "Paper 2 of 2: joining the project", "काग़ज़ 2: प्रोजेक्ट में जुड़ना", stop = "The farmer did not sign.", stopHi = "किसान ने साइन नहीं किया।")
    return l
}
/** Only the questions that the update brought. alone = the farmer answers without a field assistant. */
fun enrollment(a: Map<String, String>, steps: String, alone: Boolean): List<Q> { val on = steps.split(",").toSet(); return enrollment(a).filter { it.id.substringBefore("@") in on }.map { if (alone) mine(it) else it } }
private fun mine(q: Q): Q = when (q.id) {
    "join" -> q.say("Do you want to join this project?", "क्या आप इस प्रोजेक्ट में जुड़ना चाहते हैं?")
    "idn" -> q.say("What is written on your ID card?", "आपके कार्ड पर क्या लिखा है?", "The number stays on your phone.", "नंबर आपके फ़ोन में ही रहेगा।")
    "land" -> q.say("Take a photo of your land record", "अपनी ज़मीन के काग़ज़ की फ़ोटो लीजिए")
    "own" -> q.say("Is the land in your name?", "क्या ज़मीन आपके नाम है?")
    "bank" -> q.say("Take a photo of your passbook", "अपनी पासबुक की फ़ोटो लीजिए")
    "bankf" -> q.say("What is written on the passbook?", "पासबुक पर क्या लिखा है?", "The money comes here. The number stays on your phone for now.", "पैसा यहीं आएगा। नंबर अभी आपके फ़ोन में ही रहेगा।")
    "awd" -> q.say("Do you agree to do AWD?", "क्या आप AWD करने के लिए राज़ी हैं?")
    "consent" -> q.say("Do you agree to join?", "क्या आप जुड़ने के लिए राज़ी हैं?")
    else -> q }
val MONTHS = listOf("January" to "जनवरी", "February" to "फ़रवरी", "March" to "मार्च", "April" to "अप्रैल", "May" to "मई", "June" to "जून", "July" to "जुलाई", "August" to "अगस्त", "September" to "सितंबर", "October" to "अक्टूबर", "November" to "नवंबर", "December" to "दिसंबर")

/** The papers. ______ is a blank, filled in when the answer is known. Drafts: a lawyer must check them. */
fun paper(id: String, a: Map<String, String>): List<String> { val b = "________"; val n = a["name"] ?: b; val sh = a["share"]?.toIntOrNull()
    return when (id) {
        "awd" -> listOf(w("I, $n, was trained in alternate wetting and drying (AWD) on $b. I understood it.", "मैंने, $n, तारीख $b को AWD (खेत को बारी-बारी से गीला और सूखा रखना) की ट्रेनिंग ली। मैं इसे समझ गया/गई हूँ।"),
            w("For the first 21 days after flooding, I keep water in the field.", "पानी भरने के बाद पहले 21 दिन मैं खेत में पानी रखूँगा/रखूँगी।"),
            w("Then I let the field dry until the water is 10 cm below the ground. The ruler in the pipe then says 5.", "फिर मैं खेत को सूखने दूँगा/दूँगी, जब तक पानी ज़मीन से 10 सेंटीमीटर नीचे न पहुँचे। तब पाइप में रूलर पर 5 दिखेगा।"),
            w("Then I irrigate again, up to 5 cm above the ground.", "फिर मैं दोबारा सिंचाई करूँगा/करूँगी, ज़मीन से 5 सेंटीमीटर ऊपर तक।"),
            w("From 10 days before flowering to 10 days after, I keep the field flooded.", "फूल आने से 10 दिन पहले से 10 दिन बाद तक मैं खेत में पानी रखूँगा/रखूँगी।"),
            w("I leave the pipe in its place, and I send photos of the water level.", "मैं पाइप को उसकी जगह पर रहने दूँगा/दूँगी और पानी के स्तर की फ़ोटो भेजूँगा/भेजूँगी।"),
            w("If I can’t follow this, I tell the field assistant.", "अगर मैं यह न कर पाऊँ, तो फ़ील्ड असिस्टेंट को बताऊँगा/बताऊँगी।"))
        "noc" -> listOf(w("I, ${a["oname"] ?: b}, own this land. Record number: ${a["landno"] ?: b}.", "मैं, ${a["oname"] ?: b}, इस ज़मीन का मालिक हूँ। खसरा नंबर: ${a["landno"] ?: b}।"), w("$n farms it.", "इस पर $n खेती करते हैं।"),
            w("I have no objection to the carbon project, from the year $b to $b.", "मुझे साल $b से $b तक कार्बन प्रोजेक्ट पर कोई आपत्ति नहीं है।"), w("The project may get the carbon credits from this land.", "इस ज़मीन के कार्बन क्रेडिट प्रोजेक्ट को मिल सकते हैं।"),
            w("The money is shared: farmer ${sh ?: b} %, owner ${sh?.let { 100 - it } ?: b} %.", "पैसा ऐसे बँटेगा: किसान ${sh ?: b} %, मालिक ${sh?.let { 100 - it } ?: b} %।"))
        else -> listOf(w("My name is $n. My village is $b.", "मेरा नाम $n है। मेरा गाँव $b है।"), w("I want to give my ${a["acres"] ?: b} ${if (a["acres"] == "1") "acre" else "acres"} of rice land to the carbon project, from the year $b to $b.", "मैं अपनी ${a["acres"] ?: b} एकड़ धान की ज़मीन कार्बन प्रोजेक्ट में देना चाहता/चाहती हूँ, साल $b से $b तक।"),
            w("This land is not in any other carbon project.", "यह ज़मीन किसी और कार्बन प्रोजेक्ट में नहीं है।"), w("The project gets the carbon credits. I get $b of the money.", "कार्बन क्रेडिट प्रोजेक्ट के होंगे। पैसे में मेरा हिस्सा $b होगा।"),
            w("The money comes only after the credits are sold. This can take up to 2 years.", "पैसा क्रेडिट बिकने के बाद ही मिलेगा। इसमें दो साल तक लग सकते हैं।"), w("The team and an independent checker may visit my field.", "टीम और एक स्वतंत्र जाँचकर्ता मेरे खेत पर आ सकते हैं।"),
            w("My answers about the last 3 years are true.", "पिछले 3 साल के बारे में मेरे जवाब सही हैं।"), w("This paper was read to me. I sign by my own choice.", "यह काग़ज़ मुझे पढ़कर सुनाया गया। मैं अपनी मर्ज़ी से साइन कर रहा/रही हूँ।")) } }

/** Why someone in the office has to look first. The farmer never sees this. */
fun flags(a: Map<String, String>): List<String> { val l = mutableListOf<String>(); val water = a["water"].orEmpty().split(",")
    if (water == listOf("rain")) l += w("Only rain water. AWD needs water that can be controlled.", "सिर्फ़ बारिश का पानी। AWD में पानी अपने काबू में होना चाहिए।")
    if (a["years"] != null && a["years"]!!.split(",").count { it in YEARS.map { y -> "$y" } } < 3) l += w("Rice was not grown in all 3 years.", "तीनों साल धान नहीं लगाया।")
    if (a["before"] == "wild" || a["before"] == "wet") l += w("Forest or wetland 10 years ago.", "10 साल पहले जंगल या दलदल था।")
    if (a["other"] == "flag") l += w("Already in another carbon project.", "पहले से किसी कार्बन प्रोजेक्ट में है।"); if (a["other"] == "dunno") l += w("Maybe in another carbon project.", "शायद किसी और कार्बन प्रोजेक्ट में है।")
    if (a["plant"] == "seed") l += w("Direct seeding. Check what the rulebook allows.", "सीधी बिजाई। नियम देखना है।")
    YEARS.forEach { y -> if (a["dry@$y"] == "2") l += w("$y: the field went dry many times. Maybe already AWD.", "$y: खेत कई बार सूखा। शायद पहले से AWD है।") }
    return l }

/** The size of a closed shape. Points in metres. */
fun acres(p: List<Pair<Float, Float>>): Double { var s = 0.0; p.forEachIndexed { i, (x, y) -> val (u, v) = p[(i + 1) % p.size]; s += x.toDouble() * v - u.toDouble() * y }; return abs(s) / 2 / 4046.86 }
