#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 Start;
layout(location = 1) in vec4 End;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec4 Data;
layout(location = 4) in vec4 Sides;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(location = 0) out vec2 uv;
layout(location = 1) out vec4 tint;
layout(location = 2) out float flow;
layout(location = 3) flat out int kind;

const int TRI[6] = int[6](0, 1, 2, 0, 2, 3);
const vec2 QUAD[4] = vec2[4](vec2(-1, -1), vec2(1, -1), vec2(1, 1), vec2(-1, 1));

void main() {
    vec2 q = QUAD[TRI[gl_VertexIndex % 6]];
    kind = int(Data.x + 0.5);
    tint = Color;
    vec3 p = Start.xyz + vec3(q * Start.w, 0);
    uv = q;
    flow = Data.y;
    gl_Position = ProjMat * vec4(p, 1);
}
