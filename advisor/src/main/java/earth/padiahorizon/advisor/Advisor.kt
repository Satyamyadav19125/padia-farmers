package earth.padiahorizon.advisor

import android.content.Context
import android.util.Base64
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.k2fsa.sherpa.onnx.*
import org.json.JSONObject
import kotlin.math.*

/** The advisor's engine: the same files that were tested on the PC. Slow only the first time. Never call it on the screen thread. */
object Brain {
    private var ready = false
    @Synchronized private fun py(c: Context) = run { if (!Python.isStarted()) Python.start(AndroidPlatform(c.applicationContext)); Python.getInstance().getModule("phone").also { if (!ready) { it.callAttr("start", c.filesDir.path); ready = true } } }
    fun warm(c: Context) { py(c) }
    fun call(c: Context, what: String, body: String): String = py(c).callAttr("call", what, body).toString()
    internal fun maybe(c: Context, t: String, sec: Double) = py(c).callAttr("maybe", t, sec).toBoolean()
    internal fun english(c: Context, t: String, e: String) = py(c).callAttr("english", t, e).toBoolean()
    internal fun speakable(c: Context, t: String, hi: Boolean) = org.json.JSONArray(py(c).callAttr("speakable", t, hi).toString()).let { a -> List(a.length()) { a.getJSONArray(it).run { getString(0) to getString(1) } } }
    internal fun tidy(c: Context, t: String): String = py(c).callAttr("tidy", t).toString()
}

/** A phone with little memory keeps only one voice open at a time: the one that listens, or the one that speaks. */
private fun small(c: Context) = android.app.ActivityManager.MemoryInfo().also { c.getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(it) }.totalMem < 5_000_000_000L

/** Offline voice: only writes down what was said. Hindi first; when the words may be English, the English one listens too and lang.py decides. */
object Ears {
    private val open = HashMap<String, OfflineRecognizer>()
    private fun one(c: Context, l: String) = open.getOrPut(l) { OfflineRecognizer(c.applicationContext.assets, OfflineRecognizerConfig().apply { featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80)
        modelConfig = OfflineModelConfig().apply { nemo = OfflineNemoEncDecCtcModelConfig("voice/$l/model.int8.onnx"); tokens = "voice/$l/tokens.txt"; numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4); debug = false } }) }
    @Synchronized fun warm(c: Context) { one(c, "hi") }
    /** The page sends a 16 kHz, 16-bit recording with a 44-byte head. */
    @Synchronized fun words(c: Context, body: String): String { if (small(c)) Mouth.close(); val b = Base64.decode(JSONObject(body).getString("sound"), Base64.DEFAULT); val a = FloatArray((b.size - 44).coerceAtLeast(0) / 2) { i -> ((b[45 + i * 2].toInt() shl 8) or (b[44 + i * 2].toInt() and 255)) / 32768f }
        if (a.size < 4800 || a.maxOf { abs(it) } < .004f) return ""
        fun go(l: String): String { val r = one(c, l); val s = r.createStream(); return try { s.acceptWaveform(a, 16000); r.decode(s); r.getResult(s).text.trim() } finally { s.release() } }
        val t = go("hi"); if (Brain.maybe(c, t, a.size / 16000.0)) { val e = go("en"); if (Brain.english(c, t, e)) return e }; return Brain.tidy(c, t) }
    /** When the phone needs its memory back. */
    @Synchronized fun close() { open.values.forEach { it.release() }; open.clear() }
}

