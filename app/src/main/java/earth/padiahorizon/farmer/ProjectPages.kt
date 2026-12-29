package earth.padiahorizon.farmer

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.*
import android.location.*
import android.text.InputType
import android.view.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT as FULL
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT as WRAP
import android.widget.*
import androidx.core.location.LocationManagerCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/* The pages of the questions (Project.kt): one page after the other, the answers, the map and the photos. */
internal var section: Sec = REGISTRATION; private var pageNo = 0
private var marks = mapOf<String, String>()          // the answers that have to be corrected
private val before = mutableListOf<() -> Unit>()     // what has to be saved when Next is pressed: a signature
internal val GOLD = Color.parseColor("#ffe9a8")

internal fun MainActivity.get(): A = { id -> store.a["p.$id"].orEmpty() }
internal fun MainActivity.put(id: String, v: String?) { store.put("p.$id", v) }
private fun page(a: A) = pages(section, a).let { it[pageNo.coerceIn(0, it.lastIndex)] }
private fun row(c: Context, f: LinearLayout.() -> Unit) = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; f() }
private fun iso() = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
private fun locale() = if (lang == "en") Locale.ENGLISH else Locale(lang, "IN")
private fun shown(date: String) = dayOf(date)?.let { SimpleDateFormat("d MMMM yyyy", locale()).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(it * 86_400_000L)) }.orEmpty()

/* ---------- a wide tile: picture, name, where it stands ---------- */
internal fun MainActivity.tile(p: LinearLayout, pic: Int, name: String, state: String, ok: Boolean = false, off: Boolean = false, live: Boolean = false, stop: Boolean = false, f: () -> Unit) = p.addView(row(this) {
    background = if (live) Glow(Color.WHITE, good, dp(20).toFloat(), dp(6).toFloat(), true) else Glow(Color.WHITE, if (off) Color.parseColor("#a9b3ae") else ink, dp(20).toFloat(), dp(6).toFloat(), false)
    setPadding(dp(16), dp(9), dp(16), dp(9)); minimumHeight = dp(70); contentDescription = "$name, $state"; press(f)
    addView(ImageView(context).apply { setImageResource(pic); scaleType = ImageView.ScaleType.FIT_CENTER; if (off) { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }); alpha = .5f } }, LinearLayout.LayoutParams(dp(52), dp(44)).apply { marginEnd = dp(12) })
    addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(TextView(context).apply { style(name, 17f, true) }); addView(TextView(context).apply { style(state, 14f, color = if (stop) bad else if (ok) good else ink) }) }, LinearLayout.LayoutParams(0, WRAP, 1f))
    addView(ico(if (stop) "cross" else if (off) "lock" else if (ok) "tick" else "next", 24, if (stop) bad else if (ok) good else ink, if (ok) 3.4f else 2.4f), LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginStart = dp(8) })
}, LinearLayout.LayoutParams(FULL, WRAP).apply { setMargins(-dp(6), 0, -dp(6), 0) })

