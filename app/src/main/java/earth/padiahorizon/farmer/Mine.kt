package earth.padiahorizon.farmer

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

/* The Advisor and the farmer's own answers: "How many acres have I put in the project?" The words are in assets/mine.txt, the same file and the same rules as on the website (web/mine.js).
   This runs on the phone. These questions and answers are never sent anywhere. The Advisor itself is not changed: only questions about the own answers are taken out before it (AdvisorPage.kt). */
class Subjects(val groups: Map<String, List<String>>, val asks: List<Pair<String, List<String>>>)
private val MARKS = Regex("[\\u0300-\\u036f\\u093c\\u09bc\\u0a3c\\u0abc\\u0b3c\\u200b-\\u200d]"); private val GAPS = Regex("[^\\p{L}\\p{M}\\p{N}]+")
/** Letters without marks that people write differently: capital letters, dots below, signs. */
private fun plain(t: String) = " " + Normalizer.normalize(t, Normalizer.Form.NFD).lowercase(java.util.Locale.ENGLISH).replace(MARKS, "").replace(GAPS, " ").trim() + " "

/** lines: the file mine.txt. */
fun subjects(lines: List<String>): Subjects { val groups = mutableMapOf<String, List<String>>(); val asks = mutableListOf<Pair<String, List<String>>>()
    for (x in lines) { val p = x.split("\t"); if (x.startsWith("#") || p.size < 2) continue; if (x[0] == '=') asks += p[0].drop(1) to p[1].split(" ") else groups[p[0]] = p[1].split(",").map { k -> if (k.endsWith("_")) plain(k.dropLast(1)) else plain(k).trimEnd() } }
    return Subjects(groups, asks) }
/** What this question asks about the farmer: "project_land", "about" ... or "me": something else of the own answers, or "". */
fun asksAbout(text: String, s: Subjects): String { val t = plain(text); fun has(g: String) = s.groups.getValue(g).any { it in t }
    return s.asks.firstOrNull { (_, l) -> l.all { g -> if (g[0] == '!') !has(g.drop(1)) else has(g) } }?.first ?: if (has("ME") && !has("SHOULD") && !has("TROUBLE")) "me" else "" }
/** The answered question that has most words of this text, or null. Nearly all words must be there, because every other question belongs to the Advisor. */
fun closest(text: String, all: List<Pair<String, String>>): Pair<String, String>? { fun stems(t: String) = plain(t).split(" ").filter { it.length > 2 }.map { it.take(5) }.toSet()
    val mine = stems(text); val sets = all.map { stems(it.first) }; val n = sets.flatten().groupingBy { it }.eachCount()
    val (points, i) = sets.mapIndexed { i, s -> mine.filter { it in s }.sumOf { minOf(1.0, 3.0 / n.getValue(it)) } to i }.maxByOrNull { it.first } ?: return null; return if (points > 1.2 && points >= mine.size * .7) all[i] else null }

