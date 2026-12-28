package earth.padiahorizon.farmer

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.text.Spanned
import android.text.SpannableString
import android.view.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT as FULL
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT as WRAP
import android.webkit.*
import android.widget.*

/* The first pages of Padia Farmers: the language, the home page with its eight parts, the training and the helper. The questions are in ProjectPages.kt. */
private val GREEN = Color.parseColor("#1d7a4c")
internal val heard = mutableSetOf<String>()   // helper texts already spoken since the app was started
internal val ART = mapOf("pump" to R.drawable.a_pump, "canal" to R.drawable.a_canal, "rain" to R.drawable.a_rain, "farm" to R.drawable.a_farm, "wild" to R.drawable.a_wild, "wet" to R.drawable.a_wet, "free" to R.drawable.a_free, "flag" to R.drawable.a_flag, "dunno" to R.drawable.a_dunno, "hand" to R.drawable.a_hand, "mach" to R.drawable.a_mach, "seed" to R.drawable.a_seed)
internal val WHO = mapOf("m" to R.drawable.a_g_m, "f" to R.drawable.a_g_f, "o" to R.drawable.a_g_o)

/* ---------- pieces ---------- */
internal fun MainActivity.ico(n: String, size: Int = 30, color: Int = ink, line: Float = 2.2f) = ImageView(this).apply { setImageDrawable(Icon(n, color, dp(size), line)) }
/** A tap you can feel: the button gives in a little and the phone ticks. */
@SuppressLint("ClickableViewAccessibility") internal fun View.press(f: () -> Unit) { setOnClickListener { it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); f() }
    setOnTouchListener { v, e -> when (e.actionMasked) { MotionEvent.ACTION_DOWN -> v.animate().scaleX(.97f).scaleY(.97f).setDuration(70); MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(120) }; false } }
private fun MainActivity.button(t: String, icon: String?, fill: Int, on: Int, edge: Int?, light: Boolean, high: Int, size: Float) = LinearLayout(this).apply { gravity = Gravity.CENTER; minimumHeight = dp(high + if (light) 12 else 0); val q = if (light) 6 else 0; background = if (light) Glow(fill, 0, dp(12).toFloat(), dp(6).toFloat(), true) else shape(fill, 12, edge, 1); setPadding(dp(12 + q), dp(5 + q), dp(12 + q), dp(5 + q)); contentDescription = t
    if (icon != null) addView(ico(icon, 22, on), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(10) }); addView(TextView(context).apply { style(t, size, true, on); gravity = Gravity.CENTER; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }) }
/** The next thing to do: green and glowing. */
internal fun MainActivity.glow(p: LinearLayout, t: String, icon: String, f: () -> Unit): View { val b = button(t, icon, GREEN, Color.WHITE, null, true, 48, 17f); b.press(f); p.addView(b, LinearLayout.LayoutParams(FULL, WRAP).apply { setMargins(-dp(6), dp(8), -dp(6), 0) }); return b }
internal fun MainActivity.cameraButton(): View = button(w("Take photo", "फ़ोटो लीजिए"), "cam", GREEN, Color.WHITE, null, true, 52, 18f)
internal fun MainActivity.line(p: LinearLayout, t: String, icon: String, f: () -> Unit) { val b = button(t, icon, Color.WHITE, ink, ink, false, 46, 16f); b.press(f); p.addView(b, wide(6)) }
internal fun MainActivity.dark(p: LinearLayout, t: String, icon: String, f: () -> Unit) { val b = button(t, icon, ink, Color.WHITE, null, false, 48, 17f); b.press(f); p.addView(b, wide(14)) }
private fun MainActivity.image(r: Int) = ImageView(this).apply { setImageResource(r); scaleType = ImageView.ScaleType.FIT_CENTER }
private fun row(c: android.content.Context, f: LinearLayout.() -> Unit) = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; f() }
private fun part(w: Float = 1f) = LinearLayout.LayoutParams(0, WRAP, w)
/** A green tick in a circle. */
private fun MainActivity.done(size: Int) = FrameLayout(this).apply { background = shape(good, size / 2, Color.WHITE, 3); addView(ico("tick", size / 2, Color.WHITE, 3.6f), FrameLayout.LayoutParams(dp(size * 6 / 10), dp(size * 6 / 10), Gravity.CENTER)) }

/** The helper's button. It stands at the top of the page, so it never covers an answer. */
internal fun MainActivity.helpPill() = row(this) { background = shape(Color.WHITE, 21, if (at == Screen.HOME) null else ink, 1); setPadding(dp(10), dp(3), dp(14), dp(3)); minimumHeight = dp(42); contentDescription = w("Help", "मदद"); press { talk() }; addView(image(R.drawable.pipe), LinearLayout.LayoutParams(dp(24), dp(32)).apply { marginEnd = dp(8) }); addView(TextView(context).apply { style(w("Help", "मदद"), 15f, true) }) }

