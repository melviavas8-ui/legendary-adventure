#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 fragColor;
void main() {
    if (tint.a <= 0.001) discard;
    fragColor = tint;
}
