package earth.padiahorizon.farmer

import kotlin.math.abs

/** Hindi first, English with one tap. */
var hindi = false
fun w(en: String, hi: String) = if (hindi) hi else en

/** Example rules. The real ones come from the developer's rulebook and the farmer's contract. */
object Rule {
    const val SOIL = 15      // the ruler stands on the bottom of the pipe, so the soil is at 15 cm
    const val TOP = 30
    const val DRY = 5        // ruler says 5 = 10 cm below the soil: time to give water again
    const val DRY_BY = 10    // days from a flooded reading to the dry-down reading
    const val FLOOD_BY = 2   // days from the dry-down reading to the flooded reading
}

const val DAY = 86_400_000L

data class Reading(val ruler: Int, val at: Long, val photo: String = "", val lat: Double? = null, val lon: Double? = null, val accuracy: Float? = null, val app: Int? = null)
data class Due(val dry: Boolean, val since: Int?, val left: Int?)
data class Advice(val head: String, val next: String, val good: Boolean)

/** After a flooded reading comes the dry-down. After the dry-down comes water. */
fun due(readings: List<Reading>, now: Long): Due {
    val last = readings.filter { it.ruler > Rule.SOIL || it.ruler <= Rule.DRY }.maxByOrNull { it.at } ?: return Due(false, null, null)
    val dry = last.ruler > Rule.SOIL
    val since = ((now - last.at) / DAY).toInt()
    return Due(dry, since, (if (dry) Rule.DRY_BY else Rule.FLOOD_BY) - since)
}

fun level(ruler: Int): String {
    val l = ruler - Rule.SOIL
    return when { ruler <= 0 -> w("No water: 15 cm or more below soil", "पानी नहीं: मिट्टी से 15 सेमी या ज़्यादा नीचे"); l == 0 -> w("Level with the soil", "मिट्टी के बराबर"); else -> w("${abs(l)} cm ${if (l > 0) "above" else "below"} soil", "मिट्टी से ${abs(l)} सेमी ${if (l > 0) "ऊपर" else "नीचे"}") }
}

fun advice(ruler: Int, due: Due): Advice = when {
    ruler <= 0 -> Advice(w("The field is too dry.", "खेत बहुत सूख गया है।"), w("Save this reading. Then give water today.", "नाप जमा कीजिए। फिर आज ही पानी दीजिए।"), false)
    ruler <= Rule.DRY -> Advice(w("The field is dry enough.", "खेत सही सूख गया है।"), w("Save this reading. Then give water.", "नाप जमा कीजिए। फिर पानी दीजिए।"), true)
    ruler > Rule.SOIL + 5 -> Advice(w("Too much water.", "पानी ज़्यादा है।"), w("Stop the water. It must not stand more than 5 cm above the soil.", "पानी बंद कीजिए। पानी मिट्टी से 5 सेमी से ऊपर नहीं जाना चाहिए।"), false)
    ruler > Rule.SOIL && due.dry -> Advice(w("The field is still flooded.", "खेत में अभी पानी है।"), w("Don’t give water. Check again in 3 days.", "पानी मत दीजिए। 3 दिन बाद फिर देखिए।"), false)
    ruler > Rule.SOIL -> Advice(w("The field is flooded.", "खेत में पानी भरा है।"), w("Save this reading. The next one is the dry-down.", "नाप जमा कीजिए। अगली नाप सूखने पर होगी।"), true)
    due.dry -> Advice(w("Not dry enough yet. ${ruler - Rule.DRY} cm more to go.", "अभी ${ruler - Rule.DRY} सेमी और सूखना है।"), w("Don’t give water. Check again in 2 days.", "पानी मत दीजिए। 2 दिन बाद फिर देखिए।"), false)
    else -> Advice(w("Not flooded yet.", "पानी अभी पूरा नहीं भरा।"), w("Give water until it stands above the soil, then measure again.", "मिट्टी के ऊपर तक पानी भरिए, फिर नापिए।"), false)
}

/** The live number is shown only when two pictures in a row agree. */
class Steady { private var last: Float? = null
    fun next(cm: Float?): Int? { val l = last; last = cm; return if (cm != null && l != null && abs(cm - l) <= .6f) whole(cm) else null } }
fun whole(cm: Float) = Math.round(cm).coerceIn(0, Rule.TOP)
fun away(ruler: Int, due: Due) = if (due.dry && ruler in Rule.DRY + 1..Rule.SOIL) w("${ruler - Rule.DRY} cm more to dry", "${ruler - Rule.DRY} सेमी और सूखना है") else level(ruler)

fun days(n: Int) = w(if (n == 1) "1 day" else "$n days", "$n दिन")
fun Due.title() = if (dry) w("Dry-down reading is next", "अब सूखने पर नापिए") else w("Flooded reading is next", "अब पानी भरकर नापिए")
fun Due.time() = when { left == null -> w("Send your first reading", "पहली नाप भेजिए"); left < 0 -> w("Late by ${days(-left)}", "${days(-left)} की देरी"); left == 0 -> w("Send it today", "आज ही भेजिए"); else -> w("Send it within ${days(left)}", "${days(left)} के अंदर भेजिए") }


/** Can a person have walked this far in this time? GPS sometimes jumps, or starts with an old place. 10 metres of error are allowed. */
fun walkable(metres: Float, seconds: Float) = metres <= 10 + 8 * maxOf(seconds, 1f)
