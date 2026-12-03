#ifndef DAAMKY_STABLE_NOISE_GLSL
#define DAAMKY_STABLE_NOISE_GLSL

// Hash lattice corners with integer operations. Floating point fract/sin hashes
// amplify backend rounding/contraction differences into seams between cells.
uint daamkyHashMix(uint h) {
    h = (h ^ (h >> 16u)) * 0x7feb352du;
    h = (h ^ (h >> 15u)) * 0x846ca68bu;
    return h ^ (h >> 16u);
}
uint daamkyHashBits(vec3 p) {
    // Canonicalise signed zero so neighbouring cells share the same corner.
    uvec3 v = floatBitsToUint(p + vec3(0.0));
    v = ((v >> 16u) ^ v) * 0x45d9f3bu;
    v = ((v >> 16u) ^ v) * 0x45d9f3bu;
    return daamkyHashMix(v.x ^ (v.y * 0x9e3779b9u) ^ (v.z * 0x85ebca6bu));
}
float daamkyHashUnit(uint h) { return float(h >> 8u) * (1.0 / 16777216.0); }
float daamkyHash(vec3 p) { return daamkyHashUnit(daamkyHashBits(p)); }
float daamkyHash(vec2 p) { return daamkyHash(vec3(p, 0.0)); }
float daamkyHash(float p) { return daamkyHash(vec3(p, 0.0, 0.0)); }
vec2 daamkyHash2(vec2 p) {
    uint h = daamkyHashBits(vec3(p, 0.0));
    return vec2(daamkyHashUnit(h), daamkyHashUnit(daamkyHashMix(h ^ 0x68bc21ebu)));
}
vec3 daamkyHash3(vec3 p) {
    uint h = daamkyHashBits(p);
    return vec3(daamkyHashUnit(h), daamkyHashUnit(daamkyHashMix(h ^ 0x68bc21ebu)),
                daamkyHashUnit(daamkyHashMix(h ^ 0x02e5be93u)));
}
#endif