/** Home and Help, at the top of every page. */
internal fun MainActivity.pills(r: LinearLayout) { r.addView(row(this) { background = shape(Color.WHITE, 21, ink, 1); setPadding(dp(10), dp(3), dp(14), dp(3)); minimumHeight = dp(42); contentDescription = w("Home", "होम"); press { go(Screen.HOME) }; addView(ico("home", 22), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(6) }); addView(TextView(context).apply { style(w("Home", "होम"), 15f, true) }) }, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = dp(8) }); r.addView(helpPill()) }

/* ---------- the language ---------- */
internal fun MainActivity.choose(code: String, keep: Boolean = true) { if (keep) store.lang = code; speakIn(code); (root.parent as View).layoutDirection = if (code == "ur") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR }
internal fun MainActivity.welcomePage(p: LinearLayout) { p.opening(false); p.white { title("भाषा चुनिए"); words("Choose your language", 16f); languages(this) { choose(it); go(Screen.HOME) } } }
private fun MainActivity.languages(p: LinearLayout, f: (String) -> Unit) = LANGS.chunked(2).forEach { two -> p.addView(LinearLayout(this).apply { layoutDirection = View.LAYOUT_DIRECTION_LTR; two.forEachIndexed { i, (code, name) -> addView(button(name, false, code == store.lang).apply { press { f(code) } }, part().apply { if (i > 0) leftMargin = dp(10) }) }; if (two.size == 1) addView(View(context), part().apply { leftMargin = dp(10) }) }, wide(9)) }
/** The small button on every page: shows the language and changes it. */
internal fun MainActivity.languageSheet() = sheet { b -> b.head(w("Choose your language", "भाषा चुनिए")); languages(b) { closeHelp(); choose(it); redraw() } }

/* ---------- home: eight parts, one below the other ---------- */
private class Part(val id: String, val pic: Int, val secs: List<Sec>, val name: String)
private fun parts() = listOf(Part("reg", R.drawable.a_t_profile, listOf(REGISTRATION), REGISTRATION.text), Part("pre", R.drawable.a_t_form, listOf(PRE), PRE.text), Part("kyc", R.drawable.a_flag, GROUPS.getValue("kyc"), "KYC"),
    Part("five", R.drawable.a_farm, BASELINE, w("Baseline survey", "बेसलाइन सर्वे")), Part("awd", R.drawable.a_t_awd, emptyList(), w("AWD training", "AWD ट्रेनिंग")), Part("end", R.drawable.a_hand, listOf(END), END.text), Part("adviser", R.drawable.pipe, emptyList(), w("Adviser", "सलाहकार")), Part("measure", R.drawable.a_t_measure, GROUPS.getValue("measure"), w("Measurement", "नाप")))
