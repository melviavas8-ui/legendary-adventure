#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 fragColor;
void main() {
    if (tint.a <= 0.0) discard;
    fragColor = vec4(tint.rgb * tint.a, tint.a);
}
