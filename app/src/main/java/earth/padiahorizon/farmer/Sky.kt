package earth.padiahorizon.farmer

import android.graphics.*
import android.graphics.drawable.Drawable
import android.hardware.*
import android.os.SystemClock
import kotlin.math.*

/** A living sky in the colours of the sign-in photo: pale blue above, warm light near the horizon, slow clouds. It leans when the phone is tilted. */
class Sky(private val round: Float = 0f) : Drawable() {
    private val p = Paint(1); private val clip = Path(); private val again = Runnable { invalidateSelf() }
    override fun onBoundsChange(b: Rect) { clip.reset(); clip.addRoundRect(RectF(b), round, round, Path.Direction.CW) }
    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int) { p.shader = RadialGradient(x, y, r, intArrayOf(color, Color.argb(Color.alpha(color) / 3, Color.red(color), Color.green(color), Color.blue(color)), color and 0xffffff), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP); c.drawRect(bounds, p) }
    override fun draw(c: Canvas) {
        val b = bounds; val w = b.width().toFloat(); val h = b.height().toFloat(); if (w <= 0 || h <= 0) return
        Lean.step(); val x = Lean.x; val y = Lean.y; val t = (SystemClock.uptimeMillis() % 3_600_000) / 1000f; val m = max(w, h)
        c.save(); if (round > 0) c.clipPath(clip)
        p.shader = LinearGradient(b.left + w * (.5f - .45f * x), b.top - h * .12f * (1 + y), b.left + w * (.5f + .45f * x), b.bottom + h * .12f * (1 - y), intArrayOf(Color.rgb(190, 210, 223), Color.rgb(224, 233, 236), Color.rgb(253, 251, 241)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP); c.drawRect(b, p)
        glow(c, b.left + w * (.2f - .75f * x + .06f * sin(t / 9)), b.top + h * (.06f - .3f * y), m * .5f, Color.argb(170, 172, 198, 216))      // deep blue, moves away from the light
        glow(c, b.left + w * (.78f + .75f * x + .05f * sin(t / 11 + 1)), b.top + h * (.3f + .4f * y), m * .42f, Color.argb(225, 255, 250, 240)) // the light
        glow(c, b.left + w * (.25f + .35f * x + .16f * sin(t / 13)), b.top + h * (.58f + .2f * y + .03f * cos(t / 7)), m * .3f, Color.argb(150, 255, 255, 255)) // a cloud
        c.restore(); if (round > 0) { p.shader = null; p.color = Color.WHITE; p.style = Paint.Style.STROKE; p.strokeWidth = round / 13; c.drawPath(clip, p); p.style = Paint.Style.FILL }   // a thin white edge, so the card stands out from the photo
        scheduleSelf(again, SystemClock.uptimeMillis() + if (Lean.moving()) 16 else 90)
    }
    override fun setAlpha(a: Int) {}; override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Needed by Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** How the phone is held, smoothed. -1 to 1 in both directions. */
object Lean : SensorEventListener {
    var x = 0f; private set; var y = 0f; private set
    private var tx = 0f; private var ty = 0f; private var rest = Float.NaN; private var last = 0L
    fun moving() = abs(tx - x) + abs(ty - y) > .01f
    fun step() { val now = SystemClock.uptimeMillis(); val k = 1 - exp(-min(now - last, 200L) / 180f); if (now == last) return; last = now; x += (tx - x) * k; y += (ty - y) * k }
    fun start(m: SensorManager) { rest = Float.NaN; m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) } }
    fun stop(m: SensorManager) = m.unregisterListener(this)
    override fun onSensorChanged(e: SensorEvent) { val z = e.values[2]; if (rest.isNaN()) rest = z; rest += (z - rest) * .002f; tx = (-e.values[0] / 4).coerceIn(-1f, 1f); ty = ((z - rest) / 4).coerceIn(-1f, 1f) }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
