package earth.padiahorizon.farmer

import android.content.Context

/** The languages of the app: code, the name in the language itself, and what stands on the small button. */
val LANGS = listOf("hi" to "हिन्दी", "en" to "English", "pa" to "ਪੰਜਾਬੀ", "bn" to "বাংলা", "or" to "ଓଡ଼ିଆ", "te" to "తెలుగు", "ta" to "தமிழ்", "mr" to "मराठी", "gu" to "ગુજરાતી", "kn" to "ಕನ್ನಡ", "ml" to "മലയാളം", "as" to "অসমীয়া", "ur" to "اردو")
/** The language on the screen. */
var lang = "en"; private set
private var words = mapOf<String, String>()
var hindi: Boolean get() = lang == "hi"; set(v) { lang = if (v) "hi" else "en"; words = emptyMap() }

/** English and Hindi stand in the code. The other languages come from assets/lang (kept in the folder "languages" of the project, not in the app yet): line 12 of pa.txt is line 12 of en.txt in Punjabi. */
fun speakIn(code: String, read: (String) -> List<String>) { words = if (code == "hi" || code == "en") emptyMap() else read("en").zip(read(code)).toMap(); lang = code }
fun Context.speakIn(code: String) = speakIn(code) { f -> assets.open("lang/$f.txt").bufferedReader().useLines { l -> l.filter { it.isNotBlank() }.toList() } }

fun w(en: String, hi: String) = when (lang) { "hi" -> hi; "en" -> en; else -> words[en] ?: en }
/** The same with something put in: {0}, {1}. */
fun say(en: String, hi: String, vararg of: Any): String { var s = w(en, hi); of.forEachIndexed { i, x -> s = s.replace("{$i}", if (x is O) x.text else if (x is When) x.text else "$x") }; return s }
