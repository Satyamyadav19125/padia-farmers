package earth.padiahorizon.farmer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

/** The pipe in the soil, in the same line style as the icons. level = what the ruler says. */
class PipeView(c: Context, private val level: Int, private val ripe: Boolean) : View(c) {
    private val d = resources.displayMetrics.density
    private val line = Paint(1).apply { color = 0xff17231d.toInt(); style = Paint.Style.STROKE; strokeWidth = 2.4f * d; strokeCap = Paint.Cap.ROUND }
    private val num = Paint(1).apply { color = 0xff17231d.toInt(); textSize = 15 * d; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun fill(c: Int) = Paint(1).apply { color = c }
    override fun onDraw(c: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val cm = h / 36; val foot = h - 3 * cm; fun y(n: Int) = foot - n * cm
        val x = w / 2; val r = 44 * d
        val soil = Path().apply { addRoundRect(0f, y(Rule.SOIL), w, h, floatArrayOf(0f, 0f, 0f, 0f, 16 * d, 16 * d, 16 * d, 16 * d), Path.Direction.CW) }
        val blue = fill(0xff3f93bd.toInt()); c.drawPath(soil, fill(0xffecd9b8.toInt())); if (level > Rule.SOIL) c.drawRect(0f, y(level), w, y(Rule.SOIL), blue)
        for (k in listOf(.08f, .2f, .8f, .92f)) { val px = w * k; val b = y(Rule.SOIL); c.drawLine(px, b, px, b - 11 * cm, line); c.drawLine(px, b - 3 * cm, px - 9 * d, b - 8 * cm, line); c.drawLine(px, b - 3 * cm, px + 9 * d, b - 8 * cm, line); if (ripe) for (i in 0..3) c.drawCircle(px + (i % 2 * 8 - 4) * d, b - (9 + i) * cm, 3.6f * d, fill(0xfff0b557.toInt())) }
        c.drawLine(0f, y(Rule.SOIL), w, y(Rule.SOIL), line); val pipe = RectF(x - r, y(30), x + r, foot); c.drawRoundRect(pipe, 6 * d, 6 * d, fill(Color.WHITE)); c.drawRect(x - r, y(level), x + r, foot, blue); c.drawRoundRect(pipe, 6 * d, 6 * d, line)
        c.drawRect(x - 15 * d, y(31), x + 15 * d, foot, fill(Color.WHITE)); c.drawRect(x - 15 * d, y(31), x + 15 * d, foot, line)
        for (n in 1..30) c.drawLine(x - 15 * d, y(n), x - (if (n % 5 == 0) 5 else 10) * d, y(n), line); for (n in 5..25 step 5) c.drawText("$n", x - 2 * d, y(n) + 5 * d, num)
        c.drawRect(x - 15 * d, y(level), x + 15 * d, foot, Paint(1).apply { color = 0x553f93bd }); c.drawLine(x - r, y(level), x + r, y(level), Paint(1).apply { color = 0xfff0b557.toInt(); strokeWidth = 4 * d }) }
}

/** The field: walked with GPS (points in metres) or drawn with a finger. */
class FieldView(c: Context) : View(c) {
    val points = mutableListOf<Pair<Float, Float>>(); var closed = false; var touch: (() -> Unit)? = null
    private val d = resources.displayMetrics.density; private val wide = 200f   // drawing: the picture is 200 metres wide
    private val line = Paint(1).apply { color = 0xff17231d.toInt(); style = Paint.Style.STROKE; strokeWidth = 3 * d; strokeJoin = Paint.Join.ROUND }
    private fun fill(c: Int) = Paint(1).apply { color = c }
    private var k = 1f; private var ox = 0f; private var oy = 0f
    override fun onDraw(c: Canvas) { val w = width.toFloat(); val h = height.toFloat(); c.drawColor(0xffdcecf3.toInt())
        if (touch != null) { k = w / wide; ox = 0f; oy = 0f; c.drawRect(0f, 0f, w, h, fill(0xffcfe8d8.toInt())); }
        else if (points.isNotEmpty()) { val x0 = points.minOf { it.first }; val x1 = points.maxOf { it.first }; val y0 = points.minOf { it.second }; val y1 = points.maxOf { it.second }; val s = max(max(x1 - x0, y1 - y0), 30f); k = min(w, h) * .78f / s; ox = w / 2 - (x0 + x1) / 2 * k; oy = h / 2 - (y0 + y1) / 2 * k }
        if (points.isEmpty()) return; val p = Path(); points.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x * k + ox, y * k + oy) else p.lineTo(x * k + ox, y * k + oy) }
        if (closed) { p.close(); c.drawPath(p, fill(0xcc5fae6d.toInt())) }; c.drawPath(p, line)
        if (!closed || touch != null) points.forEachIndexed { i, (x, y) -> val r = (if (i == 0) 11 else 7) * d; if (touch != null || i == 0 || i == points.lastIndex) { c.drawCircle(x * k + ox, y * k + oy, r, fill(if (i == 0) 0xfff0b557.toInt() else Color.WHITE)); c.drawCircle(x * k + ox, y * k + oy, r, line) } } }
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { val f = touch ?: return false; if (e.action != MotionEvent.ACTION_DOWN || closed) return true
        val x = e.x / k; val y = e.y / k; val (a, b) = points.firstOrNull() ?: (x + 1e6f to y); if (points.size >= 3 && hypot(x - a, y - b) * k < 30 * d) closed = true else points += x to y; f(); return true }
    fun text() = points.joinToString(";") { "${it.first.roundToInt()} ${it.second.roundToInt()}" }
}
fun shape(s: String) = s.split(";").map { it.split(" ").let { (x, y) -> x.toFloat() to y.toFloat() } }
