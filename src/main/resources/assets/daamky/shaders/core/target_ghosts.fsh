#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 finalColor;
uniform sampler2D BloomSampler;
layout(std140) uniform WorldParticleUniforms { vec4 params; };

void main() {
    bool head = uv.y > 1.5;
    vec2 p = vec2(uv.x, uv.y - (head ? 2.0 : 0.0)) * 2.0 - 1.0;
    float r2 = dot(p, p);
    // All edges are radial and continuous; no texture pixels, star streaks or ribbon seams.
    float edge = 1.0 - smoothstep(0.70, 1.0, r2);
    float body = exp(-r2 * 4.0) * edge;
    float core = head ? exp(-r2 * 20.0) * edge : 0.0;
    // Constant centre lookup keeps the shared sampler binding active without imprinting its texture.
    float exposure = .98 + .02 * texture(BloomSampler, vec2(.5)).r;
    vec3 glow = tint.rgb * body * (head ? .65 : 1.5);
    glow += mix(tint.rgb, vec3(1.0), .55) * core * .75;
    finalColor = vec4(glow * tint.a * params.x * exposure, body * tint.a);
}
