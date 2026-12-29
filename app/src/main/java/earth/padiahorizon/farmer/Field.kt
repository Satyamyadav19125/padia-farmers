package earth.padiahorizon.farmer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT as FULL
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT as WRAP
import android.widget.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONArray
import org.json.JSONObject

/* The measurement: where the AWD pipe stands, its readings, and the demo forms. The questions are in Project.kt. */

/** The pipe in the soil, with its sizes. show: r_out = the part above the ground is asked, r_in = the water inside is asked. */
class PipeFigure(c: Context, private val show: String) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val dark = 0xff17231d.toInt(); private val hot = 0xffe2571c.toInt()
    override fun onDraw(c: Canvas) { val k = minOf(width / 300f, height / 244f); p.style = Paint.Style.FILL
        p.color = 0xffcfe8d8.toInt(); c.drawRect(0f, 0f, width.toFloat(), 124 * k, p); p.color = 0xffa97b50.toInt(); c.drawRect(0f, 124 * k, width.toFloat(), height.toFloat(), p); p.color = 0xff8d643e.toInt(); c.drawRect(0f, 124 * k, width.toFloat(), 131 * k, p)
        c.save(); c.translate((width - 300 * k) / 2, 0f); c.scale(k, k)
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 4f; p.color = 0xff3a8a4d.toInt()
        for (x in listOf(28f, 262f)) for ((bx, by, ex, ey) in listOf(listOf(-3f, 84f, -14f, 66f), listOf(0f, 78f, 6f, 52f), listOf(5f, 90f, 18f, 76f))) c.drawPath(Path().apply { moveTo(x, 124f); quadTo(x + bx, by, x + ex, ey) }, p)
        p.strokeCap = Paint.Cap.BUTT; p.style = Paint.Style.FILL; p.color = Color.WHITE; c.drawRect(122f, 24f, 178f, 224f, p)
        if (show == "r_in") { p.color = 0xff6db7dc.toInt(); c.drawRect(123.5f, 158f, 176.5f, 222.5f, p) }
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = dark; c.drawRect(122f, 24f, 178f, 224f, p); p.style = Paint.Style.FILL
        for (i in 0 until 15) c.drawCircle(135f + i % 3 * 15, 138f + i / 3 * 19, 3.2f, p)
        if (show == "r_in") { p.color = 0xffffe9a8.toInt(); c.drawRect(143f, 8f, 157f, 222f, p); p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = dark; c.drawRect(143f, 8f, 157f, 222f, p); for (i in 0 until 20) c.drawLine(143f, 212f - i * 10, if (i % 5 == 4) 153f else 149f, 212f - i * 10, p) }
        if (show == "r_in") size(c, 212f, 158f, 222f, "? cm", true) else if (show == "r_out") size(c, 212f, 24f, 124f, "? cm", true) else { size(c, 212f, 24f, 124f, "15 cm", false); size(c, 212f, 124f, 224f, "15 cm", false); size(c, 88f, 24f, 224f, "30 cm", false) }
        c.restore() }
    private fun size(c: Canvas, x: Float, y1: Float, y2: Float, t: String, on: Boolean) { p.color = if (on) 0xffffe9a8.toInt() else dark; p.style = Paint.Style.STROKE; p.strokeWidth = if (on) 3.5f else 2f; c.drawLine(x - 6, y1, x + 6, y1, p); c.drawLine(x - 6, y2, x + 6, y2, p); c.drawLine(x, y1, x, y2, p)
        p.textSize = if (on) 24f else 16f; p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = if (x < 150) Paint.Align.RIGHT else Paint.Align.LEFT; if (on) { p.color = Color.WHITE; p.strokeWidth = 5f; p.strokeJoin = Paint.Join.ROUND; c.drawText(t, x + 12, (y1 + y2) / 2 + 6, p) }; p.style = Paint.Style.FILL; p.color = if (on) hot else dark; c.drawText(t, if (x < 150) x - 12 else x + 12, (y1 + y2) / 2 + 6, p) }
}
internal fun LinearLayout.pipeFigure(show: String) { val m = context as MainActivity; addView(PipeFigure(m, show).apply { background = m.shape(Color.WHITE, 16); clipToOutline = true }, LinearLayout.LayoutParams(FULL, m.dp(230)).apply { topMargin = m.dp(10) }) }

