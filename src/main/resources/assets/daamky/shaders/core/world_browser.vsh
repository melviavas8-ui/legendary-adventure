#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(std140) uniform BrowserTransform { mat4 Transform; };

layout(location = 0) out vec2 texCoord;

void main() {
    texCoord = UV0;
    gl_Position = Transform * vec4(Position, 1.0);
}
