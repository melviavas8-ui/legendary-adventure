#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;

layout(std140) uniform params {
    vec4 color;
};

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) out vec2 uv;

void main() {
    gl_Position = ProjMat * vec4(Position, 1.0);
    uv = UV0;
}
