package earth.padiahorizon.farmer

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT as FULL
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT as WRAP
import android.webkit.*
import android.widget.*

/* Project enrollment: the six steps made by Satyam (Project.kt has the questions, ProjectPages.kt the pages), inside the home page with three parts.
   What the farmer has already told the app is carried over here, so nothing is asked twice. */

/* ---------- carried over ---------- */
/** Registration, pre-enrollment, profile and field map > the steps. */
internal fun MainActivity.carry() { val a = store.a; fun set(id: String, v: String?) { if (!v.isNullOrEmpty() && a["p.$id"] != v) store.put("p.$id", v) }; fun first(id: String, v: String?) { if ("p.$id" !in a) set(id, v) }
    set("phone", a["phone"]); set("name", a["name"]); set("fixed", "1"); first("base_year", "${baseYear()}"); first("gender", a["gender"]); first("age", a["age"])
    if ("formok" in a) { listOf("acres", "water", "years", "before", "other", "plant").forEach { set(it, a[it]) }; set("did_awd", when (a["did_awd"]) { "y" -> "yes"; "n" -> "no"; else -> null }); first("done_pre", java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(java.util.Date())) }
    if (mapped()) first("map", onEarth(a["org"]!!, a["map"]!!)) }
/** The place and the field from the steps > the advisor and the map of the app, if they are not there yet. */
internal fun MainActivity.share() { val a = store.a
    if (!mapped() || a["map"] == a["mapkyc"]) { val l = spots(a["p.map"].orEmpty()); if (l.size >= 3) { store.put("org", "${l[0].first} ${l[0].second}"); store.put("map", flat(l).joinToString(";") { "${it.first} ${it.second}" }); store.put("area", String.format(java.util.Locale.ENGLISH, "%.2f", acres(flat(l)))); store.put("drawn", "1"); store.put("mapkyc", a["map"]); store.put("region", null); if ("formok" in a) store.posted = false } }
    if (!mapped()) { val s = a["p.state"].orEmpty().split("_").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }; if ("saidplace" !in a && s.isNotEmpty() && runCatching { assets.open("region.json").bufferedReader().use { "\"$s\"" in it.readText() } }.getOrDefault(false)) store.put("saidplace", s); if ("saidacres" !in a) store.put("saidacres", a["acres"]) } }

/* ---------- the six steps ---------- */
private class Part(val id: String, val pic: Int, val secs: List<Sec>, val name: String, val after: Int)
private fun parts() = listOf(Part("reg", R.drawable.a_field, listOf(REGISTRATION), REGISTRATION.text, 0), Part("kyc", R.drawable.a_flag, GROUPS.getValue("kyc"), "KYC", 1),
    Part("five", R.drawable.a_farm, BASELINE, w("Baseline survey", "बेसलाइन सर्वे"), 2), Part("awd", R.drawable.a_t_awd, emptyList(), w("AWD training", "AWD ट्रेनिंग"), 2), Part("end", R.drawable.a_hand, listOf(END), END.text, 3), Part("measure", R.drawable.a_t_measure, GROUPS.getValue("measure"), w("Measurement", "नाप"), 2))
private fun MainActivity.done(x: Part, a: A) = if (x.id == "awd") a("awd_seen") != "" || "awdok" in store.a else if (x.id == "measure") full(PIPE, a) else x.secs.all { full(it, a) }
/** The pipe is fixed before the harvest, so it comes before the survey at the end of the season. */
private fun MainActivity.nextPart(): Part? { val a = get(); return parts().sortedBy { it.id == "end" }.firstOrNull { isOpen(it.id, a) && !done(it, a) } }
internal fun MainActivity.nextStep() = nextPart()?.name
internal fun MainActivity.stepsDone() = get().let { a -> parts().filter { isOpen(it.id, a) && done(it, a) }.map { it.name } }
/** Demo only: the project enrollment was opened without the pre-enrollment. */
private fun early(a: A) = BuildConfig.DEMO && !full(PRE, a) && a("open_reg") != ""
/** What the home page says under "Project enrollment". */
internal fun MainActivity.stepState(): Pair<String, Boolean> { carry(); val a = get(); val n = parts().count { isOpen(it.id, a) && done(it, a) }
    return if (!full(PRE, a) && !early(a)) w("First the pre-enrollment", "पहले प्री-एनरोलमेंट") to false else if (ruledOut(a).isNotEmpty()) w("Your field cannot join now", "आपका खेत अभी शामिल नहीं हो सकता") to false else if (n == 6) w("Complete", "पूरा हुआ") to true else say("{0} of {1} complete", "{1} में से {0} पूरे", n, 6) to false }
