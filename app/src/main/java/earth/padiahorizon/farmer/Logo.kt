package earth.padiahorizon.farmer

import android.animation.*
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.*
import kotlin.math.*

/** The word "padia". Every letter is made of the ring and the bar of the logo. Size in logo units: x 32 to 264, y 5 to 84. */
class Logo {
    private val main = Paint(1); private val ring = Paint(1).apply { style = Paint.Style.STROKE; strokeWidth = 8f }; private val wet = Paint(1); private val wave = Path(); private val hole = Path().apply { addCircle(57f, 47f, 14.3f, Path.Direction.CW) }
    private val small = Paint(1).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); textSize = 27f }
    private fun part(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f).let { 1 - (1 - it) * (1 - it) * (1 - it) }
    /** t: 0 = nothing, 1 = finished. time: seconds, moves the water. */
    fun draw(c: Canvas, color: Int, blue: Int, second: String, t: Float = 1f, time: Float = 0f) {
        main.color = color; ring.color = color; small.color = color; wet.color = blue
        val bar = part(t, 0f, .2f); c.drawRect(32f, 84 - 58 * bar, 44f, 84f, main)
        c.drawArc(39f, 29f, 75f, 65f, 180f, 360 * part(t, .08f, .38f), false, ring)
        val up = part(t, .3f, .62f); if (up > 0) { val y = 63 - 15.5f * up; val h = 1.6f + 2.6f * (1 - up)
            wave.reset(); wave.moveTo(42f, 64f); var x = 42f; while (x <= 72f) { wave.lineTo(x, y + h * sin(x / 30f * 2 * PI.toFloat() + time * 4)); x += 1.5f }; wave.lineTo(72f, 64f); wave.close()
            c.save(); c.clipPath(hole); c.drawPath(wave, wet); c.restore() }
        fun letter(n: Int, f: () -> Unit) { val p = part(t, .5f + n * .07f, .76f + n * .07f); if (p <= 0) return; main.alpha = (255 * p).toInt(); ring.alpha = main.alpha; c.save(); c.translate(-26 * (1 - p), 0f); f(); c.restore() }
        fun bowl(x: Float, top: Float) { c.drawCircle(x, 47f, 18f, ring); c.drawRect(x + 13, top, x + 25, 69f, main) }
        letter(0) { bowl(109f, 26f) }; letter(1) { bowl(164f, 5f) }; letter(2) { c.drawRect(197f, 26f, 209f, 69f, main); c.drawCircle(203f, 14f, 7.2f, main) }; letter(3) { bowl(239f, 26f) }
        if (second.isNotEmpty()) { small.alpha = (255 * part(t, .8f, 1f)).toInt(); c.drawText(second, 264 - small.measureText(second), 101f, small) }
    }
}
const val LOGO_W = 232f; const val LOGO_H = 104f

/** The finished word, 232 : 104. */
class LogoView(c: Context, private val color: Int, private val blue: Int, private val second: String) : View(c) {
    private val logo = Logo()
    override fun onDraw(c: Canvas) { val k = width / LOGO_W; c.scale(k, k); c.translate(-32f, -3f); logo.draw(c, color, blue, second) }
}

/** The opening: the P is drawn, water fills it, the name comes out of it. Then it moves to its place on the first page. */
@SuppressLint("ViewConstructor")
class Splash(c: Context, private val ground: Int, private val color: Int, private val then: Int, private val blue: Int, private val second: String, private val place: () -> View?, private val done: () -> Unit) : View(c) {
    private val logo = Logo(); private var t = 0f; private var out = 0f; private var born = 0L; private var over = false; private val mix = ArgbEvaluator()
    private val first = ValueAnimator.ofFloat(0f, 1f).apply { duration = 2300; interpolator = LinearInterpolator(); addUpdateListener { t = it.animatedValue as Float; invalidate() }; addListener(object : AnimatorListenerAdapter() { override fun onAnimationEnd(a: Animator) { t = 1f; leave() } }) }
    private val last = ValueAnimator.ofFloat(0f, 1f).apply { duration = 750; startDelay = 350; interpolator = AccelerateDecelerateInterpolator(); addUpdateListener { out = it.animatedValue as Float; invalidate() }; addListener(object : AnimatorListenerAdapter() { override fun onAnimationEnd(a: Animator) { if (!over) { over = true; done() } } }) }
    private fun leave() { if (!over && isAttachedToWindow) last.start() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); born = System.nanoTime(); setOnClickListener { if (first.isRunning) first.end() }; first.start() }
    override fun onDetachedFromWindow() { over = true; first.cancel(); last.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(c: Canvas) {
        c.drawColor(Color.argb((255 * (1 - out)).toInt(), Color.red(ground), Color.green(ground), Color.blue(ground)))
        val time = (System.nanoTime() - born) / 1e9f; val d = resources.displayMetrics.density
        // the P starts in the middle, then makes room for the other letters
        val s = ((t - .45f) / .35f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        var k = (1.75f + (1.06f - 1.75f) * s) * d; val mid = 55.5f + (148f - 55.5f) * s; var x = width / 2f - mid * k; var y = height * .46f - 52 * k
        val to = place(); var fade = 1f
        if (out > 0) { if (to != null && to.width > 0) { val a = IntArray(2); val b = IntArray(2); to.getLocationInWindow(a); getLocationInWindow(b); val q = to.width / LOGO_W
            x += (a[0] - b[0] - 32 * q - x) * out; y += (a[1] - b[1] - 3 * q - y) * out; k += (q - k) * out } else fade = 1 - out }
        val layer = if (fade < 1) c.saveLayerAlpha(null, (255 * fade).toInt()) else c.save()
        c.translate(x, y); c.scale(k, k); logo.draw(c, if (to != null) mix.evaluate(out, color, then) as Int else color, blue, second, t, time * (1 - out)); c.restoreToCount(layer)
        if (!over) postInvalidateOnAnimation()
    }
}
