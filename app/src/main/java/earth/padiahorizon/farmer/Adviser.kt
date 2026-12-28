package earth.padiahorizon.farmer

import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.speech.RecognizerIntent
import android.text.InputType
import android.view.*
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT as WRAP
import android.view.inputmethod.EditorInfo
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/* The answers of the adviser that are stored in the app: 20 questions on paddy and AWD in every language (assets/adviser/<language>.txt: a question, then its answer).
   words.txt has for every question the words with which farmers ask it, in all languages, also Hindi in English letters. The same search stands in web/adviser.js. */
class Topic(val q: String, val a: String, val keys: List<String>)
/** Letters without marks that people write differently: capital letters, dots below, signs. */
fun plain(t: String) = " " + Normalizer.normalize(t, Normalizer.Form.NFD).lowercase(Locale.ROOT).replace(Regex("[\u0300-\u036f\u093c\u09bc\u0a3c\u0abc\u0b3c\u200b-\u200d]"), "").replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), " ").trim() + " "
private fun stems(t: String) = plain(t).split(" ").filter { it.length > 1 }.map { it.take(5) }.toSet()
/** lines: the file of the language. words: the file words.txt. */
fun topics(lines: List<String>, words: List<String>) = words.mapIndexed { i, x -> Topic(lines[2 * i], lines[2 * i + 1], x.split(",").map { plain(it).trimEnd() }.filter { it.isNotBlank() }) }
/** The question that fits best, or null. A word that stands in few questions counts more than a word that stands in many. */
fun findTopic(text: String, all: List<Topic>): Topic? { if (all.isEmpty()) return null; val t = plain(text); val mine = stems(text); val qs = all.map { stems(it.q) }; val ans = all.map { stems(it.a) }; fun rare(l: List<Set<String>>, s: String) = 1.0 / l.count { s in it }
    val points = all.mapIndexed { i, x -> x.keys.sumOf { k -> if (k in t) (if (" " in k.trim()) 2.5 else 1.5) else 0.0 } + mine.sumOf { s -> (if (s in qs[i]) rare(qs, s) else 0.0) + if (s in ans[i]) rare(ans, s) * .25 else 0.0 } }
    val best = points.indices.maxByOrNull { points[it] }!!; return if (points[best] >= .9) all[best] else null }
/** Long numbers and email addresses are taken out before a question goes over the internet. */
fun cleanQuestion(t: String) = t.replace(Regex("\\S+@\\S+"), "").replace(Regex("\\+?\\d(?:[\\s-]?\\d){7,}"), "").trim().take(500)

/* ---------- the page ---------- */
internal class Talk(val q: String, var a: String = "", var ai: Boolean = false, var ok: Boolean = false)
internal val chat = mutableListOf<Talk>(); private var known = emptyList<Topic>(); private var knownIn = ""; private var thinking = false; private var asking = ""
private fun MainActivity.lines(f: String) = assets.open("adviser/$f.txt").bufferedReader().useLines { l -> l.filter { it.isNotBlank() }.toList() }
internal fun MainActivity.adviserPage(p: LinearLayout) { if (knownIn != lang) { known = topics(lines(lang), lines("words")); knownIn = lang }
    farmBar(p, w("Adviser", "सलाहकार")); p.addView(LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(ImageView(context).apply { setImageResource(R.drawable.pipe) }, LinearLayout.LayoutParams(dp(44), dp(56)).apply { marginEnd = dp(12) }); addView(TextView(context).apply { style(w("Ask me about paddy and AWD, in your own language.", "धान और AWD के बारे में अपनी भाषा में पूछिए।"), 17f, true) }, LinearLayout.LayoutParams(0, WRAP, 1f)) }, wide(8))
    chat.forEach { x -> p.box(mint) { tag = x; words(x.q, 16f, true) }; if (x.a.isEmpty()) p.words("…", 24f, true) else p.box(pale) { words(x.a, 16.5f); if (x.ai) words(w("This answer comes from an AI. It can make mistakes.", "यह जवाब AI का है। इसमें गलती हो सकती है।"), 13f); line(this, w("Listen", "सुनिए"), "speak") { speak(x.a, true, null) } } }
    val e = p.field(w("Write your question", "अपना सवाल लिखिए"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 300, asking) { asking = it }; e.imeOptions = EditorInfo.IME_ACTION_SEND; e.setOnEditorActionListener { _, _, _ -> ask(asking, false); true }
    line(p, w("Speak", "बोलिए"), "mic") { hear() }; glow(p, w("Ask", "पूछिए"), "send") { ask(asking, false) }
    if (BuildConfig.ADVISER.isNotEmpty()) p.words(w("Your question goes over the internet to an AI. Do not write your name, phone number, Aadhaar number or bank account.", "आपका सवाल इंटरनेट से एक AI को जाता है। अपना नाम, फ़ोन नंबर, आधार नंबर या बैंक खाता मत लिखिए।"), 13f)
    p.space(10); p.head(w("Questions that farmers ask", "किसान ये सवाल पूछते हैं")); known.forEach { x -> option(p, x.q, false, false) { chat += Talk(x.q, x.a, ok = true); go(Screen.ADVISER); toQuestion() } } }
