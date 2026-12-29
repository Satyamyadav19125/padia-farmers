package earth.padiahorizon.farmer

import android.content.Context
import kotlin.math.*

/* All villages of India, on the phone, so that places are found and chosen without internet. From the Local Government Directory of the Government of India, the same lists as in Padia Field.
   assets/villages/boxes.txt : state, district, and the box around it (west, south, width, height).
   assets/villages/<state>.txt : "#district" and its box, then one line for each block: name, villages, and where they lie (four letters for each village, two across and two up in the box).
   assets/villages/towns.txt : state, district, block, town, its middle, and how far it reaches in km. Towns, city areas and places that the directory does not have, or has without a position, come from GeoNames (geonames.org, CC BY 4.0). */
class Spot(val state: String, val district: String, val block: String = "", val village: String = "", val city: Boolean = false)
private const val AZ = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
class Block(val name: String, val villages: List<String>, val at: String)
private fun box(p: List<String>) = p.map { it.toDouble() }

/** Reads one district out of the file of its state. */
fun blocksIn(lines: Sequence<String>, district: String): Pair<List<Double>, List<Block>> { var b = emptyList<Double>(); val l = mutableListOf<Block>(); var on = false
    for (x in lines) { if (x.startsWith("#")) { if (on) break; val p = x.drop(1).split("\t"); on = p[0] == district; if (on && p.size == 5) b = box(p.drop(1)) } else if (on) x.split("\t").let { l += Block(it[0], it[1].split("|"), it.getOrElse(2) { "" }) } }
    return b to l }
/** Block, village and distance in km of the nearest village. */
fun nearest(box: List<Double>, blocks: List<Block>, lat: Double, lon: Double): Triple<String, String, Double>? { if (box.size < 4) return null; val (w, s, wide, high) = box; val k = 111.32 * cos(Math.toRadians(lat)); var best: Triple<String, String, Double>? = null
    fun part(a: String, i: Int) = (AZ.indexOf(a[i]) * 64 + AZ.indexOf(a[i + 1])) / 4095.0
    for (b in blocks) for (i in 0 until b.at.length / 4) { val km = hypot((w + part(b.at, i * 4) * wide - lon) * k, (s + part(b.at, i * 4 + 2) * high - lat) * 110.57); if (km < (best?.third ?: 9e9)) best = Triple(b.name, b.villages[i], km) }
    return best }

/** The town in which a position lies, with the distance to its middle in km, or null. */
fun cityAt(lat: Double, lon: Double, open: (String) -> Sequence<String>): Pair<Spot, Double>? { val k = 111.32 * cos(Math.toRadians(lat)); return open("towns").map { it.split("\t") }.filter { it.size == 7 }.map { p -> Triple(p, hypot((p[4].toDouble() - lat) * 110.57, (p[5].toDouble() - lon) * k), p[6].toDouble()) }.filter { it.second <= it.third }.minByOrNull { it.second / it.third }?.let { (p, km, _) -> Spot(p[0], p[1], p[2].ifEmpty { p[3] }, p[3], true) to km } }

/** The town of a position, then the villages around it, the nearest first, with the distance in km. Also those of the next block and the next district. */
fun around(lat: Double, lon: Double, n: Int = 6, open: (String) -> Sequence<String>): List<Pair<Spot, Double>> { val k = 111.32 * cos(Math.toRadians(lat)); fun part(a: String, i: Int) = (AZ.indexOf(a[i]) * 64 + AZ.indexOf(a[i + 1])) / 4095.0
    val l = mutableListOf<Pair<Spot, Double>>()
    open("boxes").map { it.split("\t") }.filter { it.size == 6 }.forEach { p -> val d = box(p.drop(2)); if (lon < d[0] - .1 || lon > d[0] + d[2] + .1 || lat < d[1] - .1 || lat > d[1] + d[3] + .1) return@forEach; val (b, blocks) = blocksIn(open(p[0]), p[1]); if (b.size < 4) return@forEach
        for (x in blocks) for (i in 0 until x.at.length / 4) { val km = hypot((b[0] + part(x.at, i * 4) * b[2] - lon) * k, (b[1] + part(x.at, i * 4 + 2) * b[3] - lat) * 110.57); if (km <= 10) l += Spot(p[0], p[1], x.name, x.villages[i]) to km } }
    val town = listOfNotNull(cityAt(lat, lon, open)); return (town + l.sortedBy { it.second }).distinctBy { it.first.district + "|" + it.first.village }.take(n + town.size) }

/** State, district, block and village of a position. Far from every village (a big city): only the state and the district. open: reads a file of the lists. */
fun spotAt(lat: Double, lon: Double, open: (String) -> Sequence<String>): Spot? { val all = open("boxes").map { it.split("\t") }.filter { it.size == 6 }.map { Triple(it[0], it[1], box(it.drop(2))) }.toList()
    fun inside(b: List<Double>, room: Double) = lon in b[0] - room..b[0] + b[2] + room && lat in b[1] - room..b[1] + b[3] + room
    val found = all.filter { inside(it.third, .05) }.mapNotNull { (s, d, _) -> val (b, l) = blocksIn(open(s), d); nearest(b, l, lat, lon)?.let { Spot(s, d, it.first, it.second) to it.third } }.minByOrNull { it.second }
    if (found == null || found.second > .5) cityAt(lat, lon, open)?.let { return it.first }
    if (found != null && found.second <= 5) return found.first
    return all.filter { inside(it.third, 0.0) }.minByOrNull { it.third[2] * it.third[3] }?.let { Spot(it.first, it.second) }
        ?: all.filter { inside(it.third, .3) }.mapNotNull { (s, d, _) -> val (b, l) = blocksIn(open(s), d); nearest(b, l, lat, lon)?.let { Spot(s, d) to it.third } }.minByOrNull { it.second }?.takeIf { it.second < 40 }?.first }

fun Context.villageFile(name: String): Sequence<String> = runCatching { assets.open("villages/$name.txt").bufferedReader().use { it.readLines() } }.getOrDefault(emptyList()).asSequence()
private var kept: Pair<String, List<Block>>? = null
/** The blocks of one district. The last one stays in memory. */
fun Context.blocks(state: String, district: String): List<Block> { val k = "$state|$district"; kept?.let { if (it.first == k) return it.second }; return blocksIn(villageFile(state), district).second.also { kept = k to it } }