/* ---------- the mother sections: KYC, baseline survey, measurement (Field.kt) ---------- */
internal val GROUPS = mapOf("kyc" to listOf(PROJECT, FARM), "five" to BASELINE, "measure" to listOf(PIPE, READ)); internal var group = "five"
internal fun MainActivity.openGroup(id: String) { group = id; go(Screen.PROJ) }
internal fun MainActivity.groupPage(p: LinearLayout) { if (group == "measure") return measurePage(p); val a = get(); val all = GROUPS.getValue(group); p.bar(if (group == "kyc") "KYC" else w("Baseline survey", "बेसलाइन सर्वे")); p.addView(row(this) { addView(TextView(context).apply { style(a("farm_id"), 11.5f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f)); pills(this) }, wide(4)); p.space(6); val next = all.firstOrNull { isOpen(it.id, a) && !full(it, a) }
    all.forEachIndexed { i, s -> val open = isOpen(s.id, a); val ok = open && full(s, a); val n = if (open) missing(s, a) else 0
        tile(p, (if (group == "kyc") listOf(R.drawable.a_flag, R.drawable.a_field) else listOf(R.drawable.a_farm, R.drawable.a_t_form, R.drawable.a_hand))[i], s.text, if (s === PROJECT && ok && a("consent") == "no") w("You did not agree", "आप सहमत नहीं हुए") else if (ok) w("Complete", "पूरा हुआ") else if (s === FIVE) say("{0} of {1} complete", "{1} में से {0} पूरे", (1..5).count { yearDone(year(a) - it, a) }, 5) else if (s === COMING) w("You can leave answers empty", "जवाब खाली छोड़ सकते हैं") else if (n == 0) w("Open", "खुला है") else say("{0} questions left", "{0} सवाल बाकी", n), ok, !open, s === next) { if (open) openSection(s) else talk(w("Please complete the part above first.", "पहले ऊपर वाला भाग पूरा कीजिए।"), "lock") } } }

/* ---------- opening a section, and its answers ---------- */
internal fun MainActivity.openSection(s: Sec) { section = s; marks = emptyMap(); if (s === READ) startReading(); val a = get(); if (s === FIVE) return go(Screen.YEARS); if (full(s, a)) return go(Screen.PDONE)
    var fresh = false
    if (s === LAST) lastYear(a).forEach { x -> val from = "crops_${x.id}"; val to = "last_${x.id}"; if (a(to).isEmpty() && a(from).isNotEmpty()) { fresh = true; put(to, a(from)); put("${to}_other", a("${from}_other")); grown(a, from).forEach { c -> put("${to}_a_$c", a("${from}_a_$c")); put("${to}_v_$c", a("${from}_v_$c")) } } }   // told a moment ago, in the five years
    pageNo = if (fresh) 0 else firstOpen(s, get()); go(Screen.PQ) }
/** The season was different from the plan: the planned crops are filled in and can be changed. */
private fun MainActivity.fromPlan() { val a = get(); val y = endSeason(a).id; if (a("end_$y").isNotEmpty()) return; val plan = grown(a, "crops_$y"); put("end_$y", plan.joinToString(",")); put("end_${y}_other", a("crops_${y}_other")); plan.forEach { c -> put("end_${y}_a_$c", a("crops_${y}_a_$c")); put("end_${y}_v_$c", a("crops_${y}_v_$c")) } }
/** After a part is submitted: the page with the next part. When all parts of a mother section are complete, that is the page with the six steps. */
private fun MainActivity.up() { val g = GROUPS.entries.firstOrNull { section in it.value }; if (g != null && !g.value.all { full(it, get()) }) openGroup(g.key) else go(Screen.JOIN) }

/* ---------- the crops of five years: first the year, then its season, then the crops ---------- */
private var openYear = 0
private fun seasonDone(s: When, a: A) = a("crops_${s.id}") != "" && wrong(seasonOf(s, a), a) == null
private fun yearDone(y: Int, a: A) = fiveYears(a).filter { it.y == y }.all { seasonDone(it, a) }
private fun seasonOf(s: When, a: A) = pages(FIVE, a).first { it.qs[0].id == "crops_${s.id}" }.qs[0]
internal fun MainActivity.farmBar(p: LinearLayout, t: String) { p.bar(t); p.addView(row(this) { addView(TextView(context).apply { style(get()("farm_id"), 11.5f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f)); pills(this) }, wide(2)) }
internal fun MainActivity.yearsPage(p: LinearLayout) { val a = get(); farmBar(p, FIVE.text); p.words(w("Choose a year.", "साल चुनिए।"), 20f, true); p.space(4); val years = (1..5).map { year(a) - it }; val next = years.firstOrNull { !yearDone(it, a) }
    years.forEach { y -> val n = fiveYears(a).count { it.y == y && a("crops_${it.id}") != "" }; tile(p, R.drawable.a_farm, "$y", if (yearDone(y, a)) w("Complete", "पूरा हुआ") else say("{0} of {1} complete", "{1} में से {0} पूरे", n, 3), yearDone(y, a), false, y == next) { openYear = y; go(Screen.SEASONS) } }; p.space(6); skipPage(p) }
internal fun MainActivity.seasonsPage(p: LinearLayout) { val a = get(); farmBar(p, "$openYear"); p.words(w("Choose a season.", "सीज़न चुनिए।"), 20f, true); p.space(4); val l = fiveYears(a).filter { it.y == openYear }; val next = l.firstOrNull { a("crops_${it.id}") == "" }
    l.forEach { s -> val q = seasonOf(s, a); val ok = a(q.id) != "" && wrong(q, a) == null; tile(p, when (s.s) { 'k' -> R.drawable.a_rain; 'r' -> R.drawable.a_farm; else -> R.drawable.a_seed }, s.text, if (a(q.id) != "") told(q, a) else s.months, ok, false, s === next) { openSeason(s) } }
    p.space(6); if (next == null) glow(p, w("Go on", "आगे बढ़िए"), "next") { go(Screen.YEARS) } }
private fun MainActivity.openSeason(s: When) { marks = emptyMap(); pageNo = pages(FIVE, get()).indexOfFirst { it.qs[0].id == "crops_${s.id}" }; go(Screen.PQ) }

/** The pen in the list of answers: the questions of this part from the first page. */
internal fun MainActivity.changeSection(s: Sec) { section = s; marks = emptyMap(); pageNo = 0; go(Screen.PQ) }
internal fun MainActivity.sectionBack() { marks = emptyMap(); if (at() == Screen.YEARS) openGroup("five") else if (at() == Screen.SEASONS) go(Screen.YEARS) else if (section === FIVE) go(if (openYear > 0) Screen.SEASONS else Screen.YEARS) else if (at() == Screen.PQ && pageNo > 0) { pageNo--; go(Screen.PQ) } else if (at() == Screen.PQ && full(section, get())) go(Screen.PDONE) else GROUPS.entries.firstOrNull { section in it.value }.let { if (it != null) openGroup(it.key) else go(Screen.JOIN) } }
/** A name in the letters of the chosen language. The farmer can correct how the own name is written. */
internal fun shownName(v: String, a: A, id: String = "name") = (if (id == "name" && !written(v, lang)) a("name_$lang") else "").ifEmpty { nameIn(v, lang) }
private fun kindName(crop: String, v: String) = varieties(crop).firstOrNull { it.id == v }?.text ?: v
/** One answer in words. */
internal fun MainActivity.told(q: P, a: A): String { val v = a(q.id); fun name(id: String) = if (id == "other" && a(q.id + "_other") != "") a(q.id + "_other") else (choices(q, a)?.firstOrNull { it.first == id }?.second ?: q.opts.firstOrNull { it.id == id }?.text ?: id)
    return if (v.isEmpty()) w("Not answered", "जवाब नहीं दिया") else when (q.kind) { K.YES -> if (v == "yes") w("Yes", "हाँ") else w("No", "नहीं"); K.PICK, K.LIST, K.MANY -> v.split(",").joinToString(", ") { name(it) }; K.COUNT -> say("{0} acres", "{0} एकड़", v); K.DATE -> shown(v); K.AMOUNT -> v + " " + (q.units.firstOrNull { it.id == a(q.id + "_unit") } ?: q.units.first()).text
        K.CROPS -> v.split(",").joinToString(", ") { c -> name(c) + a("${q.id}_v_$c").let { if (it.isEmpty() || it == "dk") "" else " (" + kindName(c, it) + ")" } + a("${q.id}_a_$c").let { if (it.isEmpty()) "" else " " + say("{0} acres", "{0} एकड़", it) } }
        K.FOOD -> if (v == "none") name(v) else v.split(",").joinToString(", ") { f -> name(f) + (foodKg(q.id, f, a)?.let { " " + say("{0} kg per acre", "{0} किलो प्रति एकड़", short(it)) } ?: "") }; K.PHOTO, K.PLACE, K.PIN, K.WHERE -> w("Saved", "जमा है"); K.SIGN -> w("Signed", "साइन हो गया"); K.MAP -> say("{0} acres", "{0} एकड़", short(acres(flat(spots(v))))); else -> if (q.id in setOf("name", "resp_name", "landowner_name")) shownName(v, a, q.id) else if (q.id == "bank_account") "✕✕✕✕ " + v.takeLast(4) else v } }
/** What was already answered in another part: only shown. */
private fun MainActivity.toldRows(p: LinearLayout, q: P, a: A) { var last = ""; q.list.forEach { x -> if (x.kind == K.HEAD) { if (x.text != last) { last = x.text; p.space(8); p.head(x.text) } } else if (!told(x) && a(x.id) != "") p.row(x.text, told(x, a), "", true, null) } }
internal fun MainActivity.answersPage(p: LinearLayout) { val a = get(); p.bar(section.text); p.addView(row(this) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f)); pills(this) }, wide(4)); p.box(mint) { head(w("Complete", "पूरा हुआ")); if (a("farm_id") != "" && section !== REGISTRATION && section !== PRE) words(say("Farm ID: {0}", "खेत आईडी: {0}", a("farm_id")), bold = true); words(w("Your answers are saved on this phone.", "आपके जवाब इस फ़ोन में जमा हैं।")) }
    glow(p, w("Go on", "आगे बढ़िए"), "next") { up() }; line(p, w("Change the answers", "जवाब बदलिए"), "pen") { pageNo = 0; go(Screen.PQ) }; p.space(8); var last = ""
    if (section === REGISTRATION) p.row(w("Mobile number", "मोबाइल नंबर"), a("phone"), "", true, null)
    pages(section, a).forEach { g -> asked(g, a).forEach { q -> if (q.kind == K.HEAD) { if (q.text != last) { last = q.text; p.space(12); p.head(q.text) } } else if (q.kind == K.TOLD) toldRows(p, q, a) else if (!told(q)) p.row(q.text, told(q, a), "", true, null) } } }

