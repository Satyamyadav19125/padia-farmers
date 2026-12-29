package earth.padiahorizon.farmer

import android.Manifest.permission.*
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.webkit.*
import androidx.core.content.FileProvider
import earth.padiahorizon.advisor.*
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/* The advisor inside Padia Farmers. The page and its answers are the tested ones; offline everything runs on this phone and nothing is sent. Online, only the question goes to the advisor's server, which understands messy talk better; if it does not answer, the phone does. */
private const val HOME = "https://advisor.padia/"
private val think = Executors.newSingleThreadExecutor(); private val earWork = Executors.newSingleThreadExecutor()
private const val ONLINE = "http://127.0.0.1:8110/"   // for now the computer the phone is connected to (adb reverse)
private val web = Executors.newCachedThreadPool()
private fun online(what: String, body: String): String? = runCatching { (java.net.URL(ONLINE + what).openConnection() as java.net.HttpURLConnection).run { connectTimeout = 2500; readTimeout = 15000; requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json")
    try { outputStream.use { it.write(body.toByteArray()) }; if (responseCode == 200) inputStream.bufferedReader().use { it.readText() } else null } finally { disconnect() } } }.getOrNull()
/** Is there internet right now? The switch on the page follows it. */
private fun net(c: android.content.Context) = c.applicationContext.getSystemService(android.net.ConnectivityManager::class.java)
private fun good(n: android.net.NetworkCapabilities?) = n != null && n.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) && n.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
private fun there(c: android.content.Context) = net(c).run { good(getNetworkCapabilities(activeNetwork)) }
private var netWatch: android.net.ConnectivityManager.NetworkCallback? = null
private fun MainActivity.watchNet() { val tell = { v: Boolean -> runOnUiThread { (advisor as? WebView)?.evaluateJavascript("window.netIs&&netIs($v)", null) } }
    netWatch = object : android.net.ConnectivityManager.NetworkCallback() { override fun onCapabilitiesChanged(n: android.net.Network, x: android.net.NetworkCapabilities) { tell(good(x)) }; override fun onLost(n: android.net.Network) { tell(false) } }.also { net(this).registerDefaultNetworkCallback(it) } }
/** Back in the advisor. Fresh = the farmer really was away, not only in the camera: Online again, if there is internet. */
private fun MainActivity.advisorBack(fresh: Boolean) { (advisor as? WebView)?.let { v -> v.onResume(); val c = applicationContext; earWork.execute { runCatching { Ears.warm(c) } }; v.evaluateJavascript("if(window.netIs){netIs(${there(this)});${if (fresh) "netFresh()" else ""}}", null) } }
private var shown = ""   // the field the page knows

/** Place and acres come from the map the farmer made. Without a map: what the farmer said. */
private fun MainActivity.fieldNow(): JSONObject { val a = store.a
    val map = mapped(); if (map && "region" !in a) a["org"]?.split(" ")?.let { (y, x) -> store.put("region", Region.of(this, y.toDouble(), x.toDouble()).ifEmpty { "?" }) }
    return JSONObject().put("mapped", map).put("place", (if (map) a["region"] else a["saidplace"]).orEmpty().replace("?", "")).put("acres", a[if (map) "area" else "saidacres"]?.toDoubleOrNull() ?: "").put("variety", a["avar"].orEmpty()).put("date", a["adate"].orEmpty()).put("hindi", hindi) }

private class Phone(val m: MainActivity, val v: WebView) {
    /** A question about the farmer's own answers is answered here, on the phone. It never goes online. */
    @JavascriptInterface fun call(id: Int, what: String, body: String) { if (what != "ask") think(id, what, body) else v.post { val own = runCatching { m.ownAnswer(body) }.onFailure { android.util.Log.e("Advisor", "own", it) }.getOrNull(); if (own != null) v.evaluateJavascript("answered($id,true,${JSONObject.quote(own)})", null) else think(id, what, body) } }
    private fun think(id: Int, what: String, body: String) { val hear = what == "hear"; val on = what == "ask" && JSONObject(body).optString("mode") == "online"; (if (hear) earWork else if (on) web else think).execute {
        val r = runCatching { if (hear) JSONObject().put("text", Ears.words(m.applicationContext, body)).toString() else if (!on) Brain.call(m.applicationContext, what, body) else online(what, body) ?: JSONObject(Brain.call(m.applicationContext, what, body)).put("online", false).toString() }.onFailure { android.util.Log.e("Advisor", what, it) }
        v.post { v.evaluateJavascript("answered($id,${r.isSuccess},${JSONObject.quote(r.getOrDefault("{}"))})", null) } } }
    @JavascriptInterface fun field() = m.fieldNow().toString()
    @JavascriptInterface fun keep(t: String) = v.post { val o = JSONObject(t); m.store.put("avar", o.optString("variety")); m.store.put("adate", o.optString("date")); if (!m.mapped()) { m.store.put("saidplace", o.optString("place")); m.store.put("saidacres", o.optString("acres")) } else if (m.store.a["region"].orEmpty().startsWith("?")) m.store.put("region", "?" + o.optString("place"))   /* near a border the farmer says it, and may correct it */; shown = m.fieldNow().toString() }
    @JavascriptInterface fun online() = there(m)
    @JavascriptInterface fun back() = v.post { m.goBack() }
    @JavascriptInterface fun measure() = v.post { m.measureField(Screen.ADVISOR) }
    @JavascriptInterface fun hush() = v.post { m.hush() }
    @JavascriptInterface fun say(t: String, hi: Boolean) = v.post { m.sayIn(t, hi) }
}
/** The app's own voice. at(text, word) runs on the screen thread while it speaks. false = this app has no own voice. */
private var voiceBad = false
internal fun MainActivity.ownVoice(texts: List<String>, hi: Boolean, at: (Int, Int) -> Unit, end: () -> Unit, fail: () -> Unit): Boolean { if (voiceBad) return false; val mine = turn
    fun ui(f: () -> Unit) = runOnUiThread { if (mine == turn) f() }
    Mouth.say(applicationContext, texts, hi, { n, w -> ui { at(n, w) } }, { ui(end) }, { voiceBad = true; ui(fail) }); return true }