internal fun MainActivity.stepsNext() = stepState().let { (full(PRE, get()) && ruledOut(get()).isEmpty() || early(get())) && !it.second }
internal fun MainActivity.stepsPart(p: LinearLayout) { val a = get(); val all = parts(); val id = a("farm_id"); val next = nextPart()?.id; val out = full(PRE, a) && ruledOut(a).isNotEmpty()
    if (early(a)) line(p, w("Pre-enrollment", "प्री-एनरोलमेंट"), "pen") { openForm() }
    else if (!full(PRE, a)) p.box(pale) { head(w("First fill in the pre-enrollment.", "पहले प्री-एनरोलमेंट भरिए।")); glow(this, w("Pre-enrollment", "प्री-एनरोलमेंट"), "pen") { openForm() }
        if (BuildConfig.DEMO) line(this, w("For demo: skip pre-enrollment", "डेमो के लिए: प्री-एनरोलमेंट छोड़िए"), "next") { store.put("p.open_reg", "1"); redraw() } }
    else if (out) p.box(Color.parseColor("#ffe9a8")) { head(w("Your field cannot join now", "आपका खेत अभी शामिल नहीं हो सकता")); ruledOut(a).forEach { words(it, 17f) }; words(w("If an answer is wrong, open the pre-enrollment and change it. The advisor stays open for you.", "कोई जवाब गलत हो, तो प्री-एनरोलमेंट खोलकर बदलिए। सलाहकार आपके लिए खुला रहेगा।"), 17f); line(this, w("Pre-enrollment", "प्री-एनरोलमेंट"), "pen") { openForm() } }
    if (id.isNotEmpty()) p.addView(TextView(this).apply { style(w("Farm ID", "खेत आईडी") + ": " + id, 15f, true); background = shape(pale, 10); setPadding(dp(12), dp(5), dp(12), dp(5)) }, wide(6)); p.space(6)
    all.forEachIndexed { i, x -> val open = isOpen(x.id, a); val ok = open && done(x, a); val passed = x.secs.any { a("skip_${it.id}") != "" }
        val says = if (ok && passed) w("Skipped (demo)", "छोड़ा गया (डेमो)") else if (ok && x.id == "measure") say("Readings: {0}", "नाप: {0}", readings(a("readings")).size) else if (ok) w("Complete", "पूरा हुआ") else if (out && !open) w("Closed", "बंद") else if (open) w(if (x.id == next) "Start here" else "Open", if (x.id == next) "यहाँ से शुरू कीजिए" else "खुला है") else if (x.after == 0) w("Opens after the pre-enrollment", "प्री-एनरोलमेंट के बाद खुलेगा") else say("Opens after step {0}", "चरण {0} के बाद खुलेगा", x.after)
        val enter = { if (x.id == "awd") go(Screen.WEB) else if (x.secs.size > 1) openGroup(x.id) else openSection(x.secs[0]) }
        tile(p, x.pic, "${i + 1}. ${x.name}", says, ok, !open, x.id == next) { if (open) enter() else { val why = if (out) w("Your field cannot join the project now.", "आपका खेत अभी प्रोजेक्ट में शामिल नहीं हो सकता।") else if (x.after == 0) w("First fill in the pre-enrollment.", "पहले प्री-एनरोलमेंट भरिए।") else say("Please complete step {0} first.", "पहले चरण {0} पूरा कीजिए।", x.after)
            if (!BuildConfig.DEMO) talk(why, "lock") else sheet { b -> b.space(6); b.head(why); glow(b, w("OK", "ठीक है"), "tick") { closeHelp() }; line(b, w("Open it anyway (demo)", "फिर भी खोलिए (डेमो)"), "next") { closeHelp(); store.put("p.open_${x.id}", "1"); x.secs.firstOrNull()?.let { s -> store.put("p.open_${s.id}", "1") }; enter() } } } } }
    if (isOpen("awd", a) && !done(all.first { it.id == "awd" }, a)) p.postDelayed({ if (p.isAttachedToWindow && at == Screen.JOIN && !isDestroyed) training() }, 1200) }

