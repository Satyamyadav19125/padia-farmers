package earth.padiahorizon.farmer

import android.graphics.Bitmap
import java.nio.ByteBuffer
import kotlin.math.abs

/** The C++ ruler reader. Works on the phone, without internet. */
object Ruler {
    init { System.loadLibrary("ruler") }
    private external fun read(y: ByteBuffer, stride: Int, left: Int, top: Int, w: Int, h: Int, rotation: Int, only: Int): FloatArray?
    fun live(y: ByteBuffer, stride: Int, left: Int, top: Int, w: Int, h: Int, rotation: Int, only: Int) = read(y, stride, left, top, w, h, rotation, only)?.let(::Scale)
    fun photo(b: Bitmap): Scale? {
        val k = 1280f / maxOf(b.width, b.height); val s = if (k < 1f) Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true) else b
        val p = IntArray(s.width * s.height); s.getPixels(p, 0, s.width, 0, 0, s.width, s.height); val g = ByteBuffer.allocateDirect(p.size)
        for (c in p) g.put((((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8).toByte())
        return read(g, s.width, 0, 0, s.width, s.height, 0, -1)?.let(::Scale)
    }
}

/** Where the ruler is in the picture. All distances are a share of the picture's height. */
class Scale(private val v: FloatArray) {
    val turn get() = v[9].toInt()
    /** The centimetres where a level line at this height crosses the ruler. null = the ruler is lying flat, or the line is too far from the numbers. */
    fun at(line: Float): Float? {
        if (abs(v[3]) < .5f) return null
        val t = (line - v[1]) / v[3]; val d = v[6] * t + 1; if (d < .15f) return null
        return ((v[4] * t + v[5]) / d).takeIf { it >= v[7] - 1.5f && it <= v[8] + 1.5f }
    }
}
