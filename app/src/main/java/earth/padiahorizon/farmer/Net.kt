package earth.padiahorizon.farmer

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/* Padia Horizon and its server. Padia Farmers sends nothing yet: its answers stay on the phone until there is a server for them. */
private const val BASE = "http://127.0.0.1:8101/api/"   // for now the computer the phone is connected to (adb reverse)
class Reply(val code: Int, val text: String) { val ok get() = code == 200; val o: JSONObject by lazy { runCatching { JSONObject(text) }.getOrElse { JSONObject() } } }
fun ask(method: String, path: String, key: String, body: JSONObject? = null): Reply { var c: HttpURLConnection? = null
    return try { c = (URL(BASE + path).openConnection() as HttpURLConnection).apply { requestMethod = method; connectTimeout = 4000; readTimeout = 8000; setRequestProperty("x-padia", "1"); if (key.isNotEmpty()) setRequestProperty("Authorization", "Bearer $key")
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json"); outputStream.use { it.write(body.toString().toByteArray()) } } }
        val n = c.responseCode; Reply(n, (if (n < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()) } catch (e: Exception) { Reply(0, "") } finally { c?.disconnect() } }
/** These never leave the phone yet: ID and bank numbers, and every photo. */
private val PRIVATE = setOf("four", "bacc", "ifsc", "bname", "ophone", "photo", "phone", "phone2", "code", "map", "org", "drawn", "formok", "awdok")
fun open(a: Map<String, String>) = JSONObject(a.filter { (k, v) -> !k.startsWith("p.") && k !in PRIVATE && !v.endsWith(".jpg") } as Map<*, *>)

private val main = Handler(Looper.getMainLooper())
private fun MainActivity.web(work: () -> Reply, then: (Reply) -> Unit) { if (net.isShutdown) return; net.execute { val r = work(); main.post { if (!isDestroyed) then(r) } } }
/** Looks for news while a page that shows it is open. */
internal fun MainActivity.listen() { hearing = true; main.removeCallbacksAndMessages(null); beat() }
internal fun MainActivity.deaf() { hearing = false; main.removeCallbacksAndMessages(null) }
private fun MainActivity.beat() { if (!hearing) return; if (!BuildConfig.TEAM) return; if (store.me.isNotEmpty() && at in setOf(Screen.PROJECT, Screen.TEAM, Screen.FARMER, Screen.SENT)) syncTeam(); main.postDelayed({ beat() }, 4000) }
private fun MainActivity.show(changed: Boolean) { if (changed && sheet == null && (at == Screen.PROJECT || at == Screen.TEAM || at == Screen.FARMER || at == Screen.SENT)) redraw() }

/* ---------- Padia Horizon ---------- */
internal fun MainActivity.syncTeam() { if (talking || demos.none { it.mail == store.me && it.role != "customer" }) return; talking = true; val s = store; val me = s.me; val t = s.token
    if (t.isEmpty()) return web({ ask("POST", "signin", "", JSONObject().put("email", me).put("password", "change-me")) }) { r -> talking = false; val o = online; online = r.code != 0; if (r.ok && s.me == me) { s.token = r.o.getString("token"); syncTeam() } else show(o != online) }
    val here = s.key; val out = s.jobs.mapNotNull { c -> s.use(c); val id = s.jobId; if (s.stopping.isNotEmpty()) Triple("jobs/$id/stop", JSONObject().put("why", s.stopping), c) else if (s.finished) Triple("jobs/$id/done", JSONObject().put("answers", open(s.a)), c) else null }; s.use(here)
    web({ out.forEach { (p, b, _) -> ask("POST", p, t, b) }; ask("GET", "jobs", t) }) { r -> talking = false; val net0 = online; online = r.code != 0
        if (r.code == 401) { s.token = ""; return@web }; if (!r.ok || s.me != me) { if (net0 != online) show(true); return@web }
        val l = JSONArray(r.text); val was = s.shown; val now = s.key; val codes = mutableListOf<String>()
        for (i in 0 until l.length()) { val u = l.getJSONObject(i); val c = u.getString("code"); codes += c; s.use(c); val state = u.getString("state"); val fresh = s.jobId != u.getInt("id")
            if (fresh) { s.jobId = u.getInt("id"); s.step = 0; s.finished = false; s.stopping = ""; s.stop = ""; s.got = false }
            val done = state == "checking" || state == "enrolled"; if (done || state == "stopped") { s.finished = false; s.stopping = "" }
            if (!s.finished && (s.step == 0 || done)) { val m = u.optJSONObject("answers")?.let { map(it.toString()) }.orEmpty().toMutableMap(); m["code"] = c; if (!u.isNull("phone")) m["phone"] = u.getString("phone"); val p = u.getJSONArray("points"); m["map"] = (0 until p.length()).joinToString(";") { k -> p.getJSONArray(k).let { "${it.getDouble(0).toFloat()} ${it.getDouble(1).toFloat()}" } }; m["area"] = String.format(java.util.Locale.ENGLISH, "%.2f", u.getDouble("acres")); s.putAll(m) }
            if (state == "open" && s.status == Status.SENT && !s.finished) s.step = 0
            s.steps = u.getJSONArray("steps").let { x -> (0 until x.length()).joinToString(",") { x.getString(it) } }; s.project = u.getString("project"); s.alone = u.getString("who") == "farmer"
            s.status = when { state == "enrolled" -> Status.ENROLLED; state == "checking" -> Status.SENT; s.finished -> s.status; else -> Status.REGISTERED }
            s.stop = when { state == "stopped" -> u.optString("note"); s.stopping.isNotEmpty() -> s.stopping; state == "open" && !u.isNull("note") -> w("Our team asks you to look at the answers again.", "हमारी टीम चाहती है कि आप जवाब फिर से देखें।"); else -> "" } }
        s.jobs = codes; s.use(if (at == Screen.FARMER && now !in codes && now.isNotEmpty()) "" else now); s.shown = r.text.hashCode().toString() + s.jobs.count(); if (at == Screen.FARMER && s.key.isEmpty()) return@web go(Screen.PROJECT); show(was != s.shown || !net0) } }
/** The team's answer from the phone. */
internal fun MainActivity.decide(what: String) { val t = store.token; val id = store.jobId; web({ ask("POST", "jobs/$id/$what", t, JSONObject()) }) { r -> online = r.code != 0; if (r.ok) { store.step = 0; syncTeam() } else help(w("It did not arrive. Check the internet and try again.", "यह पहुँचा नहीं। इंटरनेट देखकर फिर कोशिश कीजिए।")) } }
