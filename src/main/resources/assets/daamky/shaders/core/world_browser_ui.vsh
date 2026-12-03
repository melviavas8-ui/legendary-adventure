#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(std140) uniform BrowserTransform { mat4 Transform; };

layout(location = 0) out vec4 vertexColor;

void main() {
    vertexColor = Color;
    gl_Position = Transform * vec4(Position, 1.0);
}