/* ---------- one page of questions ---------- */
internal fun MainActivity.questionsPage(p: LinearLayout) { val a = get(); val all = pages(section, a); pageNo = pageNo.coerceIn(0, all.lastIndex); val qs = asked(all[pageNo], a); before.clear()
    p.bar(section.text); val hope: A = { id -> a(id).ifEmpty { if (id == "consent") "yes" else if (id == "respondent") "farmer" else "" } }   // so that the number of pages does not grow on the way
    val many = maxOf(all.size, pages(section, hope).size); if (section !== FIVE) p.progress(pageNo + .5f, many - pageNo - .5f, pale)
    p.addView(row(this) { addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; if (section !== FIVE) words(say("Page {0} of {1}", "पेज {0} / {1}", pageNo + 1, many), 14f); if (a("farm_id") != "" && section !== REGISTRATION && section !== PRE) words(a("farm_id"), 11.5f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        pills(this) }, wide(8))
    val choice = qs.filter { !told(it) }; val quick = choice.size == 1 && choice[0].kind in setOf(K.PICK, K.YES)   // one tap answers the page
    qs.forEach { q -> question(p, q, a, quick) }
    val shot = choice.singleOrNull()?.takeIf { it.kind == K.PHOTO && it.must }   // a photo: first the camera, then Next
    if (shot != null && (a(shot.id).isEmpty() || !covered(shot, a))) Unit
    else if (!quick || a(choice[0].id).isNotEmpty()) (section === FIVE || pageNo == all.lastIndex).let { last -> glow(p, if (last) w("Submit", "जमा कीजिए") else w("Next", "आगे बढ़िए"), if (last) "send" else "next") { forward() } }
    if (section === COMING && pageNo == 0 && comingYear(a).all { a("crops_${it.id}") == "" }) line(p, w("I do not know yet", "अभी पता नहीं"), "next") { submit() }
    skipPage(p)
}
private fun MainActivity.question(p: LinearLayout, q: P, a: A, quick: Boolean) { val v = a(q.id); val typed = q.kind in setOf(K.TEXT, K.PHONE, K.NUM)
    if (!typed) { p.space(10); p.words(q.text, if (q.kind in setOf(K.LIST, K.AMOUNT, K.DATE, K.FOOD, K.TOLD)) 17f else 20f, true) }
    if (q.kind == K.CROPS) q.on?.let { p.words(it.months, 15f, true, good) }
    if (!typed && hinted(q) != "") p.words(q.hint, 15f)
    if (q.id == "r_out" || q.id == "r_in") p.pipeFigure(q.id)
    when (q.kind) {
        K.HEAD -> {}
        K.TOLD -> p.box(mint) { toldRows(this, q, a) }
        K.PIN, K.FIND, K.WHERE -> pipeMap(p, q, v)
        K.KNOWN -> p.box(pale) { listOf(w("Name", "नाम") to shownName(a("name"), a), w("Mobile number", "मोबाइल नंबर") to a("phone"), w("Village", "गाँव") to listOf(a("village"), a("block"), a("district")).filter { it.isNotEmpty() }.distinct().joinToString(", "), w("Farm ID", "खेत आईडी") to a("farm_id")).forEach { (k, x) -> if (x.isNotEmpty()) words("$k: $x", 16f, true) } }
        K.TEXT -> p.field(q.text, if (q.digits) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT or if (q.id == "bank_ifsc" || q.id.endsWith("last4")) InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS else InputType.TYPE_TEXT_FLAG_CAP_WORDS, q.max, v) { put(q.id, it) }
        K.PHONE -> p.field(q.text, InputType.TYPE_CLASS_PHONE, 10, v) { put(q.id, it) }
        K.NUM -> p.field(q.text, InputType.TYPE_CLASS_NUMBER or if (q.digits) 0 else InputType.TYPE_NUMBER_FLAG_DECIMAL, q.max, v) { put(q.id, it) }
        K.COUNT -> { val pic = FieldsView(this).apply { acres = v.toFloatOrNull() ?: 1f }; if (v.isEmpty()) put(q.id, "1"); p.addView(pic, LinearLayout.LayoutParams(FULL, dp(110)).apply { topMargin = dp(8) }); p.stepper(v.ifEmpty { "1" }, .5, w("acres", "एकड़")) { put(q.id, it); pic.acres = it.toFloatOrNull() ?: 1f } }
        K.PICK, K.YES -> { val l = if (q.kind == K.YES) listOf(O("yes", "Yes", "हाँ"), O("no", "No", "नहीं")) else q.opts
            l.forEach { o -> option(p, o.text, v == o.id, false, picture(q, o.id)) { put(q.id, o.id); if (quick) forward() else redraw() } } }
        K.MANY -> { if (q.id == "years") { val all = q.opts.map { it.id }.filter { it != "none" }.joinToString(","); option(p, w("All of these years", "ये सभी साल"), v == all, true) { put(q.id, if (v == all) null else all); redraw() } }
            q.opts.forEach { o -> option(p, o.text, o.id in v.split(","), true, picture(q, o.id)) { put(q.id, toggle(q, v, o.id)); redraw() } }
            if (q.id == "agree_steps") { val all = q.opts.joinToString(",") { it.id }; p.space(6); option(p, w("I agree to all points", "मैं सब बातों से सहमत हूँ"), v == all, true) { put(q.id, if (v == all) null else all); redraw() } } }
        K.LIST -> list(p, q, a)
        K.CROPS -> crops(p, q, a)
        K.FOOD -> feed(p, q, a)
        K.PLACE -> place(p, v)
        K.MAP -> fieldMap(p, q, v)
        K.AMOUNT -> { val total = TextView(this).apply { style("", 15f, true, good) }; fun count() { val b = get(); val n = b(q.id).toDoubleOrNull(); val land = b(q.land).toDoubleOrNull(); val u = q.units.firstOrNull { it.id == b(q.id + "_unit") } ?: q.units.first(); total.text = if (n == null || land == null) "" else say("From {0} acres: {1} quintal", "{0} एकड़ से: {1} क्विंटल", short(land), short(n * land * u.k)) }
            p.addView(row(this) { gravity = Gravity.TOP; isBaselineAligned = false; val unit = q.units.firstOrNull { it.id == a(q.id + "_unit") } ?: q.units.first()
            val e = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }; e.field(q.text, InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, 7, v) { put(q.id, it); count() }; e.removeViewAt(0); e.removeViewAt(0)
            addView(e, LinearLayout.LayoutParams(0, WRAP, .8f)); addView(button(unit.text + if (q.units.size > 1) "  ▾" else "", false).apply { textSize = 15f; background = shape(Color.WHITE, 12, if (q.units.size > 1) ink else Color.WHITE); if (q.units.size > 1) setOnClickListener { sheet { b -> b.head(w("Choose", "चुनिए")); q.units.forEach { u -> b.second(u.text, u === unit) { closeHelp(); put(q.id + "_unit", u.id); redraw() } } } } }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(10); topMargin = dp(6) }) }, wide(0)); p.addView(total, wide(4)); count() }
        K.DATE -> p.addView(button((if (v.isEmpty()) w("Choose the date", "तारीख चुनिए") else shown(v)) + "  ▾", false, v.isNotEmpty()).apply { setOnClickListener { val (y, m, d) = v.split("-").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 3 }?.let { Triple(it[0], it[1], it[2]) } ?: if (q.id.endsWith("_sown") && q.on!!.s == 'k') Triple(q.on.y, 5, 20) else q.on!!.opens(q.id.endsWith("_cut"), q.id.endsWith("_flower"))
            DatePickerDialog(this@question, { _, y1, m1, d1 -> put(q.id, String.format(Locale.ENGLISH, "%04d-%02d-%02d", y1, m1 + 1, d1)); redraw() }, y, m - 1, d).show() } }, wide(8))
        K.NOTE -> { lateinit var text: LinearLayout; if (q.id == "pipe_note") p.pipeFigure(""); line(p, w("Listen", "सुनिए"), "speak") { read(text) }; p.box(pale) { text = this; note(q.id).forEach { words(it); space(4) } } }
        K.PHOTO -> photo(p, q, a)
        K.SIGN -> sign(p, q, v) }
    if (typed && q.hint.isNotEmpty()) p.words(q.hint, 14f)
    if (q.id == "name" && v.isNotEmpty() && !written(v, lang)) p.field(w("Your name in this language. Correct it if it is wrong.", "इस भाषा में आपका नाम। गलत हो तो ठीक कीजिए।"), InputType.TYPE_CLASS_TEXT, 80, shownName(v, a)) { put("name_$lang", it) }
    if (q.kind == K.LIST && v == "other") p.field(w("Write the name", "नाम लिखिए"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 60, a(q.id + "_other")) { put(q.id + "_other", it) }
    marks[q.id]?.let { p.words(it, 15f, true, bad) }
}
/** The hint about the fertilisers is about a season that is over. */
private fun hinted(q: P) = if (q.kind == K.FOOD && !q.must) "" else q.hint
private fun picture(q: P, id: String): Int? = when (q.id) { "gender" -> WHO[id]; "years" -> if (id == "none") R.drawable.a_dunno else R.drawable.a_farm; "water", "before", "other", "plant" -> ART[id]; else -> null }
/** One answer to tap, with a picture where there is one. */
private fun MainActivity.option(p: LinearLayout, t: String, on: Boolean, many: Boolean, pic: Int? = null, f: () -> Unit) = p.addView(row(this) { minimumHeight = dp(if (pic != null) 60 else 48); background = if (on) shape(mint, 12, good, 2) else shape(Color.WHITE, 12, ink, 1); setPadding(dp(if (pic != null) 8 else 14), dp(6), dp(12), dp(6)); contentDescription = t; isSelected = on; press(f)
    if (pic != null) addView(ImageView(context).apply { setImageResource(pic); scaleType = ImageView.ScaleType.FIT_CENTER }, LinearLayout.LayoutParams(dp(66), dp(46)).apply { marginEnd = dp(12) })
    addView(TextView(context).apply { style(t, 16f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f)); if (on) addView(ico("tick", 22, good, 3.4f), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(10) }) else if (many) addView(View(context).apply { background = shape(Color.WHITE, 6, ink) }, LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(10) }) }, wide(7))

