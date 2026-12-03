#version 330 core
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D BloomSampler;
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 fragColor;
void main() {
    vec4 c = texture(BloomSampler, uv) * tint;
    if (c.a <= 0.0) discard;
    fragColor = vec4(c.rgb * c.a, c.a);
}
