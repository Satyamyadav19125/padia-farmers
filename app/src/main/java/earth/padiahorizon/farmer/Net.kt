package earth.padiahorizon.farmer

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/* The phones and the server. Farmers: pre-enrollment > server > update > enrollment > reading. Everything is first kept on the phone and sent when the server answers. */
private const val BASE = "http://127.0.0.1:8101/api/"   // for now the computer the phone is connected to (adb reverse)
class Reply(val code: Int, val text: String) { val ok get() = code == 200; val o: JSONObject by lazy { runCatching { JSONObject(text) }.getOrElse { JSONObject() } } }
fun ask(method: String, path: String, key: String, body: JSONObject? = null): Reply { var c: HttpURLConnection? = null
    return try { c = (URL(BASE + path).openConnection() as HttpURLConnection).apply { requestMethod = method; connectTimeout = 4000; readTimeout = 8000; setRequestProperty("x-padia", "1"); if (key.isNotEmpty()) setRequestProperty("Authorization", "Bearer $key")
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json"); outputStream.use { it.write(body.toString().toByteArray()) } } }
        val n = c.responseCode; Reply(n, (if (n < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()) } catch (e: Exception) { Reply(0, "") } finally { c?.disconnect() } }
/** These never leave the phone yet: ID and bank numbers, every photo, and (until the server knows them) all answers of the six steps ("p."). */
private val PRIVATE = setOf("four", "bacc", "ifsc", "bname", "ophone", "photo", "phone", "phone2", "code", "map", "org", "drawn", "formok", "awdok", "region", "avar", "adate", "mapskip", "saidplace", "saidacres")
fun open(a: Map<String, String>) = JSONObject(a.filter { (k, v) -> !k.startsWith("p.") && k !in PRIVATE && !v.endsWith(".jpg") } as Map<*, *>)

private val main = Handler(Looper.getMainLooper())
private fun MainActivity.web(work: () -> Reply, then: (Reply) -> Unit) { if (net.isShutdown) return; net.execute { val r = work(); main.post { if (!isDestroyed) then(r) } } }
/** Looks for news while a page that shows it is open. */
internal fun MainActivity.listen() { hearing = true; main.removeCallbacksAndMessages(null); beat() }
internal fun MainActivity.deaf() { hearing = false; main.removeCallbacksAndMessages(null) }
private fun MainActivity.beat() { if (!hearing) return; if (BuildConfig.TEAM) { if (store.me.isNotEmpty() && at in setOf(Screen.PROJECT, Screen.TEAM, Screen.FARMER, Screen.SENT)) syncTeam() } else if ("formok" in store.a) syncFarmer(); main.postDelayed({ beat() }, 4000) }
private fun MainActivity.show(changed: Boolean) { if (changed && sheet == null && (at == Screen.HOME || at == Screen.JOIN || at == Screen.REVIEW || at == Screen.PROJECT || at == Screen.TEAM || at == Screen.FARMER || at == Screen.SENT)) redraw() }

/* ---------- Padia Farmers ---------- */
internal fun MainActivity.syncFarmer() { if (talking) return; talking = true; val s = store; val who = s.key; val key = s.device; val a = s.a.toMap()
    if (s.demo > 0) { talking = false; return }   // a demo form is never sent
    if (!s.posted) { val o = a["org"]?.split(" "); val points = a["map"]?.let { shape(it) }; if (o == null || points == null) { talking = false; return }
        val b = JSONObject().put("code", a["code"]).put("phone", a["phone"]).put("lat", o[0].toDouble()).put("lon", o[1].toDouble()).put("drawn", "drawn" in a).put("answers", open(a)).put("points", JSONArray(points.map { JSONArray(listOf(it.first.toDouble(), it.second.toDouble())) }))
        return web({ ask("POST", "mine", key, b) }) { r -> talking = false; if (s.key != who) return@web   // another form was opened
             online = r.code != 0
            if (r.ok) { s.posted = true; syncFarmer() } else if (r.code == 409) { s.put("code", "PF ${(3000..9999).random()}") } else if (r.code == 400) { s.put("formok", null); s.put("map", null); s.put("org", null); go(Screen.HOME); talk(w("The shape of your field is not right. Please measure your field again.", "आपके खेत का नक्शा सही नहीं है। अपना खेत फिर से नापिए।"), "loop"); return@web }
            show(r.ok) } }
    val send = s.finished; val left = s.readings.filter { it.at !in s.sentAt }.toList(); val stop = s.stopping
    web({ if (stop.isNotEmpty()) ask("POST", "mine-stop", key, JSONObject().put("why", stop)) else if (send) ask("POST", "mine-done", key, JSONObject().put("answers", open(a)))
        ask("GET", "mine", key) }) { r -> talking = false; if (s.key != who) return@web; val was = s.update + s.status; val net0 = online; online = r.code != 0
        if (r.code == 401) { s.posted = false; return@web }; if (!r.ok) { if (net0 != online) show(true); return@web }
        val u = r.o.optJSONObject("update"); val state = u?.optString("state").orEmpty(); s.update = u?.toString().orEmpty(); if (state != "open") { s.finished = false; s.stopping = "" }
        if (u == null) s.steps = ""; val on = r.o.optBoolean("enrolled"); if (state == "open" && s.status == Status.SENT && !send) { s.step = 0 }
        s.status = if (on) Status.ENROLLED else if (state == "checking" || s.finished) Status.SENT else Status.REGISTERED
        if (on && left.isNotEmpty()) sendReadings(left)
        show(was != s.update + s.status || !net0) } }
private fun MainActivity.sendReadings(l: List<Reading>) { val key = store.device; val who = store.key; l.forEach { x -> web({ ask("POST", "mine-reading", key, JSONObject().put("cm", x.ruler - Rule.SOIL).put("at", x.at)) }) { r -> if (r.ok && store.key == who) store.sentAt = store.sentAt + x.at } } }
/** The tap on "Download". */
internal fun MainActivity.download(done: (Boolean) -> Unit) { val key = store.device; val who = store.key; web({ ask("POST", "mine-got", key, JSONObject()) }) { r -> if (store.key != who) return@web; online = r.code != 0; if (r.ok) { val l = r.o.getJSONArray("steps"); store.steps = (0 until l.length()).joinToString(",") { l.getString(it) }; store.step = 0 }; done(r.ok) } }

/* ---------- Padia Horizon ---------- */
internal fun MainActivity.syncTeam() { if (talking || demos.none { it.mail == store.me && it.role != "customer" }) return; talking = true; val s = store; val me = s.me; val t = s.token
    if (t.isEmpty()) return web({ ask("POST", "signin", "", JSONObject().put("email", me).put("password", "padia-example")) }) { r -> talking = false; val o = online; online = r.code != 0; if (r.ok && s.me == me) { s.token = r.o.getString("token"); syncTeam() } else show(o != online) }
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
