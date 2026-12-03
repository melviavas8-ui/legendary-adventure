#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 2) in float flow;
layout(location = 3) flat in int kind;
layout(location = 0) out vec4 finalColor;
layout(std140) uniform SpheresUniforms { vec4 Global; };

void main() {
    float opacity = tint.a * Global.y;
    if (kind == 1) {
        float r2 = dot(uv, uv);
        float edge = 1.0 - smoothstep(0.55, 1.0, r2);
        // Normalize each Gaussian along the path; overlapping samples form a smooth ribbon.
        float halo = exp(-r2 * 3.5) * edge * 1.055502;
        float silk = exp(-r2 * 14.0) * 2.111004;
        float core = exp(-r2 * 55.0) * 4.184142;
        float shimmer = 0.96 + 0.04 * sin(flow * 12.0 - Global.x * 1.4);
        vec3 light = tint.rgb * (halo * 0.40 + silk * 0.65)
                + mix(tint.rgb, vec3(1), 0.64) * core * 0.92;
        finalColor = vec4(light * opacity * shimmer, 0.0);
        return;
    }
    float r2 = dot(uv, uv);
    // The original effect is emitted light: smooth falloff into the scene,
    // with a compact white center and a broad colored halo.
    float edge = 1.0 - smoothstep(0.55, 1.0, r2);
    float halo = exp(-r2 * 4.5) * edge;
    float innerGlow = exp(-r2 * 14.0) * edge;
    float core = exp(-r2 * 65.0);
    float pulse = 0.98 + 0.02 * sin(Global.x * 1.1 + flow);
    vec3 light = tint.rgb * (halo * 0.35 + innerGlow * 0.75)
            + mix(tint.rgb, vec3(1), 0.78) * core * 1.2;
    finalColor = vec4(light * opacity * pulse, 0.0);
}