private fun done(x: Part, a: A) = when (x.id) { "adviser" -> false; "awd" -> a("awd_seen") != ""; "measure" -> full(PIPE, a); else -> x.secs.all { full(it, a) } }
/** The pipe is fixed before the harvest, so it comes before the survey at the end of the season. The adviser can be asked at any time. */
private fun next(all: List<Part>, a: A) = listOf("reg", "pre", "kyc", "five", "awd", "measure", "end").map { id -> all.first { it.id == id } }.firstOrNull { isOpen(it.id, a) && !done(it, a) }
private fun MainActivity.nextStep(): String? = next(parts(), get())?.name
internal fun MainActivity.homePage(p: LinearLayout) { val a = get(); val all = parts(); val id = a("farm_id")
    if (store.demo > 0) p.box(GOLD) { words(say("Demo {0}", "डेमो {0}", store.demo), 18f, true); line(this, w("Close the demo", "डेमो बंद कीजिए"), "cross") { closeDemo() } }
    p.words(if (a("name").isEmpty() || !full(REGISTRATION, a)) w("Welcome", "नमस्ते") else say("Hello {0}", "नमस्ते {0}", shownName(a("name"), a)), 20f, true)
    if (id.isNotEmpty()) p.addView(TextView(this).apply { style(w("Farm ID", "खेत आईडी") + ": " + id, 15f, true); background = shape(pale, 10); setPadding(dp(12), dp(5), dp(12), dp(5)) }, wide(4)); p.space(2)
    val next = next(all, a)
    all.forEachIndexed { i, x -> val after = when (x.id) { "five", "awd", "measure" -> 3; "end" -> 4; else -> i }; val ok = isOpen(x.id, a) && done(x, a); val open = isOpen(x.id, a); val closed = full(PRE, a) && ruledOut(a).isNotEmpty(); val out = x.id == "kyc" && closed
        val says = if (x.id == "adviser") w("Ask anything about paddy and AWD", "धान और AWD के बारे में कुछ भी पूछिए") else if (x.id == "pre" && closed) w("Your field cannot join now", "आपका खेत अभी शामिल नहीं हो सकता") else if (closed && !open) w("Closed", "बंद") else if (ok && x.id == "measure") say("Readings: {0}", "नाप: {0}", readings(a("readings")).size) else if (ok) w("Complete", "पूरा हुआ") else if (out) w("Your field cannot join now", "आपका खेत अभी शामिल नहीं हो सकता") else if (!open) say("Opens after step {0}", "चरण {0} के बाद खुलेगा", after) else if (x.id == "kyc" && a("consent") == "no" && full(PROJECT, a)) w("You did not agree", "आप सहमत नहीं हुए") else if (x.id == "measure") w("First fix the pipe", "पहले पाइप लगाइए") else if (x.secs.size > 1) say("{0} of {1} complete", "{1} में से {0} पूरे", x.secs.count { full(it, a) }, x.secs.size) else if (x.secs.isNotEmpty() && x.secs.any { s -> pages(s, a).any { g -> g.qs.any { !told(it) && a(it.id) != "" } } }) w("Continue", "आगे भरिए") else if (x.id == "end") w("Fill in after the harvest", "कटाई के बाद भरिए") else if (x === next) w("Start here", "यहाँ से शुरू कीजिए") else w("Open", "खुला है")
        tile(p, x.pic, "${i + 1}. ${x.name}", says, ok, !open, x === next, x.id == "pre" && closed) { when {
            closed && !open -> talk(w("Your field cannot join the project now.", "आपका खेत अभी प्रोजेक्ट में शामिल नहीं हो सकता।") + " " + ruledOut(a).joinToString(" ") + " " + w("If an answer is wrong, open the pre-enrollment and change it.", "कोई जवाब गलत हो, तो प्री-एनरोलमेंट खोलकर बदलिए।"), "lock")
            !open -> talk(say("Please complete step {0} first.", "पहले चरण {0} पूरा कीजिए।", after), "lock")
            x.id == "awd" -> go(Screen.TRAIN); x.id == "adviser" -> go(Screen.ADVISER); x.secs.size > 1 -> openGroup(x.id); else -> openSection(x.secs[0]) } } }
    if (isOpen("awd", a)) p.postDelayed({ if (p.isAttachedToWindow && at == Screen.HOME && !isDestroyed) training() }, 1200)
    if (a("fixed") != "" && store.demo == 0) { p.space(6); line(p, w("Another farmer", "दूसरे किसान"), "undo") { sheet { b -> b.head(w("Open the app for another farmer?", "दूसरे किसान के लिए ऐप खोलें?")); b.words(w("Your answers stay on this phone. Write your mobile number in step 1 to open them again.", "आपके जवाब इस फ़ोन में रहेंगे। इन्हें फिर से खोलने के लिए चरण 1 में अपना मोबाइल नंबर लिखिए।"))
        glow(b, w("Yes", "हाँ"), "next") { closeHelp(); store.leave(); go(Screen.HOME) }; b.second(w("No, go back", "नहीं, वापस जाइए")) { closeHelp() } } } }
}

/* ---------- AWD training: the training tool of Padia Horizon ---------- */
private const val TRAINING = "https://awd-training-tool.vercel.app/"
/** The training site. It is loaded quietly while the home page is open, so that it is there at once when the farmer opens step 5. */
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
internal fun MainActivity.trainingPage() { val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE); setPadding(dp(16), dp(8), dp(16), 0); clipToPadding = false }; page.bar(w("AWD training", "AWD ट्रेनिंग")); page.addView(row(this) { gravity = Gravity.END or Gravity.CENTER_VERTICAL; pills(this) }, wide(4)); root.addView(page, FrameLayout.LayoutParams(FULL, FULL)); val box = FrameLayout(this); page.addView(box, LinearLayout.LayoutParams(FULL, 0, 1f).apply { topMargin = dp(8); leftMargin = -dp(16); rightMargin = -dp(16) })
    val t = training(); (t.web.parent as? ViewGroup)?.removeView(t.web); t.web.onResume(); box.addView(t.web, FrameLayout.LayoutParams(FULL, FULL)); val wait = ProgressBar(this); box.addView(wait, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER))
    t.changed = { if (at == Screen.TRAIN) { wait.visibility = View.GONE
        if (!t.failed) store.put("p.awd_seen", "1") else { t.web.visibility = View.GONE; box.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(10), dp(20), 0); box(pale) { words(w("The training needs internet. Please switch it on and try again.", "ट्रेनिंग के लिए इंटरनेट चाहिए। उसे चालू करके फिर कोशिश कीजिए।")) }; glow(this, w("Try again", "फिर कोशिश कीजिए"), "undo") { go(Screen.TRAIN) } }) } } }
    if (t.ready) t.changed()
    trainingBack = { if (t.web.canGoBack() && !t.failed) t.web.goBack() else { t.web.onPause(); go(Screen.HOME) } } }