/** The crops of one season: each crop has a card with its acres and its variety. */
private fun MainActivity.crops(p: LinearLayout, q: P, a: A) { val v = a(q.id); val s = q.on!!; val prev = "crops_${s.y + 1}_${s.s}"; val now = v.split(",").filter { it.isNotEmpty() }
    if (section === FIVE && v.isEmpty() && a(prev) != "") line(p, say("Same as {0}", "{0} जैसा ही", When(s.y + 1, s.s)), "undo") { put(q.id, a(prev)); put(q.id + "_other", a(prev + "_other")); grown(a, prev).forEach { put("${q.id}_a_$it", a("${prev}_a_$it")); put("${q.id}_v_$it", a("${prev}_v_$it")) }; redraw() }
    now.forEach { c -> val o = q.opts.firstOrNull { it.id == c } ?: return@forEach; p.box(mint) { addView(row(context) { addView(TextView(context).apply { style(o.text, 18f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f)); addView(ico("cross", 24).apply { scaleType = ImageView.ScaleType.CENTER; contentDescription = say("Remove {0}", "{0} हटाइए", o); press { put(q.id, (now - c).joinToString(",")); listOf("a", "v").forEach { put("${q.id}_${it}_$c", null) }; redraw() } }, LinearLayout.LayoutParams(dp(44), dp(40))) })
        if (c != "fallow" && c != "dk") { if (c == "other") field(w("Write the name", "नाम लिखिए"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, 40, a(q.id + "_other")) { put(q.id + "_other", it) }
            field(w("How many acres?", "कितने एकड़?"), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, 7, a("${q.id}_a_$c")) { put("${q.id}_a_$c", it) }
            space(8); words(w("Which variety?", "कौन सी किस्म?"), 16f, true); val k = a("${q.id}_v_$c"); drop(if (k.isEmpty()) "" else kindName(c, k)) { chooser(w("Which variety?", "कौन सी किस्म?"), varieties(c).map { it.id to it.text }, k, true) { put("${q.id}_v_$c", it); redraw() } } } } }
    val left = q.opts.filter { it.id !in now && (now.isEmpty() || it.id !in setOf("fallow", "dk")) }
    if ("fallow" !in now && "dk" !in now && left.isNotEmpty()) p.drop("", if (now.isEmpty()) w("Choose the crop", "फ़सल चुनिए") else w("Add another crop", "एक और फ़सल जोड़िए")) { chooser(w("Choose the crop", "फ़सल चुनिए"), left.map { it.id to it.text }, "", false) { put(q.id, toggle(q, v, it)); redraw() } } }
/** A field that opens a list. */
internal fun LinearLayout.drop(now: String, empty: String = w("Choose", "चुनिए"), f: () -> Unit) { val m = context as MainActivity; with(m) { this@drop.addView(button(now.ifEmpty { empty } + "  ▾", false, now.isNotEmpty()).apply { setOnClickListener { f() } }, wide(6)) } }
/** A list to choose from. own: at the end the farmer can write a name that is not in the list. */
internal fun MainActivity.chooser(title: String, l: List<Pair<String, String>>, now: String, own: Boolean, set: (String) -> Unit) = sheet { b -> b.head(title); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    fun show(t: String) { box.removeAllViews(); l.asSequence().filter { t.isEmpty() || it.second.contains(t, true) || it.first.contains(t, true) }.take(60).forEach { (id, name) -> option(box, name, id == now, false) { closeHelp(); set(id) } } }
    if (l.size > 16) b.field(w("Search", "खोजिए"), InputType.TYPE_CLASS_TEXT, 30) { show(it) }; b.addView(box); show("")
    if (own) option(b, w("Other: write the name", "अन्य: नाम लिखिए"), now.isNotEmpty() && l.none { it.first == now }, false) { b.removeAllViews(); b.head(title); var t = ""; val e = b.field(w("Write the name", "नाम लिखिए"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, 60) { t = it }; glow(b, w("OK", "ठीक है"), "tick") { if (t.isNotEmpty()) { closeHelp(); set(t) } }; e.requestFocus() } }

/** The fertilisers of one crop. For each: how many bags, how heavy is one bag, and at once the total in kg. */
private fun MainActivity.feed(p: LinearLayout, q: P, a: A) { val v = a(q.id); val land = a(q.land).toDoubleOrNull()
    q.opts.forEach { o -> val on = o.id in v.split(","); option(p, o.text, on, true) { put(q.id, toggle(q, v, o.id)); food(o.id)?.let { if (!on && a("${q.id}_kg_${o.id}") == "") put("${q.id}_kg_${o.id}", "${it.pack}") }; redraw() }
        if (on && o.id != "none") p.box(mint) { val total = TextView(context).apply { style("", 16f, true, good) }
            fun count() { val kg = foodKg(q.id, o.id, get()); total.text = if (kg == null) "" else say("Total: {0} kg for one acre", "कुल: एक एकड़ में {0} किलो", short(kg)) + (land?.let { "\n" + say("For {0} acres: {1} kg", "{0} एकड़ में: {1} किलो", short(it), short(kg * it)) } ?: "") }
            field(w("How many bags for one acre?", "एक एकड़ में कितनी बोरी?"), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, 5, a("${q.id}_n_${o.id}")) { put("${q.id}_n_${o.id}", it); count() }
            field(w("How many kg is one bag?", "एक बोरी कितने किलो की है?"), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, 5, a("${q.id}_kg_${o.id}")) { put("${q.id}_kg_${o.id}", it); count() }
            addView(total, wide(8)); count() } } }

/* ---------- lists: crops, documents, places ---------- */
/** States and districts: the same lists as in Padia Field (assets/places.json). */
private var places: org.json.JSONArray? = null
private fun MainActivity.states(): List<org.json.JSONArray> { val l = places ?: org.json.JSONObject(assets.open("places.json").bufferedReader().use { it.readText() }).getJSONArray("states").also { places = it }; return (0 until l.length()).map { l.getJSONArray(it) } }
private fun MainActivity.choices(q: P, a: A): List<Pair<String, String>>? = when (q.id) {
    "state" -> states().map { it.getString(0) to w(it.getString(1), it.getString(1)) }
    "district" -> states().firstOrNull { it.getString(0) == a("state") }?.getJSONArray(2)?.let { d -> (0 until d.length()).map { d.getString(it) to d.getString(it) } } ?: emptyList()
    "block" -> blocks(a("state"), a("district")).map { it.name to it.name }.filter { it.first.isNotEmpty() }.distinct()
    "village" -> blocks(a("state"), a("district")).let { l -> l.filter { it.name == a("block") }.ifEmpty { l } }.flatMap { it.villages }.distinct().sorted().map { it to it }
    else -> q.opts.map { it.id to it.text }.ifEmpty { null } }
private fun MainActivity.list(p: LinearLayout, q: P, a: A) { val v = a(q.id); val l = choices(q, a).orEmpty(); val own = q.id == "block" || q.id == "village"; val below = when (q.id) { "state" -> listOf("district", "block", "village"); "district" -> listOf("block", "village"); "block" -> listOf("village"); else -> emptyList() }
    p.drop(if (v.isEmpty()) "" else l.firstOrNull { it.first == v }?.second ?: v) { if (l.isEmpty() && a("state") == "") talk(w("Choose the state first.", "पहले राज्य चुनिए।")) else if (own && a("district") == "") talk(w("Choose the district first.", "पहले ज़िला चुनिए।"))
        else chooser(q.text, l, v, own) { id -> if (id != v) { put(q.id, id); below.forEach { put(it, null) }; if (q.id == "village" && a("block") == "") blocks(a("state"), a("district")).firstOrNull { id in it.villages }?.let { put("block", it.name) } }; redraw() } } }

/* ---------- where the farmer is ---------- */
private var looking = false; private var notFound = false; internal var tried = false
private fun MainActivity.place(p: LinearLayout, v: String) { val a = get(); if (v.isEmpty() && !tried && a("state") == "") { tried = true; root.post { if (at() == Screen.PQ) find() } }   // the first time the page opens, the phone asks at once
    val off = a("spot_acc").toIntOrNull() ?: 0   // how exact the place is, in metres
    if (v.isNotEmpty() && !looking && off > 300) p.box(GOLD) { words(w("This place is only approximate. Tap your right place on the map.", "यह जगह सिर्फ़ अंदाज़े से है। नक्शे पर अपनी सही जगह दबाइए।"), 18f, true) } else if (v.isNotEmpty() && !looking) p.box(mint) { words(w("Your place is saved.", "आपकी जगह जमा हो गई।"), 16f, true); words(w("Please check the answers below. You can change them.", "नीचे के जवाब देखिए। आप इन्हें बदल सकते हैं।"), 15f) } else if (looking) p.box(GOLD) { words(w("Finding your place…", "आपकी जगह ढूँढ रहे हैं…"), 19f, true); words(w("Stand under the open sky.", "खुले आसमान के नीचे खड़े रहिए।")) } else if (notFound) p.box(GOLD) { words(w("Your place was not found. Fill in the answers below.", "आपकी जगह नहीं मिली। नीचे के जवाब खुद भरिए।"), 18f, true) }
    if (!looking) line(p, if (v.isEmpty()) w("Use my location", "मेरी जगह भरिए") else w("Find my place again", "मेरी जगह फिर से ढूँढिए"), "loop") { find() }
    val now = a("spot"); if (now.isNotEmpty() && !looking) { placeMap(p, now, off > 300); if (nearOf != now) lookAround(now) else if (villages.isNotEmpty() && off <= 3000) { p.words(w("Which of these is your village?", "इनमें से आपका गाँव कौन सा है?"), 17f, true); villages.forEach { (s, km) -> option(p, if (s.city) say("{0} (city)", "{0} (शहर)", s.village) else s.village + ", " + say("{0} km", "{0} किमी", "%.1f".format(Locale.ENGLISH, km)), a("village") == s.village && a("district") == s.district, false) { put("state", s.state); put("district", s.district); put("block", s.block); put("village", s.village); redraw() } }; p.words(w("If it is not here, choose it below.", "यहाँ न हो, तो नीचे से चुनिए।"), 15f) } }
    if (looking) placeChanged = { near(30f)?.let { found(it) } } }
/** The own place on the map. A tap on the map corrects it. */
private fun MainActivity.placeMap(p: LinearLayout, now: String, rough: Boolean) { val here = spots(now).firstOrNull() ?: return; val m = MapView(this, mutableListOf(), here); m.frozen = true; m.closed = true; m.me = here; m.closer(if (rough) -4.0 else -1.5); m.pinned = { found(it.first, it.second, 1f) }; mapBox(p, m, 280)
    if (!rough) p.words(w("If the point on the map is wrong, tap your right place.", "नक्शे पर निशान गलत हो, तो अपनी सही जगह दबाइए।"), 15f) }
private var villages = emptyList<Pair<Spot, Double>>(); private var nearOf = ""
/** The nearest villages, from the lists in the app. */
private fun MainActivity.lookAround(spot: String) { val (lat, lon) = spot.split(" ").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 } ?: return; nearOf = spot; villages = emptyList(); if (net.isShutdown) return
    net.execute { val l = around(lat, lon) { villageFile(it) }; runOnUiThread { if (!isDestroyed && nearOf == spot) { villages = l; if (at() == Screen.PQ && section === REGISTRATION && sheet == null && l.isNotEmpty()) redraw() } } } }
internal fun MainActivity.near(most: Float) = place?.takeIf { it.accuracy <= most && age(it) < 600_000 }
/** How long ago, in milliseconds. It does not depend on the clock of the phone. */
private fun age(l: Location) = (android.os.SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos) / 1_000_000
private var denied = false   // the phone has asked once already
/** Asks for the permission and for the location to be switched on. Then f. */
internal fun MainActivity.located(f: () -> Unit) { val ok = has(android.Manifest.permission.ACCESS_FINE_LOCATION); if (!ok) { wantWalk = true; walkNow = { located(f) } }; if (!ok && !denied) { denied = true; return permit.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }; if (!ok || !LocationManagerCompat.isLocationEnabled(getSystemService(LocationManager::class.java))) return sheet { b -> b.space(6); b.gpsProblem(ok) }; startGps(); f() }
private fun MainActivity.find() = located { looking = true; notFound = false; val here = pageNo; place = null; run { redraw(); startGps(); root.postDelayed({ if (looking) near(150f)?.let { found(it) } }, 5_000); root.postDelayed({ if (looking) near(3000f)?.let { found(it) } }, 12_000); root.postDelayed({ if (looking) near(Float.MAX_VALUE)?.let { found(it) } }, 44_000); root.postDelayed({ if (looking) { looking = false; notFound = true; if (at() == Screen.PQ && pageNo == here) { stopGps(); redraw() } } }, 45_000) } }
private fun MainActivity.found(l: Location) = found(l.latitude, l.longitude, l.accuracy)
/** acc: how exact the place is, in metres. When it can be wrong by kilometres, nothing is filled in until the farmer taps the right place on the map. */
private fun MainActivity.found(lat: Double, lon: Double, acc: Float) { looking = false; placeChanged = null; stopGps(); put("spot", String.format(Locale.ENGLISH, "%.6f %.6f", lat, lon)); put("spot_acc", "${Math.round(acc)}"); redraw(); if (acc <= 3000) address(lat, lon) }
/** State, district, block and village, from the lists in the app. No internet is needed. In a big city the phone's own address service helps, if there is one. */
private fun MainActivity.address(lat: Double, lon: Double) { if (net.isShutdown) return; val spot = get()("spot"); val who = store.a["phone"]
    net.execute { val s = spotAt(lat, lon) { villageFile(it) } ?: return@execute; val city = if (s.village.isEmpty()) street(lat, lon) else null
        runOnUiThread { if (isDestroyed || get()("spot") != spot || store.a["phone"] != who) return@runOnUiThread; put("state", s.state); put("district", s.district); put("block", s.block.ifEmpty { city.orEmpty() }); put("village", s.village.ifEmpty { city.orEmpty() }); if (at() == Screen.PQ && sheet == null) redraw() } } }
@Suppress("DEPRECATION") private fun MainActivity.street(lat: Double, lon: Double): String? = if (!Geocoder.isPresent()) null else runCatching { Geocoder(this, Locale.ENGLISH).getFromLocation(lat, lon, 1)?.firstOrNull()?.let { it.subLocality ?: it.locality } }.getOrNull()
private fun MainActivity.at() = at

/* ---------- the field: marked on the satellite map, or walked around ---------- */
private fun MainActivity.fieldMap(p: LinearLayout, q: P, v: String) { val spot = get()("spot").split(" ").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }?.let { it[0] to it[1] }; val m = MapView(this, spots(v).toMutableList(), spot); val size = TextView(this).apply { minLines = 2; gravity = Gravity.BOTTOM }; val tools = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; var walk = false
    fun save() { put(q.id, m.corners.joinToString(";") { String.format(Locale.ENGLISH, "%.6f %.6f", it.first, it.second) }) }
    fun write() { size.style(if (walk) w("Walk along the edge of the field, once around.", "खेत के किनारे-किनारे पूरा चक्कर लगाइए।") else if (m.corners.size < 3) w("Tap each corner of your field on the map.", "नक्शे पर अपने खेत के हर कोने को छुइए।") else say("Your field: {0} acres", "आपका खेत: {0} एकड़", short(acres(flat(m.corners)))), 20f, true) }
    lateinit var draw: () -> Unit
    fun stopWalk() { walk = false; walking = false; m.frozen = false; m.keepScreenOn = false; placeChanged = null; stopGps(); save(); draw() }
    fun startWalk() = located { m.corners.clear(); walk = true; walking = true; m.frozen = true; m.keepScreenOn = true; val began = android.os.SystemClock.elapsedRealtimeNanos(); var last: Location? = null; var way = 0f; var first: Location? = null
        placeChanged = { place?.takeIf { it.elapsedRealtimeNanos >= began - 2_000_000_000 && it.accuracy <= 25 && it.provider == LocationManager.GPS_PROVIDER }?.let { l -> val b = last; if (b == null || walkable(b.distanceTo(l), (l.elapsedRealtimeNanos - b.elapsedRealtimeNanos) / 1e9f)) { m.me = l.latitude to l.longitude; if (b == null) m.goTo(m.me!!); if (b == null || b.distanceTo(l) >= 3) { way += b?.distanceTo(l) ?: 0f; last = l; if (first == null) first = l; if (way > 40 && first!!.distanceTo(l) < 8) { stopWalk(); talk(w("You are back at the start. Your field is marked.", "आप शुरू की जगह पर आ गए। आपका खेत बन गया।")) } else { m.corners += l.latitude to l.longitude; m.invalidate() } } } } }
        draw() }
    draw = { write(); tools.removeAllViews(); if (walk) line(tools, w("I have walked around the field", "मैंने पूरा चक्कर लगा लिया"), "tick") { stopWalk() } else {
        tools.addView(LinearLayout(this).apply { fun b(t: String, f: () -> Unit) = addView(button(t, false).apply { textSize = 15f; press(f) }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (childCount > 0) marginStart = dp(8) })
            b(w("Undo", "पिछला मिटाइए")) { m.corners.removeLastOrNull2(); m.invalidate(); save(); write() }; b(w("Clear", "मिटाइए")) { m.corners.clear(); m.invalidate(); save(); write() } }, wide(8))
        line(tools, w("Show where I am", "मैं कहाँ हूँ, दिखाइए"), "loop") { located { val f = { near(60f)?.let { m.me = it.latitude to it.longitude; m.goTo(m.me!!); placeChanged = null } }; placeChanged = { f() }; f() } }
        line(tools, w("Walk around the field instead", "खेत का चक्कर लगाकर नापिए"), "walk") { startWalk() } } }
    m.changed = { save(); write() }
    p.addView(size, wide(8)); p.addView(FrameLayout(this).apply { background = shape(pale, 16); clipToOutline = true; addView(m, FrameLayout.LayoutParams(FULL, FULL)); addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; fun b(t: String, by: Double) = addView(button(t, false).apply { textSize = 26f; minHeight = dp(46); setPadding(0, 0, 0, 0); contentDescription = if (by > 0) w("Closer", "पास से") else w("Farther", "दूर से"); setOnClickListener { m.closer(by) } }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { topMargin = dp(6) })
        b("+", 1.0); b("−", -1.0) }, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { marginEnd = dp(8) }) }, LinearLayout.LayoutParams(FULL, dp(340)).apply { topMargin = dp(8) }); p.addView(tools, wide(0)); draw() }
