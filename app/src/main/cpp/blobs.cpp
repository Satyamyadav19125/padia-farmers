#include "ruler.h"
#include <algorithm>
#include <cmath>
#include <cstring>
namespace ruler {
static bool cut(const uint8_t* g, int w, int h, Blob& b) {
    const float bw = b.x1 - b.x0 + 2, bh = b.y1 - b.y0 + 2, tw = std::min(float(PW), std::max(2.f, PH * bw / bh)), off = (PW - tw) / 2;
    int hist[256] = {0}, n = 0;
    for (int y = std::max(0, int(b.y0) - 1); y <= std::min(h - 1, int(b.y1) + 1); y++) for (int x = std::max(0, int(b.x0) - 1); x <= std::min(w - 1, int(b.x1) + 1); x++) { hist[g[y * w + x]]++; n++; }
    int lo = 0, hi = 255, s = 0; while (lo < 255 && (s += hist[lo]) < n * .06f) lo++; s = 0; while (hi > 0 && (s += hist[hi]) < n * .12f) hi--;
    if (hi - lo < 14) return false;
    for (int j = 0; j < PH; j++) for (int i = 0; i < PW; i++) {
        float sum = 0;
        for (int k = 0; k < 9; k++) {                       // nine samples a cell: smooth when shrinking
            float u = (i + (k % 3 + .5f) / 3 - off) / tw, v = (j + (k / 3 + .5f) / 3) / PH;
            if (u < 0 || u > 1) continue;
            float X = std::clamp(b.x0 - 1 + u * bw - .5f, 0.f, w - 1.001f), Y = std::clamp(b.y0 - 1 + v * bh - .5f, 0.f, h - 1.001f);
            int x = int(X), y = int(Y); float fx = X - x, fy = Y - y; const uint8_t* q = g + y * w + x; const int r = x + 1 < w ? 1 : 0, d = y + 1 < h ? w : 0;
            float m = (q[0] * (1 - fx) + q[r] * fx) * (1 - fy) + (q[d] * (1 - fx) + q[d + r] * fx) * fy;
            sum += std::clamp((hi - m) / (hi - lo), 0.f, 1.f);
        }
        b.px[j * PW + i] = sum / 9;
    }
    return true;
}
std::vector<Blob> blobs(const uint8_t* g, int w, int h) {
    std::vector<uint32_t> I(size_t(w + 1) * (h + 1), 0);
    for (int y = 0; y < h; y++) { uint32_t s = 0; for (int x = 0; x < w; x++) { s += g[y * w + x]; I[(y + 1) * (w + 1) + x + 1] = I[y * (w + 1) + x + 1] + s; } }
    std::vector<Blob> out; std::vector<uint8_t> m(size_t(w) * h); std::vector<int> st;
    for (int R : {9, 24, 60}) {                             // small, middle and large numbers
        for (int y = 0; y < h; y++) { int a = std::max(0, y - R), b = std::min(h, y + R + 1);
            for (int x = 0; x < w; x++) { int l = std::max(0, x - R), r = std::min(w, x + R + 1);
                float mean = float(I[b * (w + 1) + r] - I[a * (w + 1) + r] - I[b * (w + 1) + l] + I[a * (w + 1) + l]) / ((b - a) * (r - l));
                m[y * w + x] = g[y * w + x] < mean - std::max(6.f, mean * .09f); } }
        const int hmin = R == 9 ? 9 : R == 24 ? 16 : 40, hmax = R == 9 ? 26 : R == 24 ? 64 : 170;
        for (int s = 0; s < w * h; s++) if (m[s]) {
            int x0 = w, x1 = 0, y0 = h, y1 = 0, n = 0; st.assign(1, s); m[s] = 0;
            while (!st.empty()) { int p = st.back(); st.pop_back(); int x = p % w, y = p / w; n++; x0 = std::min(x0, x); x1 = std::max(x1, x); y0 = std::min(y0, y); y1 = std::max(y1, y);
                for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { int X = x + i, Y = y + j; if (X >= 0 && Y >= 0 && X < w && Y < h && m[Y * w + X]) { m[Y * w + X] = 0; st.push_back(Y * w + X); } } }
            int bw = x1 - x0 + 1, bh = y1 - y0 + 1;
            if (bh < hmin || bh > hmax || bw > bh * 1.15f || bw * 18 < bh || n < bw * bh * .1f) continue;
            Blob b; b.x0 = x0; b.y0 = y0; b.x1 = x1 + 1; b.y1 = y1 + 1;
            bool dup = false; for (auto& o : out) if (std::abs(o.x0 - b.x0) + std::abs(o.x1 - b.x1) + std::abs(o.y0 - b.y0) + std::abs(o.y1 - b.y1) < bh * .25f) { dup = true; break; }
            if (!dup && cut(g, w, h, b)) out.push_back(b);
        }
    }
    return out;
}
}
