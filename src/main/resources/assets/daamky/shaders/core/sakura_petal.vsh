#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(location = 0) out vec2 uv;
layout(location = 1) out vec4 tint;
layout(location = 2) out vec3 viewPosition;
void main() {
    gl_Position=ProjMat*vec4(Position,1.0);
    uv=UV0;
    tint=Color;
    viewPosition=Position;
}
