#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 2) in float flow;
layout(location = 3) flat in int kind;
layout(location = 0) out vec4 finalColor;
layout(std140) uniform SpheresUniforms { vec4 Global; };

void main() {
    float r2 = dot(uv, uv);
    float edge = 1.0 - smoothstep(0.55, 1.0, r2);
    float opacity = tint.a * Global.y;
    vec3 white = mix(tint.rgb, vec3(1.0), 0.92);
    if (kind == 1) {
        // Integrals along the curve stay constant as sample density and viewing angle change.
        float halo = exp(-r2 * 2.5) * 0.892062;
        float body = exp(-r2 * 10.0) * 1.784124;
        float core = exp(-r2 * 35.0) * 3.337791;
        vec3 light = tint.rgb * halo * 0.65 + white * body * 1.35 + white * core * 0.35;
        finalColor = vec4(light * edge * opacity, 0.0);
        return;
    }
    float halo = exp(-r2 * 2.5);
    float body = exp(-r2 * 10.0);
    float core = exp(-r2 * 35.0);
    vec3 light = tint.rgb * halo * 0.65 + white * body * 1.35 + white * core * 0.35;
    finalColor = vec4(light * edge * opacity, 0.0);
}