/* ---------- the map with the finished field, the pipe and the farmer ---------- */
private var askedPlace = false   // the phone asks for the location by itself only once
/** PIN: the pipe is marked. FIND: only shown. WHERE: the place of a reading is filled in by itself, the farmer does not choose it. */
internal fun MainActivity.pipeMap(p: LinearLayout, q: P, v: String) { val a = get(); val field = spots(a("map")); val home = spots(a("spot")).firstOrNull(); val had = spots(if (q.kind == K.PIN) v else a("pipe")).firstOrNull()
    if (q.kind == K.FIND && a("farm_id") != "") p.box(pale) { words(w("Farm ID", "खेत आईडी"), 14f); words(a("farm_id"), 17f, true); if (a("village") != "") words(w("Village", "गाँव") + ": " + a("village"), 15f) }
    if (field.size < 3) p.box(GOLD) { words(w("Your field is not marked on the map yet.", "आपका खेत अभी नक्शे पर नहीं बना है।")) }
    val m = MapView(this, field.toMutableList(), had ?: home); m.frozen = true; m.closed = true; m.pipe = had; if (q.kind == K.WHERE) m.me = spots(v).firstOrNull()
    val far = TextView(this); val tools = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; var waiting = false; var best = Float.MAX_VALUE; var failed = false
    fun alive() = m.isAttachedToWindow && at == Screen.PQ
    fun way() { val here = near(3000f); val pipe = m.pipe; val t = if (q.kind == K.PIN) (if (get()(q.id) != "") w("The place of the pipe is marked.", "पाइप की जगह लग गई है।") else "") else if (here != null && pipe != null) say("You are {0} m away from the pipe.", "आप पाइप से {0} मीटर दूर हैं।", Math.round(metres(pipe, here.latitude to here.longitude))) else ""; far.style(t, 16f, true, good); far.visibility = if (t.isEmpty()) View.GONE else View.VISIBLE }
    lateinit var take: () -> Unit
    fun show() { way(); tools.removeAllViews(); if (q.kind == K.FIND) return
        val v1 = get()(q.id); if (q.kind == K.WHERE && v1 != "") return tools.box(mint) { words(w("Your place is saved.", "आपकी जगह जमा हो गई।"), 18f, true); words(v1.replace(" ", ", ")); get()("r_acc").let { if (it != "") words(say("Accurate to {0} m", "{0} मीटर तक सही", it), 15f) } }
        if (q.kind == K.WHERE && failed) return line(tools, w("Use my location", "मेरी जगह भरिए"), "loop") { take() }
        if (waiting || q.kind == K.WHERE) return tools.box(GOLD) { words(w("Finding your place…", "आपकी जगह ढूँढ रहे हैं…"), 18f, true); words(w("Stand under the open sky.", "खुले आसमान के नीचे खड़े रहिए।")) }
        val t = w("The pipe is here, where I stand", "पाइप यहीं है, जहाँ मैं खड़ा हूँ"); if (v1 == "") dark(tools, t, "pin") { take() } else line(tools, t, "pin") { take() } }
    fun keep(s: Pair<Double, Double>) { put(q.id, String.format(Locale.ENGLISH, "%.6f %.6f", s.first, s.second)); if (q.kind == K.PIN) m.pipe = s else m.me = s; show() }
    fun end(l: android.location.Location?) { if (!waiting) return; waiting = false; if (l != null) { m.goTo(l.latitude to l.longitude); keep(l.latitude to l.longitude) } else { show(); brief(w("Your place was not found. Fill in the answers below.", "आपकी जगह नहीं मिली। नीचे के जवाब खुद भरिए।").split(Regex("[.।۔]"))[0] + ".") } }
    /** The place of a reading: the first one that the phone finds, and each more exact one after it. */
    fun mine() { val l = place?.takeIf { fresh(it) } ?: return; m.me = l.latitude to l.longitude; if (l.accuracy < best - 1) { if (best == Float.MAX_VALUE) m.goTo(m.me!!); best = l.accuracy; failed = false; put("r_acc", "${Math.round(best)}"); keep(m.me!!) } }
    fun watch() { placeChanged = { if (alive()) { if (q.kind == K.WHERE) mine() else near(3000f)?.let { m.me = it.latitude to it.longitude }; way(); if (waiting) near(20f)?.takeIf { fresh(it) }?.let { end(it) } } } }
    /** A good place at once; after 6 seconds a place that is good enough. */
    take = { if (q.kind == K.WHERE) { failed = false; show(); m.postDelayed({ if (alive() && best == Float.MAX_VALUE) { failed = true; show() } }, 45_000); located { watch(); mine() } } else if (!waiting) located { waiting = true; show(); watch(); val now = near(20f)?.takeIf { fresh(it) }; if (now != null) end(now) else { m.postDelayed({ if (alive()) near(100f)?.let { end(it) } }, 6_000); m.postDelayed({ if (alive()) end(near(if (store.demo > 0) 100_000f else 200f)) }, 25_000) } } }
    if (q.kind == K.PIN) m.pinned = { keep(it) }
    mapBox(p, m, 300)
    p.addView(LinearLayout(this).apply { listOf(0xff5fae6d.toInt() to w("Your field", "आपका खेत"), 0xffe2571c.toInt() to w("Your pipe", "आपका पाइप"), 0xff2f7de1.toInt() to w("Your place", "आपकी जगह")).forEach { (c, t) -> addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; addView(View(context).apply { background = shape(c, 7) }, LinearLayout.LayoutParams(dp(14), dp(14)).apply { marginEnd = dp(5) }); addView(TextView(context).apply { style(t, 13f) }) }, LinearLayout.LayoutParams(0, WRAP, 1f)) } }, wide(6))
    p.addView(far, wide(4)); p.addView(tools, wide(0)); show()
    m.post { if (alive() && q.kind == K.WHERE) take() else if (alive() && !waiting) { if (has(android.Manifest.permission.ACCESS_FINE_LOCATION)) { watch(); startGps() } else if (!askedPlace) { askedPlace = true; located { watch() } } } } }