private fun <T> MutableList<T>.removeLastOrNull2() { if (isNotEmpty()) removeAt(lastIndex) }   // removeLast of Java 21 is missing on older phones

/* ---------- photographs and signatures: they stay on this phone ---------- */
private fun MainActivity.photo(p: LinearLayout, q: P, a: A) { val b = photo(a(q.id)); fun shoot() { doc = Q("p." + q.id, Kind.PHOTO, "", ""); from = at; go(Screen.CAMERA) }
    if (b == null) { if (q.id == "r_photo") p.pipeFigure("r_in") else p.addView(ImageView(this).apply { setImageResource(if (q.id.endsWith("id_photo")) R.drawable.a_idcard else if (q.id == "r_around") R.drawable.a_field else R.drawable.a_t_form); scaleType = ImageView.ScaleType.FIT_CENTER }, LinearLayout.LayoutParams(FULL, dp(140)).apply { topMargin = dp(12) }); if (q.must) glow(p, w("Take photo", "फ़ोटो लीजिए"), "cam") { shoot() } else line(p, w("Take photo", "फ़ोटो लीजिए"), "cam") { shoot() }; return }
    if (covered(q, a)) { p.picture(b); line(p, w("Take it again", "फिर से लीजिए"), "undo") { shoot() }; if (!q.must) line(p, w("Remove", "हटाइए"), "cross") { put(q.id, null); redraw() }; return }
    p.box(GOLD) { words(w("Hide the first 8 numbers of the Aadhaar card. Move your finger over them. Only the last 4 numbers may be seen.", "आधार कार्ड के पहले 8 अंक छिपाइए। उन पर उँगली फेरिए। केवल आखिरी 4 अंक दिखने चाहिए।"), bold = true) }
    val v = CoverView(this, b); p.addView(v, wide(12)); glow(p, w("Save photo", "फ़ोटो सहेजिए"), "tick") { val f = File(File(filesDir, "photos"), a(q.id)); if (v.empty) talk(w("First move your finger over the first 8 numbers.", "पहले शुरू के 8 अंकों पर उँगली फेरिए।"), "hand") else if (v.save(f)) { put("${q.id}_cover", "1"); marks = emptyMap(); redraw() } else talk(w("The photo was not saved. Try again.", "फ़ोटो जमा नहीं हुई। फिर से लीजिए।")) }
    line(p, w("Clear", "मिटाइए"), "undo") { redraw() }; line(p, w("Take it again", "फिर से लीजिए"), "cam") { shoot() }
}
/** The camera shows a frame for the card. Only this part of the photograph is kept. */
internal fun MainActivity.cardOnly(f: File) { runCatching { val b = small(f) ?: return; val h = minOf(b.height, (b.width * .8f).toInt()); val y = (b.height * .44f - h / 2f).toInt().coerceIn(0, b.height - h); val n = Bitmap.createBitmap(b, 0, y, b.width, h); f.outputStream().use { n.compress(Bitmap.CompressFormat.JPEG, 88, it) } } }
private fun MainActivity.sign(p: LinearLayout, q: P, had: String) { val b = photo(had)
    if (b != null) { p.box(Color.WHITE) { background = shape(Color.WHITE, 16, ink); picture(b) }; line(p, w("Sign again", "फिर से साइन कीजिए"), "undo") { put(q.id, null); redraw() }; return }
    p.words(w("Sign in the box with your finger.", "डिब्बे में उँगली से साइन कीजिए।"), 16f); val v = SignView(this).apply { background = shape(Color.WHITE, 16, ink); contentDescription = q.text }; p.addView(v, LinearLayout.LayoutParams(FULL, dp(190)).apply { topMargin = dp(8) }); line(p, w("Clear", "मिटाइए"), "undo") { v.clear() }
    before += { if (!v.empty) { val f = File(File(filesDir, "photos").apply { mkdirs() }, "sign${System.currentTimeMillis()}.png"); if (v.save(f)) put(q.id, f.name) } } }

