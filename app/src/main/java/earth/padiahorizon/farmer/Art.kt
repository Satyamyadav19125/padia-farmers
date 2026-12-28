package earth.padiahorizon.farmer

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.text.TextPaint
import android.text.style.CharacterStyle
import android.view.View
import androidx.core.graphics.PathParser
import kotlin.math.*

private const val INK = 0xff17231d.toInt()
fun moves() = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
private fun path(d: String): Path = PathParser.createPathFromPathData(d)

/** Line icons, 24 by 24. */
val ICONS = mapOf(
    "mic" to "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1 -6 0V6a3 3 0 0 1 3 -3zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21M9 21h6", "demo" to "M6 3h12v18H6zM9 8h6M9 12h6M9 16h3", "pin" to "M12 21.5c-4 -5 -6.5 -8 -6.5 -11.5a6.5 6.5 0 0 1 13 0c0 3.5 -2.5 6.5 -6.5 11.5zM12 7.8a2.2 2.2 0 1 0 0.01 0",
    "next" to "M5 12H19M13 6l6 6-6 6", "tick" to "M4.5 12.5l5 5L19.5 7", "cross" to "M6 6l12 12M18 6L6 18",
    "cam" to "M3 8h4l2 -3h6l2 3h4v11H3zM12 9.5a3.7 3.7 0 1 0 0.01 0", "walk" to "M13 4.2a0.9 0.9 0 1 0 0.01 0M12.5 8.5l-1.5 6 3.5 2.5 1 4.5M11 14.5L8 21.5M12.5 8.5L8.5 10.5 7.5 13.5M12.5 8.5l2.5 3 3 0.8",
    "hand" to "M9 12V4.5a1.5 1.5 0 0 1 3 0V11M12 10.5a1.5 1.5 0 0 1 3 0V12M15 11.5a1.5 1.5 0 0 1 3 0V16a5.5 5.5 0 0 1 -5.5 5.5h-1C8.5 21.5 7 19 5 15a1.5 1.5 0 0 1 2.5 -1.6L9 15", "undo" to "M8 5L4 9l4 4M4 9h10a5.5 5.5 0 0 1 0 11h-4",
    "call" to "M6 3h3.5l1.7 5 -2.2 1.7a13 13 0 0 0 5.3 5.3L16 12.8l5 1.7V18a3 3 0 0 1 -3 3C10 21 3 14 3 6a3 3 0 0 1 3 -3z", "send" to "M3 11.5L21 3l-6 18 -4 -7.5zM11 13.5L21 3", "pen" to "M4 20l1 -4.5L16 4.5l3.5 3.5L8.5 19z",
    "home" to "M4 11l8 -7 8 7M6 9.5V20h12V9.5M10 20v-5.5h4V20", "talk" to "M12 4a8 7 0 1 0 -4 13.3V21l4 -3.2a8 7 0 0 0 0 -13.8z", "cap" to "M2 9.5L12 5l10 4.5L12 14zM6 11.5V16.5q6 4 12 0V11.5M22 9.5V15",
    "lock" to "M5 11h14v10H5zM8 11V8a4 4 0 0 1 8 0v3", "loop" to "M19 8a8 8 0 1 0 1 5M20 3v5.5h-5.5", "words" to "M4 5h16v11H11l-4 4v-4H4zM8 9h8M8 12h5", "card" to "M2.5 5h19v14h-19zM8 9.2a1.7 1.7 0 1 0 0.01 0M5 16q0 -3 3 -3t3 3M14 10h5M14 14h5",
    "down" to "M12 3.5V15M6.5 10l5.5 5.500 5.500 -5.500M4 20.500h16",
    "speak" to "M3 9V15H7L12 20V4L7 9zM15.5 9Q17.5 12 15.5 15M18 6.5Q22 12 18 17.5")
