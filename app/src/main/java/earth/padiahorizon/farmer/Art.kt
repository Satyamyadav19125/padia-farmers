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
class Icon(private val name: String, color: Int, private val size: Int, width: Float = 2.2f) : Drawable() {
    private val p = path(ICONS.getValue(name)); private val line = Paint(1).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = width; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    override fun draw(c: Canvas) { c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.scale(bounds.width() / 24f, bounds.height() / 24f); if (name == "next" && layoutDirection == View.LAYOUT_DIRECTION_RTL) c.scale(-1f, 1f, 12f, 12f); c.drawPath(p, line); c.restore() }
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