/* ---------- Next: first what is missing, then what is unusual ---------- */
private fun MainActivity.forward() { closeHelp(); if (walking) return talk(w("First finish the walk around the field.", "पहले खेत का चक्कर पूरा कीजिए।"), "walk"); before.forEach { it() }; val a = get(); val now = page(a); val qs = asked(now, a)
    marks = qs.mapNotNull { q -> wrong(q, a)?.let { q.id to it } }.toMap()
    if (marks.isNotEmpty()) { redraw(); return talk(if (marks.size == 1) marks.values.first() else w("Please look at the red lines.", "कृपया लाल लाइनें देखिए।"), "pen") }
    val odd = qs.firstOrNull { q -> val v = a(q.id); v.isNotEmpty() && !told(q) && q.odd(a, v) != null && a(q.id + "_ok") != v + q.odd(a, v) }
    if (odd != null) return sheet { b -> val why = odd.odd(a, a(odd.id))!!; b.space(6); b.head(odd.text); b.box(GOLD) { words(why) }; b.big(w("Change the answer", "जवाब बदलिए")) { closeHelp(); redraw() }; b.second(w("Yes, it is right", "हाँ, सही है")) { put(odd.id + "_ok", a(odd.id) + why); forward() } }
    if (section === END && a("end_${endSeason(a).id}_same") == "no") fromPlan()
    if (section === FIVE) return if (missing(FIVE, a) == 0) submit() else fiveYears(a).firstOrNull { it.y == openYear && !seasonDone(it, a) }?.let { openSeason(it) } ?: go(Screen.YEARS)   // the next season of this year opens by itself
    val all = pages(section, a); val i = all.indexOfFirst { it.qs.map { q -> q.id } == now.qs.map { q -> q.id } }
    if (now.qs.any { it.id == "map" }) share()   // the advisor knows the field at once
    if (i < all.lastIndex) { pageNo = i + 1; go(Screen.PQ) } else submit() }
