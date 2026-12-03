#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position;
layout(std140) uniform BlockOutlineTransform { mat4 ModelViewProjection; };
layout(location = 0) out vec3 localPosition;
void main() {
    localPosition = Position;
    gl_Position = ModelViewProjection * vec4(Position, 1.0);
}