/** A map with the buttons for closer and farther. */
internal fun MainActivity.mapBox(p: LinearLayout, m: MapView, high: Int) = p.addView(FrameLayout(this).apply { background = shape(pale, 16); clipToOutline = true; addView(m, FrameLayout.LayoutParams(FULL, FULL)); addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; fun b(t: String, by: Double, name: String) = addView(button(t, false).apply { textSize = 26f; minHeight = dp(46); setPadding(0, 0, 0, 0); contentDescription = name; setOnClickListener { m.closer(by) } }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { topMargin = dp(6) })
    b("+", 1.0, w("Closer", "पास से")); b("−", -1.0, w("Farther", "दूर से")) }, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { marginEnd = dp(8) }) }, LinearLayout.LayoutParams(FULL, dp(high)).apply { topMargin = dp(8) })
private fun fresh(l: android.location.Location) = android.os.SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos < 15_000_000_000

/* ---------- the readings ---------- */
/** One reading, as it is kept: when, how much of the pipe is above the ground, how much water is inside, and the photos. */
internal class Taken(val at: String, val out: Double, val inner: Double, val level: Double, val photo: String, val note: String)
/** The readings of this farmer, the newest first. */
internal fun readings(json: String): List<Taken> = runCatching { JSONArray(json.ifEmpty { "[]" }).let { l -> (0 until l.length()).map { l.getJSONObject(it) } }.map { Taken(it.getString("at"), it.getDouble("out"), it.getDouble("in"), it.getDouble("level"), it.optString("photo"), it.optString("note")) } }.getOrDefault(emptyList())
private val DRAFT = listOf("r_day", "r_start", "r_mud", "r_out", "r_in", "r_photo", "r_around", "r_note", "r_gps", "r_acc")
private fun day() = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
private fun utc() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }
private fun MainActivity.clearReading() = DRAFT.forEach { put(it, null); put(it + "_ok", null) }
private fun MainActivity.deletePhoto(name: String) { if (name.isNotEmpty()) File(File(filesDir, "photos"), name).delete() }
/** A reading that was started on another day is not continued. */
internal fun MainActivity.startReading() { val a = get(); if (a("r_day") != day()) { deletePhoto(a("r_photo")); deletePhoto(a("r_around")); clearReading(); put("r_day", day()); put("r_start", utc().format(Date())) } }
internal fun MainActivity.keepReading() { val a = get(); val out = a("r_out").toDouble(); val inner = a("r_in").toDouble(); val level = waterLevel(out, inner)
    val one = JSONObject().put("at", utc().format(Date())).put("start", a("r_start")).put("farm", a("farm_id")).put("out", out).put("in", inner).put("level", level).put("photo", a("r_photo")).put("around", a("r_around")).put("gps", a("r_gps")).put("acc", a("r_acc").toIntOrNull() ?: JSONObject.NULL).put("note", a("r_note")).put("pipe", a("pipe"))
    val old = runCatching { JSONArray(a("readings").ifEmpty { "[]" }) }.getOrDefault(JSONArray()); val all = JSONArray().put(one); for (i in 0 until old.length()) all.put(old.get(i)); put("readings", all.toString()); clearReading(); openGroup("measure")
    sheet { b -> b.space(6); b.head(w("Your reading is saved.", "आपकी नाप जमा हो गई।")); b.box(if (dry(level, inner)) GOLD else mint) { words(levelText(level, inner), 18f, true); words(advice(level, inner)) }; b.second(w("Listen", "सुनिए")) { speak(levelText(level, inner) + " " + advice(level, inner), true, null) }; glow(b, w("OK", "ठीक है"), "tick") { closeHelp() } } }