/** Which state the field is in, found on the phone. "" = too near a border to be sure, so the advisor asks. "Other" = no local book yet. */
object Region {
    fun of(c: Context, lat: Double, lon: Double): String { val o = JSONObject(c.assets.open("region.json").bufferedReader().use { it.readText() }); val k = cos(Math.toRadians(lat)) * 111.32; var near = 1e9; var hit = "Other"
        for (n in o.keys()) { val rings = o.getJSONArray(n); for (q in 0 until rings.length()) { val r = rings.getJSONArray(q); val m = r.length() / 2; var inside = false
            for (i in 0 until m) { val j = (i + 1) % m; val x1 = r.getDouble(i * 2); val y1 = r.getDouble(i * 2 + 1); val x2 = r.getDouble(j * 2); val y2 = r.getDouble(j * 2 + 1)
                if ((y1 > lat) != (y2 > lat) && lon < (x2 - x1) * (lat - y1) / (y2 - y1) + x1) inside = !inside
                val ax = (x1 - lon) * k; val ay = (y1 - lat) * 110.57; val dx = (x2 - x1) * k; val dy = (y2 - y1) * 110.57; val l = dx * dx + dy * dy; val t = if (l == 0.0) 0.0 else (-(ax * dx + ay * dy) / l).coerceIn(0.0, 1.0); near = min(near, hypot(ax + t * dx, ay + t * dy)) }
            if (inside) hit = n } }
        return if (near < 3) "" else hit }
}

/** The app's own voice (number 1), Hindi and English, no internet. Numbers are turned into words first, because it misreads digits. */
object Mouth {
    private var tts: OfflineTts? = null; private val work = java.util.concurrent.Executors.newSingleThreadExecutor(); private val play = java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var turn = 0; @Volatile private var steps = 8
    private fun open(c: Context) = tts ?: OfflineTts(c.applicationContext.assets, OfflineTtsConfig().apply { val d = "voice/speak/"
        model = OfflineTtsModelConfig().apply { supertonic = OfflineTtsSupertonicModelConfig(d + "duration_predictor.int8.onnx", d + "text_encoder.int8.onnx", d + "vector_estimator.int8.onnx", d + "vocoder.int8.onnx", d + "tts.json", d + "unicode_indexer.bin", d + "voice.bin"); numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4) } }).also { tts = it }
    fun stop() { turn++ }
    /** at(text number, word number in that text) follows the voice. Called from other threads. fail: the voice could not be opened. */
    fun say(c: Context, texts: List<String>, hi: Boolean, at: (Int, Int) -> Unit, end: () -> Unit, fail: () -> Unit) { val me = ++turn
        work.execute { if (me != turn) return@execute
            try { if (small(c)) Ears.close(); val v = open(c)
                texts.forEachIndexed { n, text -> var before = 0
                    for ((raw, words) in Brain.speakable(c, text, hi)) { if (me != turn) return@execute
                        val t0 = System.nanoTime(); val a = v.generateWithConfig(words, GenerationConfig().apply { sid = 0; speed = .95f; numSteps = steps; extra = mapOf("lang" to if (hi) "hi" else "en") })
                        val took = (System.nanoTime() - t0) / 1e9; val long = a.samples.size.toDouble() / a.sampleRate; if (took > long * .8) steps = 5   // a slow phone: a little less polish, no waiting
                        android.util.Log.i("Advisor", "voice: %.1f s of speech made in %.1f s".format(long, took))
                        val w = raw.trim().split(Regex("\\s+")).size; val b = before; before += w; play.execute { if (me == turn) sound(a.samples, a.sampleRate, me) { at(n, b + (it * w).toInt().coerceAtMost(w - 1)) } } } }
                play.execute { if (me == turn) end() }
            } catch (x: Throwable) { android.util.Log.e("Advisor", "voice", x); if (me == turn) fail() } } }
    private fun sound(s: FloatArray, rate: Int, me: Int, on: (Float) -> Unit) { val gap = rate / 5; val p = ShortArray(s.size + gap) { i -> if (i < s.size) (s[i].coerceIn(-1f, 1f) * 32767).toInt().toShort() else 0 }
        val t = android.media.AudioTrack.Builder().setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(android.media.AudioFormat.Builder().setSampleRate(rate).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(android.media.AudioTrack.MODE_STATIC).setBufferSizeInBytes(p.size * 2).build()
        try { t.write(p, 0, p.size); t.play(); val until = System.nanoTime() + p.size * 1_000_000_000L / rate + 700_000_000L
            while (me == turn && t.playbackHeadPosition < p.size && System.nanoTime() < until) { on((t.playbackHeadPosition.toFloat() / s.size).coerceIn(0f, 1f)); Thread.sleep(60) } } finally { runCatching { t.pause() }; t.release() } }
    fun close() { stop(); if (tts != null) work.execute { tts?.release(); tts = null } }
}
