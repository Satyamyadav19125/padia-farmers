#pragma once
#include <cstdint>
#include <vector>
/* Reads the centimetre numbers on a ruler. Works on a grey picture, without internet and without other libraries. */
namespace ruler {
constexpr int PW = 16, PH = 24, CLASSES = 11;              // size of one digit picture; 0-9 and "not a digit"
struct Blob { float x0, y0, x1, y1; float px[PW * PH]; };  // one dark mark, cut out and evened out
struct Number { int value; float x, y, h, p; };
struct Reading {
    bool ok = false;
    float x = 0, y = 0, ux = 1, uy = 0;   // a point on the ruler and its direction
    float a = 0, b = 0, c = 0;            // cm at distance t along the ruler = (a t + b) / (c t + 1)
    float lo = 0, hi = 0; int seen = 0, turn = 0; float score = 0, unit = 0;
    std::vector<Number> used;
    bool covers(float cm) const { return cm >= lo - 1.5f && cm <= hi + 1.5f; }   // no guessing far from the numbers it saw
    float cmAt(float px, float py) const { float t = (px - x) * ux + (py - y) * uy; return (a * t + b) / (c * t + 1); }
};
std::vector<Blob> blobs(const uint8_t* g, int w, int h);
Reading read(const uint8_t* g, int w, int h, int only = -1);   // tries the four ways the numbers can be turned, or only one of them
}