class Icon(name: String, color: Int, private val size: Int, width: Float = 2.2f) : Drawable() {
    private val p = path(ICONS.getValue(name)); private val line = Paint(1).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = width; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    override fun draw(c: Canvas) { c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.scale(bounds.width() / 24f, bounds.height() / 24f); c.drawPath(p, line); c.restore() }
    override fun getIntrinsicWidth() = size; override fun getIntrinsicHeight() = size
    override fun setAlpha(a: Int) { line.alpha = a }; override fun setColorFilter(f: ColorFilter?) { line.colorFilter = f }
    @Deprecated("Needed by Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
/** A rounded box with a soft green light around it. It leaves room for the light inside its own edge, so nothing is cut off. */
class Glow(private val fill: Int, private val line: Int, private val radius: Float, private val room: Float, private val live: Boolean) : Drawable() {
    private val p = Paint(1); private val r = RectF(); private val on = live && moves()
    override fun draw(c: Canvas) { val t = if (on) (1 - cos(SystemClock.uptimeMillis() % 1500 / 1500f * 2 * PI.toFloat())) / 2 else .5f
        if (live) for (i in 3 downTo 1) { val g = room * i / 3f * (.35f + .65f * t); r.set(bounds); r.inset(room - g, room - g); p.style = Paint.Style.FILL; p.color = 0x1d7a4c or ((34 + 46 * t).toInt() shl 24); c.drawRoundRect(r, radius + g, radius + g, p) }
        r.set(bounds); r.inset(room, room); p.style = Paint.Style.FILL; p.color = fill; c.drawRoundRect(r, radius, radius, p)
        if (live && fill != Color.WHITE) { p.color = Color.argb((34 * t).toInt(), 255, 255, 255); c.drawRoundRect(r, radius, radius, p) }
        if (line != 0) { val w = room * .32f; r.inset(w / 2, w / 2); p.style = Paint.Style.STROKE; p.strokeWidth = w; p.color = line; c.drawRoundRect(r, radius, radius, p) }
        if (on) invalidateSelf() }
    override fun setAlpha(a: Int) {}; override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Needed by Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
/** Lets words appear one after another, together with the voice if the phone tells us which word it is saying. */
class Fader(count: Int, private val step: Long, private val live: Boolean) { private val t0 = SystemClock.uptimeMillis(); private val at = LongArray(count) { t0 + it * step }; private val end get() = at.lastOrNull() ?: 0L
    fun alpha(i: Int) = if (!live) 1f else ((SystemClock.uptimeMillis() - at[i]) / 380f).coerceIn(0f, 1f)
    fun said(i: Int) { val now = SystemClock.uptimeMillis(); for (k in at.indices) at[k] = if (k <= i) min(at[k], now) else now + (k - i) * step }
    val busy get() = live && SystemClock.uptimeMillis() < end + 400
    inner class Word(private val i: Int) : CharacterStyle() { override fun updateDrawState(p: TextPaint) { p.color = (p.color and 0xffffff) or ((255 * alpha(i)).toInt() shl 24) } }
}
class FadeText(c: Context) : android.widget.TextView(c) { var fader: Fader? = null; override fun onDraw(c: Canvas) { super.onDraw(c); if (fader?.busy == true) postInvalidateOnAnimation() } }

private fun stroke(color: Int, w: Float) = Paint(1).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
private fun solid(color: Int) = Paint(1).apply { this.color = color }
private val TUFT = path("M0 0Q-1 -12 -9 -18M0 0Q0 -14 1 -23M0 0Q2 -12 10 -17"); private val LEAF = stroke(0xff2f8f57.toInt(), 2.6f)
private fun Canvas.tuft(x: Float, y: Float, k: Float) { save(); translate(x, y); scale(k, k); drawPath(TUFT, LEAF); restore() }

/** A farmer walks once around the rice field, again and again. */
class WalkView(c: Context) : View(c) {
    private val loop = path("M58 60L262 40 306 150 210 186 70 170z"); private val length = PathMeasure(loop, true); private val part = Path(); private val spot = FloatArray(2)
    private val body = path("M-11 -18q0 -22 11 -22t11 22z"); private val cap = path("M-10 -50q1 -11 10 -11t10 11q-10 -4 -20 0z"); private val tick = path("M168 113l10 10 19 -20")
    private val leg = stroke(INK, 6f); private val edge = stroke(INK, 2f); private val white = stroke(Color.WHITE, 7f); private val green = stroke(0xff1d7a4c.toInt(), 8f); private val shirt = solid(0xffb8321c.toInt()); private val skin = solid(0xff8f5a35.toInt()); private val paper = solid(Color.WHITE); private val dot = solid(0xff1d7a4c.toInt()); private val rice = solid(0xff8fcf96.toInt()); private val land = solid(0xffc4d49a.toInt())
    override fun onMeasure(w: Int, h: Int) { val x = MeasureSpec.getSize(w); setMeasuredDimension(x, x * 214 / 352) }
    override fun onDraw(c: Canvas) { val k = width / 352f; c.scale(k, k); c.drawColor(0xffd9c79a.toInt())
        for (r in arrayOf(floatArrayOf(0f, 0f, 40f, 90f), floatArrayOf(0f, 110f, 44f, 214f), floatArrayOf(318f, 0f, 352f, 70f), floatArrayOf(328f, 96f, 352f, 214f), floatArrayOf(78f, 0f, 270f, 20f), floatArrayOf(90f, 196f, 270f, 214f))) c.drawRect(r[0], r[1], r[2], r[3], land)
        c.drawPath(loop, rice); c.save(); c.clipPath(loop); var y = 66f; while (y < 176) { var x = 80f + (y.toInt() % 4) * 4; while (x < 292) { c.tuft(x, y, .62f); x += 26 }; y += 22 }; c.restore()
        white.alpha = 140; c.drawPath(loop, white); white.alpha = 255
        val now = SystemClock.uptimeMillis(); val t = if (moves()) now % 8000 / 8000f else .6f; val f = ((t - .12f) / .74f).coerceIn(0f, 1f); part.rewind(); length.getSegment(0f, length.length * f, part, true); part.rLineTo(0f, 0f); if (f > 0) c.drawPath(part, green)
        val beat = (1 - cos(now % 1300 / 1300f * 2 * PI.toFloat())) / 2; c.drawCircle(58f, 60f, 17 + 5 * beat, paper); c.drawCircle(58f, 60f, 13 + 5 * beat, dot)
        length.getPosTan(length.length * f, spot, null); c.save(); c.translate(spot[0], spot[1] + 4); c.scale(.86f, .86f); val s = if (f > 0 && f < 1) sin(now / 90f) * 4 else 0f
        c.drawLine(-6f, 0f + s.coerceAtMost(0f), -6f, -19f, leg); c.drawLine(6f, 0f - s.coerceAtLeast(0f), 6f, -19f, leg); c.drawPath(body, shirt); c.drawCircle(0f, -48f, 8.5f, skin); c.drawPath(cap, paper); c.drawPath(cap, edge); c.restore()
        if (t > .86f) { val a = ((t - .86f) / .04f).coerceIn(0f, 1f); c.save(); c.scale(a, a, 182f, 112f); c.drawCircle(182f, 112f, 33f, paper); c.drawCircle(182f, 112f, 29f, dot); c.drawPath(tick, white); c.restore() }
        if (moves()) postInvalidateOnAnimation() }
}
/** The pipe in the soil. The soil is 0 cm, 8 dots are 1 cm. Marks: name, half, low (10 cm below), high (5 cm above). */
class AwdView(c: Context, start: Float, private val narrow: Boolean = false, private val name: Boolean = false, private val half: Boolean = false, private val low: Boolean = false, private val high: Boolean = false) : View(c) {
    var level = start; private set; private var run: ValueAnimator? = null
    private val w = if (narrow) 150f else 352f; private val cx = if (narrow) 66f else 176f; private val pw = if (narrow) 46f else 64f; private val x = cx - pw / 2
    private val ink = stroke(INK, 4f); private val white = stroke(Color.WHITE, 3.5f); private val thin = stroke(INK, 3.5f)
    private val text = Paint(1).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); textSize = 18f }
    override fun onMeasure(a: Int, b: Int) { val v = MeasureSpec.getSize(a); setMeasuredDimension(v, if (narrow) MeasureSpec.getSize(b) else v * 300 / 352) }
    fun to(cm: Float, ms: Long = 1100, then: (() -> Unit)? = null) { run?.cancel(); run = ValueAnimator.ofFloat(level, cm).apply { duration = ms; interpolator = android.view.animation.AccelerateDecelerateInterpolator(); addUpdateListener { level = it.animatedValue as Float; invalidate(); if (it.animatedFraction >= 1f && isAttachedToWindow) then?.let { f -> postDelayed(f, 900) } }; start() } }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); run?.cancel() }
    private fun yy(cm: Float) = 150 - cm * 8
    private fun arrow(c: Canvas, p: Paint, x: Float, a: Float, b: Float) { c.drawLine(x, a, x, b, p); val s = if (b > a) -9 else 9; c.drawLine(x, b, x - 7, b + s, p); c.drawLine(x, b, x + 7, b + s, p) }
    private fun mark(c: Canvas, cm: Float, t: String, color: Int) { val y = yy(cm); c.drawLine(if (narrow) 0f else 20f, y, w - if (narrow) 0 else 20, y, stroke(color, 4f).apply { pathEffect = DashPathEffect(floatArrayOf(10f, 7f), 0f); strokeCap = Paint.Cap.BUTT }); if (narrow) return
        arrow(c, thin, w - 62, 150f, y); val l = w - 128; val top = if (cm > 0) y - 34 else yy(cm / 2) - 13; c.drawRoundRect(l, top, l + 60, top + 27, 8f, 8f, solid(color)); text.color = Color.WHITE; text.textSize = 17f; c.drawText(t, l + 30 - text.measureText(t) / 2, top + 20, text); text.textSize = 18f }
    override fun onDraw(c: Canvas) { val k = if (narrow) max(width / w, height / 300f) else width / w; c.translate((width - w * k) / 2, (height - 300 * k) / 2); c.scale(k, k); val y = yy(level)
        c.drawRect(-200f, -200f, 600f, 150f, solid(0xffdff0f7.toInt())); c.drawRect(-200f, 150f, 600f, 600f, solid(0xffa9774a.toInt())); c.drawRect(-200f, max(150f, y), 600f, 600f, solid(0xff7a5130.toInt())); if (y < 150) c.drawRect(-200f, y, 600f, 150f, solid(0xff7fc0de.toInt()))
        for (p in if (narrow) floatArrayOf(16f, 118f) else floatArrayOf(34f, 78f, 276f, 318f)) c.tuft(p, 152f, if (narrow) 1.7f else 2.6f)
        c.drawRoundRect(x, 30f, x + pw, 270f, 6f, 6f, solid(Color.WHITE)); c.drawRect(x + 2, y, x + pw - 2, 268f, solid(0xff3f93bd.toInt())); c.drawRoundRect(x, 30f, x + pw, 270f, 6f, 6f, ink)
        for (i in 0..4) for (h in floatArrayOf(.25f, .5f, .75f)) c.drawCircle(x + pw * (h + if (i % 2 == 1) .08f else -.04f), 168f + 22 * i, 3.2f, solid(INK))
        val ground = stroke(0xff5d3f26.toInt(), 4f); c.drawLine(-200f, 150f, x - 2, 150f, ground); c.drawLine(x + pw + 2, 150f, 600f, 150f, ground)
        if (low) mark(c, -10f, w("10 cm", "10 सेमी"), 0xffb8321c.toInt()); if (high) mark(c, 5f, w("5 cm", "5 सेमी"), 0xff1f6f96.toInt())
        if (name) { c.drawLine(x + pw + 6, 60f, x + pw + 46, 60f, thin); text.color = INK; c.drawText(w("Pipe", "पाइप"), x + pw + 52, 66f, text); c.drawLine(x + pw + 6, 234f, x + pw + 38, 234f, white); text.color = Color.WHITE; c.drawText(w("Holes", "छेद"), x + pw + 44, 240f, text) }
        if (half) { val a = x - 14; arrow(c, thin, a, 90f, 34f); arrow(c, thin, a, 90f, 144f); arrow(c, white, a, 210f, 156f); arrow(c, white, a, 210f, 266f); val o = w("Outside", "बाहर"); val s = w("In the soil", "मिट्टी में"); text.color = INK; c.drawText(o, x - 26 - text.measureText(o), 96f, text); text.color = Color.WHITE; c.drawText(s, x - 26 - text.measureText(s), 218f, text) } }
}
/** As many little fields as acres, up to nine. */
class FieldsView(c: Context) : View(c) { private val b = BitmapFactory.decodeResource(resources, R.drawable.a_farm); var acres = 1f; set(v) { field = v; invalidate() }
    private val p = Paint(3); private val r = RectF()
    override fun onDraw(c: Canvas) { val n = ceil(acres).toInt().coerceIn(1, 9); val cols = min(3, n); val rows = ceil(n / 3f).toInt(); val w = min(width / 3f * .92f, height / rows.toFloat() * b.width / b.height); val h = w * b.height / b.width
        for (i in 0 until n) { val x = width / 2f + (i % 3 - (cols - 1) / 2f) * w * 1.04f; val y = height / 2f + (i / 3 - (rows - 1) / 2f) * h; r.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, r, p) } } }
