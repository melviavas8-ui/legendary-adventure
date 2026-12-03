#version 330 core
#extension GL_ARB_separate_shader_objects : require

// Glowing ground pentagram for TargetESP.
//  * Ground quad: uv in [0,1]^2, analytic SDF sigil (star, rings, runes, glow).
//  * Wave wall:   uv.x = angle fraction around the ring, uv.y in [2,3] = height fraction.

layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;

layout(std140) uniform PentagramUniforms {
    vec4 Tint;    // rgb = colour, w = quad half-size in blocks
    vec4 Params;  // x = time (s), y = alpha, z = hurt [0..1], w = spin (rad)
};

const float PI = 3.14159265;
const float TAU = 6.28318531;
const float STAR_R = 0.62;   // PentagramTargetRenderer.STAR_FRACTION
const float RING_IN = 0.665; // PentagramTargetRenderer.RING_FRACTION
const float RING_OUT = 0.80;
const float RUNE_R = 0.7325;
const float RUNE_CELLS = 22.0;

vec2 rot(vec2 p, float a) {
    float c = cos(a), s = sin(a);
    return vec2(c * p.x - s * p.y, s * p.x + c * p.y);
}

float segment(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}

float hash(float n) {
    return fract(sin(n * 91.3458) * 47453.5453);
}

// Anti-aliased line of half-width w; aa = size of one pixel in the same units as d.
float stroke(float d, float w, float aa) {
    return 1.0 - smoothstep(w - aa, w + aa, d);
}

// Rune glyphs in a [-1,1] box (x along the ring, y pointing outwards). Elder-futhark style
// strokes give a consistent, readable band instead of random marks.
float glyph(int id, vec2 g) {
    float d = 1e9;
    if (id == 0) {        // fehu
        d = min(d, segment(g, vec2(-0.35, -1.0), vec2(-0.35, 1.0)));
        d = min(d, segment(g, vec2(-0.35, 0.25), vec2(0.45, 0.85)));
        d = min(d, segment(g, vec2(-0.35, -0.25), vec2(0.45, 0.35)));
    } else if (id == 1) { // algiz
        d = min(d, segment(g, vec2(0.0, -1.0), vec2(0.0, 1.0)));
        d = min(d, segment(g, vec2(0.0, 0.05), vec2(-0.55, 0.8)));
        d = min(d, segment(g, vec2(0.0, 0.05), vec2(0.55, 0.8)));
    } else if (id == 2) { // tiwaz
        d = min(d, segment(g, vec2(0.0, -1.0), vec2(0.0, 1.0)));
        d = min(d, segment(g, vec2(0.0, 1.0), vec2(-0.55, 0.35)));
        d = min(d, segment(g, vec2(0.0, 1.0), vec2(0.55, 0.35)));
    } else if (id == 3) { // dagaz
        d = min(d, segment(g, vec2(-0.5, -1.0), vec2(-0.5, 1.0)));
        d = min(d, segment(g, vec2(0.5, -1.0), vec2(0.5, 1.0)));
        d = min(d, segment(g, vec2(-0.5, 1.0), vec2(0.5, -1.0)));
        d = min(d, segment(g, vec2(-0.5, -1.0), vec2(0.5, 1.0)));
    } else if (id == 4) { // kenaz (wide)
        d = min(d, segment(g, vec2(0.45, 1.0), vec2(-0.4, 0.0)));
        d = min(d, segment(g, vec2(-0.4, 0.0), vec2(0.45, -1.0)));
    } else if (id == 5) { // sowilo
        d = min(d, segment(g, vec2(0.4, 1.0), vec2(-0.4, 0.35)));
        d = min(d, segment(g, vec2(-0.4, 0.35), vec2(0.4, -0.35)));
        d = min(d, segment(g, vec2(0.4, -0.35), vec2(-0.4, -1.0)));
    } else if (id == 6) { // othala
        d = min(d, segment(g, vec2(0.0, 1.0), vec2(0.5, 0.35)));
        d = min(d, segment(g, vec2(0.5, 0.35), vec2(0.0, -0.3)));
        d = min(d, segment(g, vec2(0.0, -0.3), vec2(-0.5, 0.35)));
        d = min(d, segment(g, vec2(-0.5, 0.35), vec2(0.0, 1.0)));
        d = min(d, segment(g, vec2(0.0, -0.3), vec2(0.5, -1.0)));
        d = min(d, segment(g, vec2(0.0, -0.3), vec2(-0.5, -1.0)));
    } else {              // hagalaz
        d = min(d, segment(g, vec2(-0.45, -1.0), vec2(-0.45, 1.0)));
        d = min(d, segment(g, vec2(0.45, -1.0), vec2(0.45, 1.0)));
        d = min(d, segment(g, vec2(-0.45, 0.35), vec2(0.45, -0.35)));
    }
    return d;
}

