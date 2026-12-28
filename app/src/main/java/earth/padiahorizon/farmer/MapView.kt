package earth.padiahorizon.farmer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.util.LruCache
import android.view.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import kotlin.math.*

private const val DEEP = 18   // the closest satellite pictures that exist almost everywhere
/** A satellite map on which the farmer marks the corners of the field: a tap adds a corner, a corner can be moved, two fingers zoom.
 *  The pictures are the same as in Padia Field (Esri World Imagery). They stay on the phone, so a place that was open once also opens without internet. */
@SuppressLint("ViewConstructor") class MapView(c: Context, val corners: MutableList<Pair<Double, Double>>, start: Pair<Double, Double>?) : View(c) {
    var changed: (() -> Unit)? = null; var frozen = false
    /** closed: the finished field is only shown. pipe: the place of the pipe. pinned: a tap marks a place. */
    var closed = false; var pipe: Pair<Double, Double>? = null; set(v) { field = v; invalidate() }; var pinned: ((Pair<Double, Double>) -> Unit)? = null
    /** Where the farmer stands. */
    var me: Pair<Double, Double>? = null; set(v) { field = v; invalidate() }
    private val d = resources.displayMetrics.density; private val tile = 256 * d.coerceAtMost(2.5f)
    private var zoom = if (corners.isNotEmpty() || start != null) 17.5 else 4.2; private var lat = 22.5; private var lon = 80.0
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val fill = Paint(1).apply { color = 0x665fae6d }; private val line = Paint(1).apply { color = 0xffffffff.toInt(); style = Paint.Style.STROKE; strokeWidth = 3 * d; strokeJoin = Paint.Join.ROUND }
    private val dot = Paint(1).apply { color = 0xff1d7a4c.toInt() }; private val blue = Paint(1).apply { color = 0xff2f7de1.toInt() }; private val pin = Paint(1).apply { color = 0xffe2571c.toInt() }; private val white = Paint(1).apply { color = Color.WHITE }; private val small = Paint(1).apply { color = Color.WHITE; textSize = 11 * d; setShadowLayer(3f, 0f, 0f, Color.BLACK) }
    private val memory = object : LruCache<String, Bitmap>(24 * 1024) { override fun sizeOf(k: String, b: Bitmap) = b.byteCount / 1024 }
    private val asked = mutableSetOf<String>(); private var work = Executors.newFixedThreadPool(4); private val dir = File(c.cacheDir, "tiles").apply { mkdirs() }
    init { (if (corners.isNotEmpty()) corners.map { it.first }.average() to corners.map { it.second }.average() else start)?.let { lat = it.first; lon = it.second } }
    fun goTo(p: Pair<Double, Double>) { lat = p.first; lon = p.second; if (zoom < 17) zoom = 17.5; invalidate() }

    private fun scale() = tile * 2.0.pow(zoom)
    private fun wx(lon: Double) = (lon + 180) / 360; private fun wy(lat: Double) = Math.toRadians(lat).let { (1 - ln(tan(it) + 1 / cos(it)) / PI) / 2 }
    private fun px(lon: Double) = ((wx(lon) - wx(this.lon)) * scale() + width / 2).toFloat(); private fun py(lat: Double) = ((wy(lat) - wy(this.lat)) * scale() + height / 2).toFloat()
    private fun at(x: Float, y: Float): Pair<Double, Double> { val u = wx(lon) + (x - width / 2) / scale(); val v = wy(lat) + (y - height / 2) / scale(); return Math.toDegrees(atan(sinh(PI * (1 - 2 * v)))) to u * 360 - 180 }

