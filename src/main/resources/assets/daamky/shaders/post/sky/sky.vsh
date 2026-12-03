#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 0) out vec2 vNdc;
void main() {
    gl_Position=vec4(Position,1.0);
    vNdc=UV0*2.0-1.0;
}