internal fun ownHush() = Mouth.stop()
private fun MainActivity.sayIn(text: String, hi: Boolean) { hush(); if (ownVoice(listOf(text), hi, { _, _ -> }, {}, { sayIn(text, hi) })) return; val t = tts ?: run { tts = TextToSpeech(this) { s -> runOnUiThread { if (s == TextToSpeech.SUCCESS) sayIn(text, hi) else { tts = null; noVoice() } } }; return }
    if (t.setLanguage(if (hi) Locale("hi", "IN") else Locale("en", "IN")) < 0) return noVoice(); t.setSpeechRate(.92f); t.setOnUtteranceProgressListener(null); t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "advisor") }

/** Built quietly while the farmer looks at the home page, so the advisor opens at once. */
internal fun MainActivity.advisorEarly() { root.postDelayed({ if (advisor == null && at == Screen.HOME && !isDestroyed) advisorPage(early = true) }, 700) }
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface") internal fun MainActivity.advisorPage(early: Boolean = false): WebView {
    val now = fieldNow().toString(); (advisor as? WebView)?.let { v -> (v.parent as? android.view.ViewGroup)?.removeView(v); advisorBack(picked == null && taken1 == null); if (now != shown) { shown = now; v.evaluateJavascript("fieldChanged()", null) }; return v }
    shown = now; val c = applicationContext; think.execute { runCatching { Brain.warm(c) } }; if (!early) earWork.execute { runCatching { Ears.warm(c) } }
    if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
    val v = WebView(this); advisor = v; v.setBackgroundColor(0); v.settings.apply { javaScriptEnabled = true; allowFileAccess = false; allowContentAccess = true; mediaPlaybackRequiresUserGesture = false; textZoom = 100 }
    v.addJavascriptInterface(Phone(this, v), "Phone")
    v.webViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(w: WebView, r: WebResourceRequest): WebResourceResponse? { val u = r.url; if (u.scheme == "blob" || u.scheme == "data") return null; val f = u.path.orEmpty().trimStart('/').ifEmpty { "index.html" }
            val type = when (f.substringAfterLast('.')) { "html" -> "text/html"; "webp" -> "image/webp"; "woff2" -> "font/woff2"; else -> "application/octet-stream" }
            return runCatching { check(u.host == "advisor.padia" && ".." !in f); WebResourceResponse(type, if (type == "text/html") "utf-8" else null, assets.open("advisor/$f")) }.getOrElse { WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), "".byteInputStream()) } }
        override fun shouldOverrideUrlLoading(w: WebView, r: WebResourceRequest): Boolean { if (r.url.scheme == "tel") runCatching { startActivity(Intent(Intent.ACTION_DIAL, r.url)) }; return true }
        override fun onRenderProcessGone(w: WebView, d: RenderProcessGoneDetail): Boolean { advisorClose(); if (at == Screen.ADVISOR) go(Screen.HOME); return true } }
    v.webChromeClient = object : WebChromeClient() {
        override fun onPermissionRequest(r: PermissionRequest) { val mic = arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE); if (r.resources.toList() != mic.toList()) return r.deny(); allow(RECORD_AUDIO) { if (it) r.grant(mic) else r.deny() } }
        override fun onShowFileChooser(w: WebView, done: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
            allow(CAMERA) { ok -> val f = File(cacheDir, "ask").run { mkdirs(); File(this, "photo.jpg") }; val u = FileProvider.getUriForFile(this@advisorPage, "$packageName.photo", f)
                val gallery = { picked = { x -> done.onReceiveValue(x?.let { arrayOf(it) }) }; runCatching { pick.launch("image/*") }.onFailure { done.onReceiveValue(null) }; Unit }
                if (!ok) gallery() else { taken1 = { yes -> done.onReceiveValue(if (yes) arrayOf(u) else null) }; runCatching { take.launch(u) }.onFailure { gallery() } } }; return true } }
    watchNet(); v.loadUrl(HOME); return v
}
/** Leaving the page: stop recording and speaking, keep the talk, give the voice's memory back. */
internal fun MainActivity.advisorQuiet() { (advisor as? WebView)?.let { it.evaluateJavascript("if(typeof L!='undefined'&&L)close()", null); it.onPause() }; earWork.execute { Ears.close() } }
/** Back in the advisor first closes what is open on the page (the field window, or the speaking), then it goes home. */
internal fun MainActivity.advisorBack() { val w = advisor as? WebView ?: return go(Screen.HOME)
    w.evaluateJavascript("(()=>{const d=document.querySelector('dialog[open]');if(d){d.close();return 1}if(typeof L!='undefined'&&L){close();return 1}return 0})()") { r -> if (at == Screen.ADVISOR && r != "1") go(Screen.HOME) } }
internal fun MainActivity.advisorClose() { (advisor as? WebView)?.let { (it.parent as? android.view.ViewGroup)?.removeView(it); it.destroy() }; advisor = null; netWatch?.let { w -> runCatching { net(this).unregisterNetworkCallback(w) } }; netWatch = null; earWork.execute { Ears.close() } }
