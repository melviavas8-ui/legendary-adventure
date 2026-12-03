#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 finalColor;

uniform sampler2D BloomSampler;
layout(std140) uniform WorldParticleUniforms { vec4 params; };

void main() {
    // The trail is a joined ribbon. A broad halo and a narrow core keep it
    // smooth and readable even when the camera is several blocks away.
    if (uv.y > 3.5) {
        float x = abs(uv.x * 2.0 - 1.0);
        float edge = 1.0 - smoothstep(0.78, 1.0 + fwidth(x), x);
        float halo = exp(-x * x * 2.4) * edge;
        float core = exp(-x * x * 18.0) * edge;
        vec3 light = tint.rgb * (halo * 0.8 + core * 1.15)
                + vec3(1.0) * core * 0.18;
        finalColor = vec4(light * tint.a * params.x, halo * tint.a);
        return;
    }

    vec2 p = vec2(uv.x, uv.y - 2.0) * 2.0 - 1.0;
    float r2 = dot(p, p);
    float edge = 1.0 - smoothstep(0.72, 1.0 + fwidth(r2), r2);
    float halo = exp(-r2 * 2.3) * edge;
    float body = exp(-r2 * 7.0) * edge;
    float core = exp(-r2 * 28.0) * edge;
    float exposure = 0.98 + 0.02 * texture(BloomSampler, vec2(0.5)).r;
    vec3 light = tint.rgb * (halo * 0.45 + body * 1.35)
            + mix(tint.rgb, vec3(1.0), 0.7) * core * 1.65;
    finalColor = vec4(light * tint.a * params.x * exposure, halo * tint.a);
}
