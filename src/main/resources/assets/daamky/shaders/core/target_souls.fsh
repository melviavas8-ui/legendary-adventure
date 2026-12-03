#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 finalColor;
uniform sampler2D BloomSampler;
layout(std140) uniform WorldParticleUniforms { vec4 params; }; // x = brightness, y = time
void main() {
    float t = params.y;
    float core, halo, fade, white;
    if (uv.y > 1.5) {
        // Wisp head: a soul flame. Hot white centre, wide halo, the upper half pinched into a
        // flickering tip and a faint breathing ring around it.
        vec2 p = vec2(uv.x, uv.y - 2.0) * 2.0 - 1.0;
        float lift = smoothstep(0.0, 1.0, p.y);
        vec2 q = vec2(p.x * (1.0 + lift * 0.9) + sin(t * 6.0 + p.y * 5.0) * 0.06 * lift, p.y - 0.12);
        float r2 = dot(q, q);
        float ring = exp(-pow((sqrt(r2) - 0.5 - 0.05 * sin(t * 2.6)) * 10.0, 2.0)) * 0.12;
        core = exp(-r2 * 12.0) * 1.35;
        halo = exp(-r2 * 3.0) * 0.55 + ring;
        fade = 1.0 - smoothstep(0.55, 1.0, dot(p, p));
        white = 0.7;
    } else {
        // Trail: a flowing filament with beads of light running towards the head, thinning and
        // dimming towards the tail.
        float v = uv.y;
        float x = uv.x * 2.0 - 1.0;
        float flow = sin(v * 14.0 - t * 3.5) * 0.05 * (1.0 - v);
        float d = x + flow;
        float beads = 0.86 + 0.14 * sin(v * 24.0 - t * 8.0);
        core = exp(-d * d * 14.0) * 0.8 * beads;
        halo = exp(-d * d * 3.0) * 0.45;
        fade = smoothstep(0.0, 0.14, v) * pow(v, 0.55) * (1.0 - smoothstep(0.65, 1.0, abs(x)));
        white = 0.35 + 0.35 * v;
    }
    vec3 glow = tint.rgb * halo + mix(tint.rgb, vec3(1.0), white) * core;
    // Keep the shared sampler live while adding only a faint secondary halo.
    glow += tint.rgb * texture(BloomSampler, vec2(uv.x, fract(uv.y))).r * 0.005;
    finalColor = vec4(glow * fade * tint.a * params.x, (core + halo) * fade * tint.a);
}
