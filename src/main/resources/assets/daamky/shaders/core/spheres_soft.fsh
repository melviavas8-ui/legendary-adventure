#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 offset = uv * 2.0 - 1.0;
    float radiusSquared = dot(offset, offset);
    // Smooth radial glow keeps the selected hue without a white core.
    float falloff = exp(-3.5 * radiusSquared) * (1.0 - smoothstep(0.55, 1.0, radiusSquared));
    float alpha = tint.a * falloff;
    if (alpha <= 0.001) discard;
    fragColor = vec4(tint.rgb, alpha);
}