/** The page moves to the last question, so that its answer can be read. */
private fun MainActivity.toQuestion() { val s = root.getChildAt(0) as? ScrollView ?: return; val v = chat.lastOrNull()?.let { s.findViewWithTag<View>(it) } ?: return; s.post { if (v.isAttachedToWindow) { val r = Rect(); s.offsetDescendantRectToMyCoords(v, r); s.scrollTo(0, r.top - dp(8)) } } }
/** First the AI, if the app knows its address and there is internet. Otherwise the stored answer that fits best. */
internal fun MainActivity.ask(text: String, spoken: Boolean) { val t = text.trim(); if (t.isEmpty() || thinking) return; hush(); asking = ""; val mine = Talk(t); val before = chat.filter { it.ok }.takeLast(3); chat += mine
    fun answer(ai: String) { mine.ai = ai.isNotEmpty(); mine.a = ai.ifEmpty { findTopic(t, known)?.a.orEmpty() }; mine.ok = mine.a.isNotEmpty(); if (!mine.ok) mine.a = w("I did not understand the question. Ask it in other words, or choose one below.", "सवाल समझ नहीं आया। दूसरे शब्दों में पूछिए, या नीचे से एक सवाल चुनिए।"); thinking = false
        if (at == Screen.ADVISER && mine in chat && !isDestroyed) { go(Screen.ADVISER); toQuestion(); if (spoken) speak(mine.a, true, null) } }
    if (BuildConfig.ADVISER.isEmpty()) return answer(""); thinking = true; go(Screen.ADVISER); toQuestion(); val code = lang
    Thread { val got = askAi(t, code, before); runOnUiThread { answer(got) } }.start() }
/** The question goes to api/adviser.mjs of the website. No name, number or answer of the farmer is sent. */
private fun askAi(t: String, code: String, before: List<Talk>): String { var c: HttpURLConnection? = null
    return try { c = (URL(BuildConfig.ADVISER).openConnection() as HttpURLConnection).apply { requestMethod = "POST"; connectTimeout = 6000; readTimeout = 40000; doOutput = true; setRequestProperty("Content-Type", "application/json") }
        val o = JSONObject().put("question", cleanQuestion(t)).put("lang", code).put("before", JSONArray(before.map { JSONObject().put("q", cleanQuestion(it.q)).put("a", it.a) })); c.outputStream.use { it.write(o.toString().toByteArray()) }
        if (c.responseCode == 200) JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("answer") else "" } catch (e: Exception) { "" } finally { c?.disconnect() } }
/** The phone listens in the chosen language. This is a part of the phone; not every phone has it. */
private fun MainActivity.hear() { hush(); val code = if (lang == "pa") "pa-Guru-IN" else "$lang-IN"
    try { ears.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, code).putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, code).putExtra(RecognizerIntent.EXTRA_PROMPT, w("Listening. Please speak now.", "सुन रहे हैं। अब बोलिए।"))) }
    catch (e: Exception) { talk(w("Listening does not work here. Write your question, or use the microphone of your keyboard.", "यहाँ बोलकर पूछना नहीं चलता। सवाल लिखिए, या अपने कीबोर्ड का माइक इस्तेमाल कीजिए।"), "mic") } }
internal fun MainActivity.heardQuestion(text: String, code: Int) { if (text.isNotBlank()) { if (at != Screen.ADVISER) go(Screen.ADVISER); ask(text, true) } else when (code) { android.app.Activity.RESULT_CANCELED -> {}; RecognizerIntent.RESULT_AUDIO_ERROR -> talk(w("The microphone is not allowed. Allow it in the settings.", "माइक की इजाज़त नहीं है। सेटिंग में इजाज़त दीजिए।"), "mic")
    RecognizerIntent.RESULT_CLIENT_ERROR, RecognizerIntent.RESULT_SERVER_ERROR, RecognizerIntent.RESULT_NETWORK_ERROR -> talk(w("Listening does not work here. Write your question, or use the microphone of your keyboard.", "यहाँ बोलकर पूछना नहीं चलता। सवाल लिखिए, या अपने कीबोर्ड का माइक इस्तेमाल कीजिए।"), "mic"); else -> brief(w("I did not hear anything. Please try again.", "कुछ सुनाई नहीं दिया। कृपया फिर कोशिश कीजिए।")) } }