/** The measurement: first the pipe is fixed, then readings can be taken again and again. */
internal fun MainActivity.measurePage(p: LinearLayout) { val a = get(); val fixed = full(PIPE, a); farmBar(p, w("Measurement", "नाप")); p.space(6)
    tile(p, R.drawable.pipe, "1. " + PIPE.text, if (fixed) w("Complete", "पूरा हुआ") else if (a("pipe_steps") != "") w("Continue", "आगे भरिए") else w("Start here", "यहाँ से शुरू कीजिए"), fixed, false, !fixed) { openSection(PIPE) }
    tile(p, R.drawable.a_t_measure, "2. " + READ.text, if (!fixed) w("First fix the pipe", "पहले पाइप लगाइए") else if (a("r_mud") != "" && a("r_day") == day()) w("Continue", "आगे भरिए") else w("Open", "खुला है"), false, !fixed, fixed) { if (fixed) openSection(READ) else talk(w("First fix the AWD pipe in the field. Then you can take readings.", "पहले खेत में AWD पाइप लगाइए। फिर आप नाप ले सकते हैं।"), "lock") }
    val all = readings(a("readings")); if (all.isEmpty()) return; p.space(8); p.head(w("Your readings", "आपकी नाप")); val show = SimpleDateFormat("d MMMM yyyy, HH:mm", if (lang == "en") Locale.ENGLISH else Locale(lang, "IN"))
    all.forEach { r -> p.box(pale) { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; words(runCatching { show.format(utc().parse(r.at)!!) }.getOrDefault(""), 14f); words(levelText(r.level, r.inner), 17f, true); words(say("Outside: {0} cm. Water inside: {1} cm.", "बाहर: {0} सेमी। अंदर पानी: {1} सेमी।", short(r.out), short(r.inner)), 15f); if (r.note.isNotEmpty()) words(r.note, 15f) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        photo(r.photo.ifEmpty { null })?.let { b -> addView(ImageView(context).apply { setImageBitmap(b); scaleType = ImageView.ScaleType.CENTER_CROP; background = shape(Color.WHITE, 10); clipToOutline = true }, LinearLayout.LayoutParams(dp(72), dp(72)).apply { marginStart = dp(10) }) } } } }