private fun MainActivity.submit() { val a = get(); if (missing(section, a) == 0) put("skip_${section.id}", null) else if (a("skip_${section.id}") == "") { pageNo = firstOpen(section, a); go(Screen.PQ); return talk(w("Some answers are missing. Please fill them in.", "कुछ जवाब बाकी हैं। कृपया उन्हें भरिए।"), "pen") }
    if (section === READ) return keepReading()
    put("done_${section.id}", iso()); if (section === REGISTRATION) tried = false; if (section === REGISTRATION && a("fixed") == "") { put("fixed", "1"); put("base_year", "${baseYear()}") }
    share(); val new = section === PROJECT && (a("consent") == "yes" || a("skip_project") != "") && a("farm_id") == ""; if (new) put("farm_id", farmId(a, ::latin)); up(); val b = get()
    if (new) sheet { s -> s.space(6); s.head(w("This is your farm ID", "यह आपकी खेत आईडी है")); s.box(mint) { words(b("farm_id"), 21f, true) }; s.words(w("All your answers belong to this farm ID.", "आपके सारे जवाब इसी खेत आईडी से जुड़े हैं।")); glow(s, w("OK", "ठीक है"), "tick") { closeHelp() } }
    else if (section === PROJECT && b("consent") == "no") talk(w("You did not agree, so we stop here. You can change this answer later.", "आप सहमत नहीं हुए, इसलिए हम यहीं रुकते हैं। आप यह जवाब बाद में बदल सकते हैं।"))
    else if (section === PRE && ruledOut(b).isNotEmpty()) talk(w("Your field cannot join the project now.", "आपका खेत अभी प्रोजेक्ट में शामिल नहीं हो सकता।") + " " + ruledOut(b).joinToString(" "), "lock")
    else brief(say("{0}: complete. Your answers are saved on this phone.", "{0}: पूरा हुआ। आपके जवाब इस फ़ोन में जमा हैं।", section.text)) }
