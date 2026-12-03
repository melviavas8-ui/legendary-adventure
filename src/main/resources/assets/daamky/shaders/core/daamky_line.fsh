#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 vertexColor;

layout(location = 0) out vec4 finalColor;

void main() {
    if (vertexColor.a < 0.01) {
        discard;
    }
    finalColor = vertexColor;
}