// ---------------------------------------------------------------------------------------------
// Glow haze: a low, soft curtain of light rising from the outer ring (jump-circle style).
// ---------------------------------------------------------------------------------------------
float hash2(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash2(i);
    float b = hash2(i + vec2(1.0, 0.0));
    float c = hash2(i + vec2(0.0, 1.0));
    float d = hash2(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

// Seamless around the ring (noise fed with cos/sin of the angle), scrolling upward.
float vapor(float angle, float scale, float v, float time) {
    vec2 ring = vec2(cos(angle), sin(angle)) * scale;
    float n = noise(ring + vec2(0.0, v * 3.0 - time * 1.1));
    n += 0.5 * noise(ring * 2.1 + vec2(0.0, v * 5.0 - time * 1.7));
    return n / 1.5;
}

vec3 curtain(float u, float v, vec3 tint, vec3 hot, float time) {
    float angle = u * TAU;
    float n1 = vapor(angle, 2.6, v, time);
    float n2 = vapor(angle + 1.7, 4.2, v, time);

    // Soft, gently waving top edge; the haze is densest at the ring and thins out upward.
    float top = 0.55 + 0.45 * n1;
    float vertical = 1.0 - smoothstep(0.0, top, v);
    vertical *= vertical;
    float streak = mix(1.0, smoothstep(0.1, 0.9, mix(n1, n2, 0.5)), smoothstep(0.0, 0.55, v));

    float intensity = vertical * streak;
    vec3 col = tint * intensity * 0.85;
    col += hot * exp(-v * 9.0) * 0.45 * streak;   // bright base where it meets the ring
    return col;
}

void main() {
    float time = Params.x;
    float alpha = Params.y;
    float hurt = Params.z;
    float spin = Params.w;

    vec3 tint = Tint.rgb;
    vec3 hot = mix(tint, vec3(1.0), 0.6);

    if (uv.y > 1.5) {
        vec3 wall = curtain(uv.x, clamp(uv.y - 2.0, 0.0, 1.0), tint, hot, time);
        wall *= (1.0 + hurt * 0.9) * alpha;
        if (max(wall.r, max(wall.g, wall.b)) < 0.002) discard;
        finalColor = vec4(wall, 0.0);
        return;
    }

    vec2 p = (uv - 0.5) * 2.0;
    float r = length(p);
    float unit = 1.0 / max(Tint.w, 0.05); // one block in quad space
    float px = max(fwidth(r), 1e-4);        // one pixel in quad space, continuous everywhere

    // ---- Star ---------------------------------------------------------------------------
    vec2 q = rot(p, spin);
    vec2 v[5];
    for (int i = 0; i < 5; i++) {
        float a = PI * 0.5 + TAU * float(i) / 5.0;
        v[i] = STAR_R * vec2(cos(a), sin(a));
    }
    float dStar = 1e9;
    float flow = 0.0;
    for (int i = 0; i < 5; i++) {
        vec2 a = v[i];
        vec2 b = v[(i + 2) % 5];
        float d = segment(q, a, b);
        if (d < dStar) {
            dStar = d;
            float t = clamp(dot(q - a, b - a) / dot(b - a, b - a), 0.0, 1.0);
            flow = fract((float(i) + t) / 5.0 - time * 0.22);
        }
    }
    float pulse = exp(-pow(min(flow, 1.0 - flow) * 9.0, 2.0));

    float dNodes = 1e9;
    for (int i = 0; i < 5; i++) {
        dNodes = min(dNodes, abs(length(q - v[i]) - 0.035 * unit));
    }

    // ---- Rings ------------------------------------------------------------------------
    float dIn = abs(r - RING_IN);
    float dOut = abs(r - RING_OUT);

    // ---- Rune band (turns the opposite way) --------------------------------------------
    vec2 rq = rot(p, -spin * 0.6);
    float ang = atan(rq.y, rq.x);
    float cell = (ang / TAU + 0.5) * RUNE_CELLS;
    float id = floor(cell);
    float local = fract(cell) - 0.5;
    float cellArc = TAU * RUNE_R / RUNE_CELLS;       // cell width in quad space
    float glyphHalf = (RING_OUT - RING_IN) * 0.30;   // glyph half-height
    vec2 g = vec2(local * cellArc, r - RUNE_R) / glyphHalf;
    int gid = int(mod(id * 5.0 + floor(hash(id) * 3.0), 8.0));
    float dRune = glyph(gid, g) * glyphHalf;
    // Small diamonds between glyphs.
    vec2 sep = vec2((abs(local) - 0.5) * cellArc, r - RUNE_R);
    float dSep = abs(sep.x) + abs(sep.y) - glyphHalf * 0.22;
    float runeFlicker = 0.75 + 0.25 * sin(time * 3.0 + id * 1.7);

    // ---- Composite ----------------------------------------------------------------------
    float wStar = 0.020 * unit;
    float wRing = 0.016 * unit;
    float wThin = 0.010 * unit;
    float wRune = max(glyphHalf * 0.11, px * 0.6);

    float core = 0.0;
    core = max(core, stroke(dStar, wStar, px));
    core = max(core, stroke(dIn, wRing, px));
    core = max(core, stroke(dOut, wRing, px));
    core = max(core, stroke(dNodes, wThin, px));
    float runes = max(stroke(dRune, wRune, px), stroke(dSep, 0.0, px) * 0.8) * runeFlicker;

    float breathe = 0.85 + 0.15 * sin(time * 2.4);
    float glow = 0.0;
    glow += exp(-dStar * 16.0) * 0.55;
    glow += exp(-dStar * 55.0) * 0.55;
    glow += exp(-dIn * 22.0) * 0.40;
    glow += exp(-dOut * 30.0) * 0.40;
    glow += exp(-dNodes * 45.0) * 0.35;
    glow += exp(-max(dRune, 0.0) * 120.0) * 0.30 * runeFlicker;
    glow *= breathe;

    float fill = (1.0 - smoothstep(0.0, RING_IN, r)) * 0.07 + exp(-abs(r - RING_IN) * 7.0) * 0.06;

    vec3 col = tint * (glow + fill);
    col += hot * core * (1.0 + pulse * 0.9 * step(dStar, wStar * 3.0));
    col += hot * runes * 0.85;
    col += hot * pulse * exp(-dStar * 30.0) * 0.6;
    col *= 1.0 + hurt * 0.9;

    col *= 1.0 - smoothstep(0.86, 1.0, r);

    col *= alpha;
    if (max(col.r, max(col.g, col.b)) < 0.002) discard;
    finalColor = vec4(col, 0.0);
}