/* ---------- the helper: explains the page, in writing and with the voice ---------- */
private fun MainActivity.tipFor(): String = when (at) { Screen.WELCOME -> "भाषा चुनिए। Choose your language."
    Screen.HOME -> w("There are 8 steps. Do them one after the other, from top to bottom. The step with the green light is next. A green tick means it is complete.", "यहाँ 8 चरण हैं। ऊपर से नीचे, एक के बाद एक कीजिए। जो हरा चमक रहा है, वह अगला चरण है। हरा निशान, यानी चरण पूरा हो गया।") + (nextStep()?.let { " " + say("Your next step is: {0}.", "आपका अगला चरण है: {0}।", it) } ?: "")
    Screen.ADVISER -> w("Write or speak your question. The Adviser explains paddy and AWD.", "अपना सवाल लिखिए या बोलिए। सलाहकार धान और AWD के बारे में समझाता है।"); Screen.DEMO -> demoText()
    Screen.PROJ -> if (group == "kyc") w("The KYC has two parts. Do them one after the other.", "KYC के दो हिस्से हैं। एक के बाद एक भरिए।") else if (group == "measure") w("First fix the AWD pipe in the field. Then you can take readings.", "पहले खेत में AWD पाइप लगाइए। फिर आप नाप ले सकते हैं।") else w("The baseline survey has three parts. Do them one after the other.", "बेसलाइन सर्वे के तीन हिस्से हैं। एक के बाद एक भरिए।"); Screen.REVIEW -> w("Here you see your answers. You can change them.", "यहाँ आपके जवाब हैं। आप इन्हें बदल सकते हैं।")
    Screen.CAMERA -> w("Hold the phone still. Everything must be inside the picture.", "फ़ोन को स्थिर रखिए। सब कुछ फ़ोटो में आना चाहिए।")
    Screen.TRAIN -> w("This is the AWD training. Move the page up and read each part. Then you can answer the questions of the quiz.", "यह AWD की ट्रेनिंग है। पेज को ऊपर खिसकाइए और हर भाग पढ़िए। फिर क्विज़ के सवालों के जवाब दीजिए।")
    else -> questionTip() }
/** A tap on Help always speaks. A message that comes by itself is spoken only the first time; after that the blue button repeats it. */
internal fun MainActivity.talk(problem: String? = null, icon: String = "tick", say: Boolean = true) { val all = problem ?: tipFor(); val first = (heard.add(all) || problem == null) && say; val fader = Fader(all.split(" ").size, if (hindi) 330 else 280, first && moves()); var n = 0
    val text = FadeText(this).apply { val s = SpannableString(all); var k = 0; all.split(" ").forEach { s.setSpan(fader.Word(n++), k, k + it.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); k += it.length + 1 }; style("", 17f); text = s; setLineSpacing(0f, 1.1f); this.fader = fader; background = shape(pale, 16); setPadding(dp(16), dp(14), dp(16), dp(14)) }
    sheet { b -> b.addView(row(this) { gravity = Gravity.END; addView(ico("cross", 30).apply { scaleType = ImageView.ScaleType.CENTER; contentDescription = w("Close", "बंद कीजिए"); press { closeHelp() } }, LinearLayout.LayoutParams(dp(46), dp(46))) })
        b.addView(LinearLayout(this).apply { gravity = Gravity.BOTTOM; addView(image(R.drawable.pipe).apply { if (moves()) { val v = this; fun bob(up: Boolean) { v.animate().translationY(if (up) -dp(4).toFloat() else 0f).setDuration(1200).withEndAction { if (v.isAttachedToWindow) bob(!up) } }; post { bob(true) } } }, LinearLayout.LayoutParams(dp(56), dp(72))); addView(text, part().apply { marginStart = dp(12) }) }, wide(0))
        val l = button(w("Listen", "सुनिए"), "speak", water, Color.WHITE, null, false, 46, 16f); l.press { speak(all, true, null) }; b.addView(l, wide(14))
        if (problem != null) glow(b, w("OK", "ठीक है"), icon) { closeHelp() } else { if (at != Screen.CAMERA) line(b, w("Listen to this page", "यह पेज सुनिए"), "words") { closeHelp(); page()?.let { read(it) } }; if (at != Screen.HOME && at != Screen.WELCOME) line(b, w("Home", "होम"), "home") { go(Screen.HOME) } } }
    if (first) { if (problem == null) loud(); speak(all, false, fader) }
}