/* ---------- demo forms: up to 10, filled in by hand, and removed again ---------- */
internal fun demoText() = w("You can add up to 10 demo forms and fill them in yourself. They stay on this phone until you remove them.", "आप 10 तक डेमो फ़ॉर्म जोड़कर खुद भर सकते हैं। जब तक आप उन्हें नहीं हटाते, वे इस फ़ोन में रहेंगे।")
internal fun MainActivity.demoPill() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = shape(if (store.demo > 0) GOLD else Color.WHITE, 21); setPadding(dp(10), dp(3), dp(12), dp(3)); minimumHeight = dp(42); contentDescription = w("Demo forms", "डेमो फ़ॉर्म"); press { go(Screen.DEMO) }
    addView(ico("demo", 22), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(6) }); addView(TextView(context).apply { style(w("Demo", "डेमो"), 15f, true) }) }
private fun MainActivity.openDemo(n: Int) { advisorClose(); store.openDemo(n); tried = true; go(first()) }
internal fun MainActivity.closeDemo() { advisorClose(); store.closeDemo(); tried = false; go(first()) }
@SuppressLint("SetTextI18n") internal fun MainActivity.demoPage(p: LinearLayout) { val all = store.demos(); farmBar(p, w("Demo forms", "डेमो फ़ॉर्म")); p.words(demoText()); p.space(6)
    all.forEach { n -> val o = store.peek(n); val a: A = { (o["p.$it"] ?: o[it]).orEmpty() }; val count = readings(a("readings")).size
        p.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; val left = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }; tile(left, R.drawable.a_t_form, say("Demo {0}", "डेमो {0}", n) + if (a("name") != "") ": " + shownName(a("name"), a) else "", if (count > 0) say("Readings: {0}", "नाप: {0}", count) else w("Open", "खुला है"), live = n == store.demo) { openDemo(n) }; addView(left, LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(ico("cross", 24).apply { scaleType = ImageView.ScaleType.CENTER; contentDescription = w("Remove this demo form?", "यह डेमो फ़ॉर्म हटाएँ?"); press { drop(n) } }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(10) }) }, wide(0)) }
    if (all.size < 10) glow(p, w("Add a demo form", "डेमो फ़ॉर्म जोड़िए"), "demo") { (1..10).firstOrNull { it !in all }?.let { openDemo(it) } } else p.box(GOLD) { words(w("There are already 10 demo forms. Remove one first.", "पहले से 10 डेमो फ़ॉर्म हैं। पहले एक हटाइए।")) }
    if (store.demo > 0) line(p, w("Close the demo", "डेमो बंद कीजिए"), "home") { closeDemo() } }
private fun MainActivity.drop(n: Int) = sheet { b -> b.space(6); b.head(w("Remove this demo form?", "यह डेमो फ़ॉर्म हटाएँ?")); b.words(say("Demo {0}", "डेमो {0}", n), 17f, true); b.words(w("All its answers and photos will be deleted.", "इसके सारे जवाब और फ़ोटो मिट जाएँगे।"))
    dark(b, w("Yes", "हाँ"), "cross") { closeHelp(); val open = store.demo == n; val had = store.dropDemo(n); Regex("(sign)?\\d{13}\\.(jpg|png)").findAll(had.values.joinToString(" ")).forEach { deletePhoto(it.value) }; if (open) closeDemo() else redraw() }; b.second(w("No, go back", "नहीं, वापस जाइए")) { closeHelp() } }