/** Only while DEMO is true: goes on without an answer. After the last page the step counts as skipped. */
private fun MainActivity.skipPage(p: LinearLayout) { if (BuildConfig.DEMO && section !== READ) line(p, w("Skip", "छोड़िए"), "next") { closeHelp(); if (walking) { walking = false; stopGps() }; marks = emptyMap(); val a = get(); if (at() == Screen.PQ) page(a).qs.forEach { if (it.id in SEEN && a(it.id) == "") put("seen_${it.id}", "1") }; if (at() == Screen.PQ && section === FIVE) go(Screen.YEARS) else if (at() == Screen.PQ && pageNo < pages(section, a).lastIndex) { pageNo++; go(Screen.PQ) } else { put("skip_${section.id}", "1"); submit() } } }
/** A short line at the bottom that goes away by itself. It asks for nothing and does not speak. */
internal fun MainActivity.brief(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
/** For the farm ID a name is written with A to Z. */
private fun latin(s: String) = if (s.any { it.code > 591 }) nameIn(s, "en") else s
/** What the helper says on a page of questions: the questions themselves, and what to press. */
internal fun MainActivity.questionTip() = if (at() == Screen.YEARS) w("Choose a year. Then tell us the crops of each season: Kharif, Rabi and Zaid.", "एक साल चुनिए। फिर हर सीज़न की फ़सल बताइए: खरीफ़, रबी और ज़ायद।") else if (at() == Screen.SEASONS) w("Choose a season and tell us which crops you grew.", "एक सीज़न चुनिए और बताइए कि कौन सी फ़सल लगाई।")
    else section.text + ". " + asked(page(get()), get()).filter { it.kind != K.KNOWN }.joinToString(" ") { q -> if (q.kind == K.NOTE) q.text + ". " + note(q.id).joinToString(" ") else listOf(q.text + if (q.text.lastOrNull()?.isLetterOrDigit() != false) "." else "", hinted(q), ways(q)).filter { it.isNotEmpty() }.joinToString(" ") } + " " + w("Then press the green button.", "फिर हरा बटन दबाइए।")
/** The answers that can be chosen. Long lists are only opened, not read. */
private fun ways(q: P): String { val l = if (q.kind == K.YES) listOf(w("Yes", "हाँ"), w("No", "नहीं")) else if (q.kind in setOf(K.PICK, K.MANY, K.FOOD) || q.kind == K.LIST && q.opts.size in 1..12) q.opts.map { it.text } else emptyList(); return if (l.isEmpty()) "" else say("You can choose: {0}.", "आप चुन सकते हैं: {0}।", l.joinToString(", ")) }

/** Paper to sign on. */
class SignView(c: Context) : View(c) { private val d = resources.displayMetrics.density; private val path = Path(); var empty = true; private set; private val pen = Paint(1).apply { color = 0xff17231d.toInt(); style = Paint.Style.STROKE; strokeWidth = 3.4f * d; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    override fun onDraw(c: Canvas) { c.drawLine(24 * d, height - 46 * d, width - 24 * d, height - 46 * d, Paint(1).apply { color = 0xffa9b3ae.toInt(); strokeWidth = 1.5f * d }); c.drawPath(path, pen); if (real) c.drawPath(line, pen) }
    private val line = Path(); private var x0 = 0f; private var y0 = 0f; private var yLast = 0f; private var real = false; private var off = false; private var slides = false
    /** Only a stroke of a finger or of a pressed mouse is a signature. Scrolling (two fingers, a mouse wheel, a touch pad) arrives as a perfectly straight line: it moves the page and draws nothing. */
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { parent.requestDisallowInterceptTouchEvent(true)
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { line.reset(); line.moveTo(e.x, e.y); x0 = e.x; y0 = e.y; yLast = e.rawY; real = false; off = false; slides = false }
            MotionEvent.ACTION_POINTER_DOWN -> { off = true; line.reset() }
            MotionEvent.ACTION_MOVE -> { if (!off) { if (!slides) for (i in 0 until e.historySize) line.lineTo(e.getHistoricalX(i), e.getHistoricalY(i)); if (!slides) line.lineTo(e.x, e.y); val dx = kotlin.math.abs(e.x - x0); val dy = kotlin.math.abs(e.y - y0); if (dx > 1.5f && dy > 1.5f) real = true; if (!real && dy > 22 * d) slides = true }
                if (off || slides) { page()?.scrollBy(0, (yLast - e.rawY).toInt()); line.reset() }; yLast = e.rawY }
            MotionEvent.ACTION_UP -> { if (real && !off && !slides) { path.addPath(line); empty = false }; line.reset() }; MotionEvent.ACTION_CANCEL -> line.reset() }; invalidate(); return true }
    private fun page(): ScrollView? { var v: ViewParent? = parent; while (v != null && v !is ScrollView) v = v.parent; return v as? ScrollView }
    fun clear() { path.reset(); line.reset(); empty = true; invalidate() }
    fun save(f: File) = runCatching { val b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888); Canvas(b).apply { drawColor(Color.WHITE); drawPath(path, pen) }; f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.getOrDefault(false) }
/** The photograph of an Aadhaar card. Black boxes are drawn over the number and saved into the picture itself. */
@SuppressLint("ViewConstructor") class CoverView(c: Context, private val b: Bitmap) : View(c) { private val boxes = mutableListOf<RectF>(); private val ink = Paint().apply { color = Color.BLACK }; private val k get() = width / b.width.toFloat(); val empty get() = boxes.none { it.width() > b.width * .04f }
    override fun onMeasure(w: Int, h: Int) { val x = MeasureSpec.getSize(w); setMeasuredDimension(x, x * b.height / b.width) }
    override fun onDraw(c: Canvas) { c.save(); c.scale(k, k); paint(c); c.restore() }
    private fun paint(c: Canvas) { c.drawBitmap(b, 0f, 0f, null); boxes.forEach { c.drawRect(it, ink) } }
    private var x0 = 0f; private var y0 = 0f
    private var drawing = false
    /** A finger that moves sideways covers. A finger that moves up or down scrolls the page. */
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { val x = (e.x / k).coerceIn(0f, b.width.toFloat()); val y = (e.y / k).coerceIn(0f, b.height.toFloat()); val r = b.width * .032f
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { x0 = x; y0 = y; drawing = false }
            MotionEvent.ACTION_MOVE -> { if (!drawing && kotlin.math.abs(x - x0) > b.width * .015f && kotlin.math.abs(x - x0) > kotlin.math.abs(y - y0)) { drawing = true; parent.requestDisallowInterceptTouchEvent(true); boxes += RectF() }; if (drawing) boxes.last().set(minOf(x0, x), minOf(y0, y) - r, maxOf(x0, x), maxOf(y0, y) + r) } }; invalidate(); return true }
    /** The picture on the phone is replaced, so the full number is not kept anywhere. */
    fun save(f: File) = runCatching { val n = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888); paint(Canvas(n)); f.outputStream().use { n.compress(Bitmap.CompressFormat.JPEG, 88, it) } }.getOrDefault(false) }
