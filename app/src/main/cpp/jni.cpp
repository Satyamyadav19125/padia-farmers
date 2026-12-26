// the door between the Kotlin app and the C++ reader
#include "ruler.h"
#include <jni.h>
/* y = the brightness part of a camera picture. Takes the crop, turns it upright, reads it. Gives back null when no ruler was read. */
extern "C" JNIEXPORT jfloatArray JNICALL Java_earth_padiahorizon_farmer_Ruler_read(JNIEnv* e, jobject, jobject y, jint stride, jint left, jint top, jint cw, jint ch, jint rotation, jint only) {
    auto* p = static_cast<const uint8_t*>(e->GetDirectBufferAddress(y)); const jlong size = e->GetDirectBufferCapacity(y);
    if (!p || left < 0 || top < 0 || cw < 32 || ch < 32 || left + cw > stride || jlong(top + ch - 1) * stride + left + cw > size) return nullptr;
    const bool side = rotation == 90 || rotation == 270; const int w = side ? ch : cw, h = side ? cw : ch; std::vector<uint8_t> g(size_t(w) * h);
    for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
        int X = rotation == 90 ? j : rotation == 180 ? cw - 1 - i : rotation == 270 ? cw - 1 - j : i, Y = rotation == 90 ? ch - 1 - i : rotation == 180 ? ch - 1 - j : rotation == 270 ? i : j;
        g[size_t(j) * w + i] = p[jlong(top + Y) * stride + left + X]; }
    ruler::Reading r = ruler::read(g.data(), w, h, only); if (!r.ok) return nullptr;
    const float v[] = {r.x / h, r.y / h, r.ux, r.uy, r.a * h, r.b, r.c * h, r.lo, r.hi, float(r.turn)};   // distances as a share of the picture's height
    jfloatArray out = e->NewFloatArray(10); if (out) e->SetFloatArrayRegion(out, 0, 10, v); return out;
}
