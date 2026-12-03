#version 330 core
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D BloomSampler;
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 fragColor;
void main() {
    vec4 sampled = texture(BloomSampler, uv);
    float alpha = sampled.a * tint.a;
    if (alpha <= 0.001) discard;
    fragColor = vec4(sampled.rgb * tint.rgb * alpha, alpha);
}