/* ---------- Home and Help, at the top of every page of the steps ---------- */
private fun MainActivity.pill(pic: View, w1: Int, h1: Int, t: String, f: () -> Unit) = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = shape(Color.WHITE, 21, ink, 1); setPadding(dp(10), dp(3), dp(14), dp(3)); minimumHeight = dp(42); contentDescription = t; press(f); addView(pic, LinearLayout.LayoutParams(dp(w1), dp(h1)).apply { marginEnd = dp(6) }); addView(TextView(context).apply { style(t, 15f, true); tag = "quiet" }) }
internal fun MainActivity.pills(r: LinearLayout) { r.addView(pill(ico("home", 22), 22, 22, w("Home", "होम")) { go(Screen.HOME) }, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = dp(8) }); r.addView(pill(ImageView(this).apply { setImageResource(R.drawable.pipe); scaleType = ImageView.ScaleType.FIT_CENTER }, 24, 32, w("Help", "मदद")) { talk() }) }

/* ---------- AWD training: the training site of Padia Horizon. Without internet: the training inside the app ---------- */
private const val TRAINING = "https://awd-training-tool.vercel.app/"
/** The training site. It is loaded quietly while the home page is open, so that it is there at once when the farmer opens step 6. */
@SuppressLint("SetJavaScriptEnabled") internal class Trainer(val act: MainActivity) {
    val web = WebView(act); var ready = false; var failed = false; var changed: () -> Unit = {}
    private fun seen() { if (!ready && !failed) { ready = true; changed() } }
    init {
        web.settings.javaScriptEnabled = true; web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            /** Only the training stays in the app. Every other address opens in the browser. */
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean { if (r.url.host == Uri.parse(TRAINING).host) return false; if (r.url.scheme in setOf("https", "mailto", "tel")) runCatching { act.startActivity(Intent(Intent.ACTION_VIEW, r.url)) }; return true }
            /** Older phones do not know this word, and the site would stop working halfway. */
            override fun onPageStarted(v: WebView, u: String, i: android.graphics.Bitmap?) { v.evaluateJavascript("if(typeof globalThis==='undefined')window.globalThis=window", null) }
            /** The site waits for its letters from another address before it shows anything. The letters of the phone are used instead. */
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? = if (r.url.host == "fonts.googleapis.com") WebResourceResponse("text/css", "utf-8", java.io.ByteArrayInputStream(ByteArray(0))) else null
            /** The page can be seen: the waiting sign goes, even while the site still loads pictures. */
            override fun onPageCommitVisible(v: WebView, u: String) = seen()
            override fun onPageFinished(v: WebView, u: String) = seen()
            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) { if (r.isForMainFrame && !failed) { failed = true; ready = false; changed() } }
        }
        web.webChromeClient = object : WebChromeClient() {
            /** As soon as the text of the page is there, the waiting sign goes. */
            override fun onProgressChanged(v: WebView, n: Int) { if (!ready) v.evaluateJavascript("!!document.body&&document.body.innerText.length>200") { if (it == "true") seen() } }
        }
        web.loadUrl(TRAINING)
    }
}
internal var trainer: Trainer? = null
/** Gives the loaded training, or starts a new one after an error. */
private fun MainActivity.training(): Trainer = trainer?.takeIf { it.act === this && !it.failed } ?: Trainer(this).also { trainer = it }
internal var trainingBack: () -> Unit = {}
internal fun MainActivity.trainingPage() { val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE); setPadding(dp(16), dp(8), dp(16), 0); clipToPadding = false }; page.bar(w("AWD training", "AWD ट्रेनिंग")); page.addView(LinearLayout(this).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL; pills(this) }, wide(4)); root.addView(page, FrameLayout.LayoutParams(FULL, FULL)); val box = FrameLayout(this); page.addView(box, LinearLayout.LayoutParams(FULL, 0, 1f).apply { topMargin = dp(8); leftMargin = -dp(16); rightMargin = -dp(16) })
    val t = training(); (t.web.parent as? ViewGroup)?.removeView(t.web); t.web.onResume(); box.addView(t.web, FrameLayout.LayoutParams(FULL, FULL)); val wait = ProgressBar(this); box.addView(wait, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER))
    t.changed = { if (at == Screen.WEB) { wait.visibility = View.GONE
        if (!t.failed) store.put("p.awd_seen", "1") else { t.web.visibility = View.GONE; box.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(10), dp(20), 0); box(pale) { words(w("The training needs internet. Please switch it on and try again.", "ट्रेनिंग के लिए इंटरनेट चाहिए। उसे चालू करके फिर कोशिश कीजिए।")) }; glow(this, w("Try again", "फिर कोशिश कीजिए"), "undo") { go(Screen.WEB) }; line(this, w("Training without internet", "बिना इंटरनेट की ट्रेनिंग"), "next") { openTraining() } }) } } }
    if (t.ready) t.changed()
    trainingBack = { if (t.web.canGoBack() && !t.failed) t.web.goBack() else { t.web.onPause(); go(Screen.JOIN) } } }

