#include "ruler.h"
#include "net.h"
#include <algorithm>
#include <cmath>
#include <set>
namespace ruler {
static void layer(const float* x, int n, float* y, int m, const int8_t* W, float s, const float* B, bool relu) {
    for (int j = 0; j < m; j++) { float v = 0; const int8_t* w = W + size_t(j) * n; for (int i = 0; i < n; i++) v += x[i] * w[i]; v = v * s + B[j]; y[j] = relu && v < 0 ? 0 : v; }
}
static int digit(const Blob& b, float& p) {
    float a[N1], c[N2], z[CLASSES]; layer(b.px, PW * PH, a, N1, W0, S0, B0, true); layer(a, N1, c, N2, W1, S1, B1, true); layer(c, N2, z, CLASSES, W2, S2, B2, false);
    int k = int(std::max_element(z, z + CLASSES) - z); float s = 0; for (float v : z) s += std::exp(v - z[k]); p = 1 / s; return k;
}
struct Digit { int v; float p, x0, y0, x1, y1, cx, cy, h; };

/* digits that stand side by side make a number; shorter parts are kept too, because a tick can look like a 1 */
static std::vector<Number> numbers(const std::vector<Digit>& d, const std::vector<Digit>& odd) {
    std::vector<Number> out;
    auto next = [&](const Digit& a, auto f) { for (auto& b : d) { if (&b == &a || b.cx <= a.cx) continue; float h = (a.h + b.h) / 2, gap = b.x0 - a.x1; if (std::abs(a.h - b.h) < h * .28f && std::abs(a.cy - b.cy) < h * .42f && gap > -.2f * h && gap < .55f * h) f(b); } };
    auto add = [&](int v, const Digit& a, const Digit& b, float p) { out.push_back({v, (a.x0 + b.x1) / 2, (a.cy + b.cy) / 2, (a.h + b.h) / 2, p}); };
    // a digit with another digit right beside it is probably only part of a number (the 2 of 12), so it counts for less
    auto part = [&](const Digit& l, const Digit& r) { float k = 1; for (auto& o : d) if (o.v > 0 || o.cx > r.cx) { float h = (o.h + l.h) / 2; if (std::abs(o.h - l.h) > h * .28f || std::abs(o.cy - l.cy) > h * .42f) continue;
        float gl = l.x0 - o.x1, gr = o.x0 - r.x1; if ((o.cx < l.cx && gl > -.2f * h && gl < .5f * h) || (o.cx > r.cx && gr > -.2f * h && gr < .5f * h)) k = std::min(k, 1 - .75f * o.p); }
        for (auto& o : odd) { float gl = l.x0 - o.x1; if (std::abs(o.h - l.h) < l.h * .12f && std::abs(o.cy - l.cy) < l.h * .1f && gl > 0 && gl < .6f * l.h) k = std::min(k, .3f); }   // an unread mark of the same size in front: maybe a thin 1
        return k; };
    for (auto& a : d) { add(a.v, a, a, a.p * part(a, a)); if (a.v == 0) continue;
        next(a, [&](const Digit& b) { add(a.v * 10 + b.v, a, b, std::min(a.p, b.p) * part(a, b)); next(b, [&](const Digit& c) { if (c.v == 0) add(a.v * 100 + b.v * 10, a, c, std::min({a.p, b.p, c.p})); }); }); }
    return out;
}

/* fit cm = (a t + b) / (c t + 1) to the numbers, t measured along the ruler */
static bool fit(const std::vector<Number>& q, Reading& r, bool bend) {
    double mx = 0, my = 0; for (auto& k : q) { mx += k.x; my += k.y; } mx /= q.size(); my /= q.size();
    double xx = 0, xy = 0, yy = 0; for (auto& k : q) { double x = k.x - mx, y = k.y - my; xx += x * x; xy += x * y; yy += y * y; }
    double an = .5 * std::atan2(2 * xy, xx - yy), ux = std::cos(an), uy = std::sin(an);
    double L = std::sqrt((xx + yy) / q.size()); if (L < 1) return false;
    const int n = bend ? 3 : 2; double M[3][4] = {{0}};
    for (auto& k : q) { double t = ((k.x - mx) * ux + (k.y - my) * uy) / L, row[3] = {t, 1, -k.value * t}; for (int i = 0; i < n; i++) { for (int j = 0; j < n; j++) M[i][j] += row[i] * row[j]; M[i][3] += row[i] * k.value; } }
    if (bend) M[2][2] += 1e-3 * q.size();
    for (int i = 0; i < n; i++) { int p = i; for (int j = i + 1; j < n; j++) if (std::abs(M[j][i]) > std::abs(M[p][i])) p = j; std::swap(M[i], M[p]); if (std::abs(M[i][i]) < 1e-9) return false;
        for (int j = 0; j < n; j++) if (j != i) { double f = M[j][i] / M[i][i]; for (int k = i; k < 4; k++) M[j][k] -= f * M[i][k]; } }
    r.x = float(mx); r.y = float(my); r.ux = float(ux); r.uy = float(uy); r.a = float(M[0][3] / M[0][0] / L); r.b = float(M[1][3] / M[1][1]); r.c = bend ? float(M[2][3] / M[2][2] / L) : 0; return true;
}
static float slope(const Reading& r, float t) { float d = r.c * t + 1; return (r.a - r.b * r.c) / (d * d); }   // cm per pixel

static std::vector<Number> agree(const std::vector<Number>& all, const Reading& r, float tol, float reach) {
    std::vector<Number> out;
    for (auto& k : all) { float t = (k.x - r.x) * r.ux + (k.y - r.y) * r.uy, s = std::abs((k.x - r.x) * r.uy - (k.y - r.y) * r.ux); if (s > k.h * .75f || std::abs(t) > reach || r.c * t + 1 < .15f) continue;
        float e = std::abs((r.a * t + r.b) / (r.c * t + 1) - k.value); if (e > tol) continue;
        bool put = true; for (auto& o : out) if (o.value == k.value) { float to = (o.x - r.x) * r.ux + (o.y - r.y) * r.uy; if (std::abs((r.a * to + r.b) / (r.c * to + 1) - o.value) > e) o = k; put = false; }
        if (put) out.push_back(k); }
    return out;
}
static Reading best(const std::vector<Number>& all) {
    Reading top;
    for (size_t i = 0; i < all.size(); i++) for (size_t j = 0; j < all.size(); j++) {
        const Number &p = all[i], &q = all[j]; int dv = q.value - p.value; if (dv < 1 || dv > 3 || q.value > 32) continue;
        float dx = q.x - p.x, dy = q.y - p.y, l = std::sqrt(dx * dx + dy * dy), one = l / dv, h = (p.h + q.h) / 2;
        if (std::abs(p.h - q.h) > h * .4f || one < h * .75f || one > h * 14) continue;
        Reading r; r.x = p.x; r.y = p.y; r.ux = dx / l; r.uy = dy / l; r.a = 1 / one; r.b = float(p.value);
        auto in = agree(all, r, .3f, one * 5); if (in.size() < 3) continue;
        size_t was = 0;                                                            // start near, then follow the ruler outwards
        for (int k = 0; k < 9 && in.size() != was; k++) { was = in.size(); Reading s; if (!fit(in, s, in.size() >= 5)) break; float half = 0; for (auto& n : in) half = std::max(half, std::abs((n.x - s.x) * s.ux + (n.y - s.y) * s.uy)); r = s; auto more = agree(all, r, .24f, half + one * 3.5f); if (more.size() < 3) break; in = more; }
        float lo = 99, hi = -99, pr = 0; for (auto& n : in) { lo = std::min(lo, float(n.value)); hi = std::max(hi, float(n.value)); pr += n.p; }
        float cover = in.size() / (hi - lo + 1), score = pr * cover; if (score <= top.score) continue;
        if (!fit(in, r, in.size() >= 5)) continue; bool flat = true; for (auto& n : in) if (slope(r, (n.x - r.x) * r.ux + (n.y - r.y) * r.uy) * r.a <= 0) flat = false; if (!flat) continue;
        r.score = score; r.seen = int(in.size()); r.lo = lo; r.hi = hi; r.unit = 1 / std::abs(slope(r, 0)); r.used = in; r.ok = r.seen >= 4 && cover > .55f && score > 2.6f; top = r;
    }
    return top;
}
/* Is something standing right in front of the numbers that was not read? Then 12, 13, 14 may have been taken for 2, 3, 4. */
static bool whole(const Reading& r, const std::vector<Digit>& d, const uint8_t* g, int w, int h) {
    int front = 0, one = 0;
    for (auto& k : r.used) {
        const Digit* first = nullptr; for (auto& o : d) if (std::abs(o.cy - k.y) < k.h * .3f && std::abs(o.h - k.h) < k.h * .3f && o.cx <= k.x + k.h * .1f && o.cx > k.x - k.h * 1.6f && (!first || std::abs(o.cx - k.x) < std::abs(first->cx - k.x))) first = &o;
        if (!first || k.value > 9) continue; one++;
        // darkness in the space where a digit in front would be, compared with the number itself
        int x1 = int(first->x0 - k.h * .08f), x0 = std::max(0, int(first->x0 - k.h * .72f)), y0 = std::max(0, int(k.y - k.h * .3f)), y1 = std::min(h - 1, int(k.y + k.h * .3f)); if (x1 - x0 < 3) continue;
        int lo = 255; long bg = 0; int n = 0; for (int y = y0; y <= y1; y++) for (int x = int(first->x0); x < int(first->x1) && x < w; x++) lo = std::min(lo, int(g[y * w + x]));
        std::vector<int> row; for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) row.push_back(g[y * w + x]); std::nth_element(row.begin(), row.begin() + row.size() * 3 / 4, row.end()); bg = row[row.size() * 3 / 4];
        int rows = 0; for (int y = y0; y <= y1; y++) { bool dark = false; for (int x = x0; x <= x1; x++) if (g[y * w + x] < bg - (bg - lo) * .45f) dark = true; rows += dark; n++; }
        if (rows > n * .7f) front++;
    }
    return one < 2 || front * 3 < one;
}
Reading read(const uint8_t* g, int w, int h, int only) {
    Reading top; float doubt = 0; std::vector<uint8_t> t;
    for (int turn = 0; turn < 4; turn++) {
        if (only >= 0 && turn != only) continue;
        int W = turn & 1 ? h : w, H = turn & 1 ? w : h; const uint8_t* s = g;
        if (turn) { t.resize(size_t(w) * h); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int X = turn == 1 ? y : turn == 2 ? w - 1 - x : w - 1 - y, Y = turn == 1 ? h - 1 - x : turn == 2 ? h - 1 - y : x; t[size_t(y) * W + x] = g[size_t(Y) * w + X]; } s = t.data(); }
        std::vector<Digit> d, odd; for (auto& b : blobs(s, W, H)) { float p; int v = digit(b, p); (v < 10 && p > .45f ? d : odd).push_back({v, p, b.x0, b.y0, b.x1, b.y1, (b.x0 + b.x1) / 2, (b.y0 + b.y1) / 2, b.y1 - b.y0}); }
        auto all = numbers(d, odd); if (all.size() > 900) { std::nth_element(all.begin(), all.begin() + 900, all.end(), [](auto& a, auto& b) { return a.p > b.p; }); all.resize(900); }
        std::vector<Number> mm; for (auto& k : all) if (k.value >= 10 && k.value % 10 == 0) { auto n = k; n.value /= 10; mm.push_back(n); }   // rulers marked 10, 20, 30
        for (int kind = 0; kind < 2; kind++) {
            auto pool = kind ? mm : all;
            for (int round = 0; round < 3; round++) {                              // a ruler can carry inches too: look again without the first scale
                Reading r = best(pool); if (!r.ok) break;
                bool sure = whole(r, d, s, W, H);
                std::vector<Number> rest; for (auto& k : pool) { bool u = false; for (auto& o : r.used) if (std::abs(o.x - k.x) < k.h && std::abs(o.y - k.y) < k.h) u = true; if (!u) rest.push_back(k); } pool = rest;
                auto back = [&](float x, float y, float& X, float& Y) { if (turn == 1) { X = y; Y = h - 1 - x; } else if (turn == 2) { X = w - 1 - x; Y = h - 1 - y; } else if (turn == 3) { X = w - 1 - y; Y = x; } else { X = x; Y = y; } };
                r.turn = turn; float x0, y0, x1, y1; back(r.x, r.y, x0, y0); back(r.x + r.ux, r.y + r.uy, x1, y1); r.x = x0; r.y = y0; r.ux = x1 - x0; r.uy = y1 - y0; for (auto& k : r.used) { back(k.x, k.y, x0, y0); k.x = x0; k.y = y0; }
                if (!sure) { if (r.score > doubt) doubt = r.score; continue; }
                float q = r.unit / std::max(1.f, top.unit); bool along = std::abs(r.ux * top.ux + r.uy * top.uy) > .95f;
                if (!top.ok) top = r; else if (along && q > .3f && q < .5f) top = r; else if (along && q > 2 && q < 3.3f) continue; else if (r.score > top.score) top = r;
            }
        }
    }
    if (doubt > top.score * .7f) top.ok = false;       // the best scale had an unread digit: no answer is better than a wrong one
    return top;
}
}