    override fun onDraw(c: Canvas) { c.drawColor(0xff4a5a4f.toInt()); val z = floor(zoom + .3).toInt().coerceIn(2, DEEP); val n = 1 shl z; val s = scale() / n; val x0 = wx(lon) * n - width / 2 / s; val y0 = wy(lat) * n - height / 2 / s
        for (ty in floor(y0).toInt()..floor(y0 + height / s).toInt()) for (tx in floor(x0).toInt()..floor(x0 + width / s).toInt()) { if (ty !in 0 until n) continue; val l = ((tx - x0) * s).toFloat(); val t = ((ty - y0) * s).toFloat(); val r = RectF(l, t, l + s.toFloat() + 1, t + s.toFloat() + 1); val x = Math.floorMod(tx, n)
            val b = picture(z, x, ty); if (b != null) c.drawBitmap(b, null, r, pic) else for (up in 1..3) { val q = memory.get("${z - up}_${x shr up}_${ty shr up}") ?: continue; val k = 256 shr up; val a = (x - ((x shr up) shl up)) * k; val e = (ty - ((ty shr up) shl up)) * k; c.drawBitmap(q, Rect(a, e, a + k, e + k), r, pic); break } }
        if (corners.isNotEmpty()) { val p = Path(); corners.forEachIndexed { i, (a, o) -> if (i == 0) p.moveTo(px(o), py(a)) else p.lineTo(px(o), py(a)) }; if (corners.size > 2 && (closed || !frozen)) { p.close() }; if (corners.size > 2) c.drawPath(p, fill); c.drawPath(p, line)
            if (!frozen || corners.size == 1) corners.forEach { (a, o) -> c.drawCircle(px(o), py(a), 9 * d, white); c.drawCircle(px(o), py(a), 6.5f * d, dot) } }
        pipe?.let { (a, o) -> val x = px(o); val y = py(a); val r = 13 * d; val top = y - 25 * d; val s = Path().apply { moveTo(x, y); cubicTo(x - 5 * d, y - 11 * d, x - r, y - 16 * d, x - r, top); arcTo(RectF(x - r, top - r, x + r, top + r), 180f, 180f); cubicTo(x + r, y - 16 * d, x + 5 * d, y - 11 * d, x, y); close() }; c.drawPath(s, pin); c.drawPath(s, line); c.drawCircle(x, top, 4.5f * d, white) }
        me?.let { (a, o) -> c.drawCircle(px(o), py(a), 9 * d, white); c.drawCircle(px(o), py(a), 6.5f * d, blue) }
        c.drawText("Esri", width - 30 * d, height - 7 * d, small) }

    private fun picture(z: Int, x: Int, y: Int): Bitmap? { val k = "${z}_${x}_$y"; memory.get(k)?.let { return it }; if (!asked.add(k) || work.isShutdown) return null
        work.execute { val f = File(dir, k); val b = runCatching { if (!f.exists()) { val c = URL("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x").openConnection() as HttpURLConnection; c.connectTimeout = 8000; c.readTimeout = 12000
                    try { if (c.responseCode == 200) { val t = File(dir, "$k.${System.nanoTime()}"); c.inputStream.use { i -> t.outputStream().use { o -> i.copyTo(o) } }; t.renameTo(f) } } finally { c.disconnect() } }
                BitmapFactory.decodeFile(f.path) }.getOrNull()
            post { if (b != null) { memory.put(k, b); invalidate() } else postDelayed({ asked.remove(k); invalidate() }, 5000) }; if (b == null) f.delete() }
        return null }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (work.isShutdown) { work = Executors.newFixedThreadPool(4); asked.clear() } }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); work.shutdownNow() }

    private var held = -1; private var lx = 0f; private var ly = 0f; private var far = false; private var two = false
    private val pinch = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() { override fun onScale(g: ScaleGestureDetector): Boolean { val p = at(g.focusX, g.focusY); zoom = (zoom + ln(g.scaleFactor.toDouble()) / ln(2.0)).coerceIn(4.0, 20.0); val x = px(p.second); val y = py(p.first); move(g.focusX - x, g.focusY - y); return true } })
    /** Too far away to see a field: there a touch comes closer and sets no corner (zoom below 14). */
    fun closer(by: Double) { zoom = (zoom + by).coerceIn(4.0, 20.0); invalidate() }
    private fun move(dx: Float, dy: Float) { val p = at(width / 2 - dx, height / 2 - dy); lat = p.first.coerceIn(-80.0, 80.0); lon = p.second; invalidate() }
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { parent.requestDisallowInterceptTouchEvent(true); pinch.onTouchEvent(e)
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { lx = e.x; ly = e.y; far = false; two = false; held = if (frozen) -1 else corners.indices.minByOrNull { hypot(px(corners[it].second) - e.x, py(corners[it].first) - e.y) }?.takeIf { hypot(px(corners[it].second) - e.x, py(corners[it].first) - e.y) < 26 * d } ?: -1 }
            MotionEvent.ACTION_POINTER_DOWN -> { two = true; held = -1 }
            MotionEvent.ACTION_MOVE -> if (!two) { if (!far && hypot(e.x - lx, e.y - ly) > 8 * d) { far = true; if (held < 0) { lx = e.x; ly = e.y } }; if (far) { if (held >= 0) { corners[held] = at(e.x, e.y); invalidate() } else { move(e.x - lx, e.y - ly); lx = e.x; ly = e.y } } }
            MotionEvent.ACTION_UP -> if (!two) { if (far && held >= 0) changed?.invoke() else if (!far && pinned != null) pinned?.invoke(at(e.x, e.y)) else if (!far && held < 0 && !frozen) { if (zoom < 14) { val p = at(e.x, e.y); lat = p.first; lon = p.second; closer(3.0) } else { corners += at(e.x, e.y); invalidate(); changed?.invoke() } } } }
        return true }
}
