package earth.padiahorizon.farmer

import android.content.*
import org.json.JSONArray
import org.json.JSONObject

/** Where a farmer stands. */
object Status { const val NEW = 0; const val REGISTERED = 1; const val SENT = 2; const val ENROLLED = 3 }

/** Everything is kept on the phone first. Net.kt sends what the server needs.
 *  Padia Farmers has one key per farmer: the mobile number ("" until it is known). Padia has one key per farmer code. */
class Store(c: Context) {
    private val p = c.getSharedPreferences("padia", Context.MODE_PRIVATE)
    var key = ""; private set
    var status: Int get() = p.getInt(key + "status", 0); set(v) { p.edit().putInt(key + "status", v).commit() }
    var step: Int get() = p.getInt(key + "step", 0); set(v) { p.edit().putInt(key + "step", v).commit() }
    var stop: String get() = p.getString(key + "stop", "")!!; set(v) { p.edit().putString(key + "stop", v).commit() }
    var hi: Boolean get() = p.getBoolean("hi", !BuildConfig.TEAM); set(v) { p.edit().putBoolean("hi", v).commit() }
    /** Padia Farmers: the chosen language ("" = not chosen yet), and the mobile number of the farmer who uses the app now. */
    var lang: String get() = p.getString("lang", "")!!; set(v) { p.edit().putString("lang", v).commit() }
    private var now: String get() = p.getString("now", "")!!; set(v) { p.edit().putString("now", v).commit() }
    fun known(phone: String) = p.contains(phone + "a")
    fun enter(phone: String) { if (key.isEmpty()) p.edit().remove("a").commit(); now = phone; use(phone) }
    /** The answers given so far move to this number. */
    fun move(phone: String) { val had = a.toMap(); p.edit().remove(key + "a").commit(); now = phone; use(phone); putAll(had) }
    fun leave() { now = ""; use("") }
    /* Padia Farmers, demo forms: up to 10, each with its own answers under "demo1" to "demo10". The farmer who used the app before is remembered. */
    val demo: Int get() = if (key.startsWith("demo")) key.drop(4).toIntOrNull() ?: 0 else 0
    fun demos() = (1..10).filter { p.contains("demo${it}a") }
    /** The answers of a demo form that is not open. */
    fun peek(n: Int) = map(p.getString("demo${n}a", "{}")!!)
    fun openDemo(n: Int) { if (demo == 0) p.edit().putString("real", key).commit(); now = "demo$n"; use(now); if ("p.demo" !in a) putAll(mapOf("p.demo" to "1", "p.farm_id" to "DEMO_FARM_%02d".format(java.util.Locale.ENGLISH, n))) }
    fun closeDemo() { if (demo == 0) return; val real = p.getString("real", "")!!; p.edit().remove("real").commit(); now = real; use(real) }
    /** Removes a demo form and gives its answers back, so that its photos can be deleted. */
    fun dropDemo(n: Int): Map<String, String> { val had = peek(n); if (demo == n) closeDemo(); p.edit().remove("demo${n}a").commit(); return had }
    private fun s(k: String) = p.getString(key + k, "")!!; private fun s(k: String, v: String) { p.edit().putString(key + k, v).commit() }
    private fun b(k: String) = p.getBoolean(key + k, false); private fun b(k: String, v: Boolean) { p.edit().putBoolean(key + k, v).commit() }
    /** This phone's secret key. The server knows the farmer by it. */
    val device: String get() = p.getString("device", null) ?: ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }.also { p.edit().putString("device", it).commit() }
    /** posted: the pre-enrollment is on the server. update: what the server says. steps: the questions the update brought. finished and stopping: waiting to be sent. */
    var posted: Boolean get() = b("posted"); set(v) = b("posted", v)
    var finished: Boolean get() = b("finished"); set(v) = b("finished", v)
    var stopping: String get() = s("stopping"); set(v) = s("stopping", v)
    var update: String get() = s("update"); set(v) = s("update", v)
    var steps: String get() = s("steps"); set(v) = s("steps", v)
    var sentAt: Set<Long> get() = s("sent").split(",").mapNotNull { it.toLongOrNull() }.toSet(); set(v) = s("sent", v.joinToString(","))
    /** Padia Horizon: the login on the server, the farmers sent to it, and for each farmer the job, the project, who enrolls and if it is downloaded. */
    var token: String get() = p.getString("token", "")!!; set(v) { p.edit().putString("token", v).commit() }
    var shown: String get() = p.getString("shown", "")!!; set(v) { p.edit().putString("shown", v).commit() }
    var jobs: List<String> get() = p.getString("jobs", "")!!.split("|").filter { it.isNotEmpty() }; set(v) { p.edit().putString("jobs", v.joinToString("|")).commit() }
    var jobId: Int get() = p.getInt(key + "job", 0); set(v) { p.edit().putInt(key + "job", v).commit() }
    var project: String get() = s("project"); set(v) = s("project", v)
    var alone: Boolean get() = b("alone"); set(v) = b("alone", v)
    var got: Boolean get() = b("got"); set(v) = b("got", v)
    var role: String get() = p.getString("role", "")!!; set(v) { p.edit().putString("role", v).commit() }
    /** Padia only: who is signed in, the last email used, and the accounts on this phone. */
    var me: String get() = p.getString("me", "")!!; set(v) { p.edit().putString("me", v).commit() }
    var last: String get() = p.getString("last", "")!!; set(v) { p.edit().putString("last", v).commit() }
    fun user(mail: String): JSONObject? = p.getString("user $mail", null)?.let { JSONObject(it) }
    fun mails() = p.all.keys.filter { it.startsWith("user ") }.map { it.drop(5) }.sorted()
    fun users(mail: String, o: JSONObject) { p.edit().putString("user $mail", o.toString()).commit() }
    fun keep(mail: String, name: String, password: String, role: String = "") { val salt = Account.salt(); users(mail, JSONObject().put("name", name).put("salt", salt).put("kept", Account.scramble(password, salt)).put("role", role)) }
    val a = sortedMapOf<String, String>(); val readings = mutableListOf<Reading>()
    init { if (!BuildConfig.TEAM) key = now; load() }
    fun use(k: String) { key = k; load() }
    fun load() {
        a.clear(); readings.clear(); a.putAll(map(p.getString(key + "a", "{}")!!))
        val s = p.getString(key + "readings", null)
        if (s != null) JSONArray(s).let { l -> for (i in 0 until l.length()) l.getJSONObject(i).run { readings += Reading(getInt("ruler"), getLong("at"), optString("photo"), num("lat"), num("lon"), num("acc")?.toFloat(), num("app")?.toInt()) } }
    }
    private fun JSONObject.num(k: String) = if (has(k)) getDouble(k) else null
    fun json() = JSONObject(a as Map<*, *>).toString()
    fun put(k: String, v: String?) { if (v.isNullOrBlank()) a.remove(k) else a[k] = v; p.edit().putString(key + "a", json()).apply() }
    fun putAll(m: Map<String, String>) { a.putAll(m); p.edit().putString(key + "a", json()).commit() }
    fun startAgain() { val h = hi; p.edit().clear().commit(); hi = h; use("") }
    fun add(r: Reading): Boolean { readings.add(0, r); return save() }
    private fun save() = p.edit().putString(key + "readings", JSONArray(readings.map { r -> JSONObject().put("ruler", r.ruler).put("at", r.at).put("photo", r.photo).putOpt("lat", r.lat).putOpt("lon", r.lon).putOpt("acc", r.accuracy?.toDouble()).putOpt("app", r.app) }).toString()).commit()
}
fun map(s: String): Map<String, String> = JSONObject(s).let { o -> o.keys().asSequence().associateWith { o.getString(it) } }