/** Four corners that show where the card or the face goes. */
class FrameView(c: Context, private val ratio: Float) : View(c) { private val p = stroke(Color.WHITE, 6 * resources.displayMetrics.density); private val shade = solid(0x66000000)
    override fun onDraw(c: Canvas) { val d = resources.displayMetrics.density; val w = width - 44 * d; val h = min(w * ratio, height * .56f); val l = 22 * d; val t = height * .44f - h / 2; val r = l + w; val b = t + h; val s = 38 * d; val q = 18 * d
        c.save(); val hole = Path().apply { addRoundRect(l, t, r, b, q, q, Path.Direction.CW) }; if (Build.VERSION.SDK_INT >= 26) c.clipOutPath(hole) else @Suppress("DEPRECATION") c.clipPath(hole, Region.Op.DIFFERENCE); c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade); c.restore()
        for ((x, y, sx) in listOf(Triple(l, t, 1f to 1f), Triple(r, t, -1f to 1f), Triple(l, b, 1f to -1f), Triple(r, b, -1f to -1f))) { c.save(); c.translate(x, y); c.scale(sx.first, sx.second); c.drawPath(Path().apply { moveTo(0f, s); lineTo(0f, q); quadTo(0f, 0f, q, 0f); lineTo(s, 0f) }, p); c.restore() } } }
