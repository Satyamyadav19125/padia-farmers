package earth.padiahorizon.farmer

import android.content.*
import org.json.JSONArray
import org.json.JSONObject

/** Where a farmer stands. */
object Status { const val NEW = 0; const val REGISTERED = 1; const val SENT = 2; const val ENROLLED = 3 }

/** Everything is kept on the phone first. Net.kt sends what the server needs.
 *  Padia Farmers keeps every farmer under the mobile number (key = "" before the registration). Padia keeps many, one key per farmer code. */
class Store(c: Context) {
    private val p = c.getSharedPreferences("padia", Context.MODE_PRIVATE)
    var key = ""; private set
    var status: Int get() = p.getInt(key + "status", 0); set(v) { p.edit().putInt(key + "status", v).commit() }
    var step: Int get() = p.getInt(key + "step", 0); set(v) { p.edit().putInt(key + "step", v).commit() }
    var stop: String get() = p.getString(key + "stop", "")!!; set(v) { p.edit().putString(key + "stop", v).commit() }
    var hi: Boolean get() = p.getBoolean("hi", !BuildConfig.TEAM); set(v) { p.edit().putBoolean("hi", v).commit() }
    private fun s(k: String) = p.getString(key + k, "")!!; private fun s(k: String, v: String) { p.edit().putString(key + k, v).commit() }
    private fun b(k: String) = p.getBoolean(key + k, false); private fun b(k: String, v: Boolean) { p.edit().putBoolean(key + k, v).commit() }
    /** The secret key of this farmer on this phone. The server knows the farmer by it. */
    val device: String get() = p.getString(key + "device", null) ?: ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }.also { p.edit().putString(key + "device", it).commit() }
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
    /** The demo forms of version 0.17 are now farmers like all others. */
    init { p.all.keys.filter { Regex("demo\\d+a").matches(it) }.forEach { k -> val o = map(p.getString(k, "{}")!!); if ("p.demo" in o) p.edit().putString(k, JSONObject(o.filter { (id, v) -> id != "p.demo" && !(id == "p.farm_id" && v.startsWith("DEMO_")) }).toString()).commit() }; load() }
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
    /* The enrolled farmers: every form filled on this phone, each under the mobile number of its farmer, the newest first. The demo forms of version 0.17 ("demo1" to "demo10") are among them.
       "" is a farmer who has not registered yet. now: the form that is open. */
    val demo: Int get() = if (key.startsWith("demo")) key.drop(4).toIntOrNull() ?: 0 else 0
    val now: String get() = p.getString("now", "")!!
    private var order: List<String> get() = p.getString("order", "")!!.split(",").filter { it.isNotEmpty() }; set(v) { p.edit().putString("order", v.joinToString(",")).commit() }
    private fun of(k: String) = p.all.filterKeys { Regex("$k\\D.*").matches(it) }
    fun forms(): List<String> { val l = order; return p.all.keys.mapNotNull { FORMS.matchEntire(it)?.groupValues?.get(1) }.sorted().filter { it == key || !untouched(peek(it)) }.sortedBy { k -> l.indexOf(k).let { if (it < 0) l.size else it } } }
    /** The answers of a form that is not open. */
    fun peek(k: String) = map(p.getString(k + "a", "{}")!!)
    fun known(k: String) = p.contains(k + "a")
    fun open(k: String) { p.edit().putString("now", k).commit(); use(k) }
    /** The answers given so far move to this mobile number. */
    fun move(k: String) { val had = a.toMap(); val was = key; val e = p.edit(); if (was == "") e.remove("a") else of(was).keys.forEach { e.remove(it) }; e.commit(); order = listOf(k) + order.filter { it != k && it != was }; open(k); putAll(had) }
    /** Removes a form and gives back all that was saved, so that "Bring it back" can bring it back, or its photos can be deleted. */
    fun drop(k: String): Map<String, Any?> { val had = of(k); val e = p.edit(); had.keys.forEach { e.remove(it) }; e.commit(); if (k == key) open(""); return had }
    fun bring(had: Map<String, Any?>) { val e = p.edit(); had.forEach { (k, v) -> when (v) { is String -> e.putString(k, v); is Int -> e.putInt(k, v); is Boolean -> e.putBoolean(k, v) } }; e.commit() }
    /** The start of the demo app: no form is open. All filled forms stay; a Demo Farmer without one answer goes. Gives back what stays, so that its photos stay too. */
    fun forget(): String { val empty = p.all.keys.mapNotNull { FORMS.matchEntire(it)?.groupValues?.get(1) }.filter { untouched(peek(it)) }; val stay = p.all.filterKeys { k -> Regex("(demo\\d+|\\d{10})\\D.*|now|order|hi|lang").matches(k) && empty.none { Regex("$it\\D.*").matches(k) } }; val e = p.edit(); p.all.keys.filter { it !in stay }.forEach { e.remove(it) }; e.commit(); open(""); return stay.values.joinToString(" ") }
    fun startAgain() { val h = hi; p.edit().clear().commit(); hi = h; use("") }
    fun add(r: Reading): Boolean { readings.add(0, r); return save() }
    private fun save() = p.edit().putString(key + "readings", JSONArray(readings.map { r -> JSONObject().put("ruler", r.ruler).put("at", r.at).put("photo", r.photo).putOpt("lat", r.lat).putOpt("lon", r.lon).putOpt("acc", r.accuracy?.toDouble()).putOpt("app", r.app) }).toString()).commit()
}
private val FORMS = Regex("(\\d{10}|demo\\d+)a")
/** The Demo Farmer that the demo app registers by itself, before the first answer. */
fun untouched(a: Map<String, String>) = a["name"] == "Demo Farmer" && a["phone"].orEmpty().startsWith("55") && a.keys.all { it in setOf("phone", "name", "code", "p.phone", "p.name", "p.fixed", "p.base_year") }
fun map(s: String): Map<String, String> = JSONObject(s).let { o -> o.keys().asSequence().associateWith { o.getString(it) } }