private var known: Subjects? = null
/** The answered questions, each with its answer in words. */
private fun MainActivity.answered(): List<Triple<String, String, String>> { val a = get(); return listOf(REGISTRATION, PRE, PROJECT, FARM, FIVE, LAST, COMING, END, PIPE).flatMap { s -> pages(s, a).flatMap { p -> var of = ""; asked(p, a).mapNotNull { q -> if (q.kind == K.HEAD) of = q.text + ": "; if (told(q) || a(q.id) == "") null else Triple(q.id, of + q.text, if (q.id == "project_land" || q.id == "parcel_acres") say("{0} acres", "{0} एकड़", a(q.id)) else told(q, a)) } } } }
/** What the farmer has told about this subject, in the language on the screen: what, and the answer. Or null when nothing fits. */
private fun MainActivity.fromAnswers(what: String, text: String): List<Pair<String, String?>>? { val a = get(); val all = answered()
    fun row(k: String, v: String): List<Pair<String, String?>> = if (v == "") emptyList() else listOf(k.trimEnd('?', '？', '؟', ' ') to v)
    fun of(f: (String) -> Boolean) = all.filter { f(it.first) }.flatMap { row(it.second, it.third) }
    fun ids(vararg l: String) = l.flatMap { id -> of { it == id } }
    fun line(t: String): List<Pair<String, String?>> = listOf(t to null)
    fun phone() = row(w("Mobile number", "मोबाइल नंबर"), a("phone"))
    fun id() = row(w("Farm ID", "खेत आईडी"), a("farm_id"))
    fun name() = row(w("Name", "नाम"), a("name").let { if (it == "") "" else shownName(it, a) })
    fun place() = row(w("Village", "गाँव"), listOf(a("village"), a("block"), a("district"), a("state").split("_").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }).filter { it != "" }.distinct().joinToString(", "))
    fun map() = spots(a("map")).let { if (it.size > 2) line(say("Your field: {0} acres", "आपका खेत: {0} एकड़", short(acres(flat(it))))) else emptyList() }
    fun next() = nextStep()?.let { line(say("Your next step is: {0}.", "आपका अगला चरण है: {0}।", it)) }.orEmpty()
    fun step() = row(w("Complete", "पूरा हुआ"), stepsDone().joinToString(", ")) + next()
    fun reading() = readings(a("readings")).let { l -> l.firstOrNull()?.let { r -> line(say("Readings: {0}", "नाप: {0}", l.size)) + line(levelText(r.level, r.inner)) + line(say("Outside: {0} cm. Water inside: {1} cm.", "बाहर: {0} सेमी। अंदर पानी: {1} सेमी।", short(r.out), short(r.inner))) + line(advice(r.level, r.inner)) }.orEmpty() }
    val l = when (what) { "about" -> name() + phone() + place() + id() + ids("gender", "age", "acres", "project_land", "parcel_acres") + map() + ids("water", "land_holder") + of { Regex("last_\\d+_.").matches(it) } + reading() + step()
        "farm_id" -> id(); "project_land" -> ids("project_land") + map(); "map" -> map(); "acres" -> ids("acres"); "land" -> ids("acres", "project_land", "parcel_acres") + map(); "yield" -> of { it.endsWith("_yield") }; "food" -> of { it.endsWith("_food") }; "crops" -> of { Regex("(last|crops|end)_\\d+_.").matches(it) }
        "bank" -> ids("bank_holder", "bank_account", "bank_ifsc"); "phone" -> phone(); "card" -> ids("id_type", "id_last4"); "place" -> place(); "name" -> name(); "age" -> ids("age", "gender"); "reading" -> reading(); "water" -> ids("water"); "step" -> step()
        else -> closest(text, all.map { it.second to it.third })?.let { row(it.first, it.second) } ?: return null }
    return l.ifEmpty { line(w("You have not answered this yet.", "आपने इसका जवाब अभी नहीं दिया है।")) + next() } }
/** The answer in the form of the Advisor's page, in English and in Hindi. null: the question is not about the own answers. */
internal fun MainActivity.ownAnswer(body: String): String? { val o = JSONObject(body); val t = o.optString("text").trim(); val state = o.optJSONObject("state") ?: JSONObject()
    if (t == "" || t[0] == '#' || o.has("photo")) return null; val back = !state.isNull("asked") && state.optString("asked") != ""; if (back && t.any { it.isDigit() }) return null   // the Advisor has asked something, and this is the answer
    val s = known ?: subjects(assets.open("mine.txt").bufferedReader().use { it.readLines() }).also { known = it }; val what = asksAbout(t, s); if (what == "" || what == "me" && back) return null
    val was = lang; val (en, hi) = try { speakIn("en"); val x = fromAnswers(what, t); speakIn("hi"); x to fromAnswers(what, t) } finally { speakIn(was) }; if (en == null || hi == null) return null
    fun words(l: List<Pair<String, String?>>, dot: String) = l.joinToString("\n") { (k, v) -> (if (v == null) k else "$k: $v").let { if (it.last() in ".।") it else it + dot } }
    val english = Regex("\\b(how|what|which|my|who|when|where|tell|did|have|am|i)\\b", RegexOption.IGNORE_CASE).containsMatchIn(t)
    return JSONObject().put("kind", "answer").put("src", "").put("via", "own").put("topics", JSONArray().put("own")).put("en", words(en, ".")).put("text", if (english) words(en, ".") else words(hi, "।")).put("plain", "own answers").put("state", state.put("lang", if (english) "en" else "hi")).toString() }
