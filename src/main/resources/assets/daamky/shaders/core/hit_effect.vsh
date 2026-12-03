#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec4 PosSize;
layout(location = 1) in vec4 Motion;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec4 Params;
layout(location = 4) in vec4 Normal;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(location = 0) out vec2 uv;
layout(location = 1) flat out int kind;
layout(location = 2) out vec4 tint;
layout(location = 3) out float life;
layout(location = 4) out float seed;
const int TRI[6] = int[6](0, 1, 2, 0, 2, 3);
const vec2 QUAD[4] = vec2[4](vec2(-1,-1), vec2(1,-1), vec2(1,1), vec2(-1,1));
void main() {
    uv = QUAD[TRI[gl_VertexIndex % 6]];
    kind = int(Params.x + .5); tint = Color; life = Params.y; seed = Params.z;
    float angle = Motion.w;
    if ((kind == 0 || kind == 1) && dot(Motion.xy, Motion.xy) > .0001) angle = atan(Motion.y, Motion.x);
    vec2 q = mat2(cos(angle), sin(angle), -sin(angle), cos(angle)) * (uv * vec2(1 + Params.w, 1));
    float size = PosSize.w;
    if (kind == 3) size *= 1 + 2.2 * life;
    if (kind == 6) size *= .2 + 9 * life;
    vec3 p;
    if (kind == 5 || kind == 6 || (kind == 2 && Normal.w > .5)) {
        vec3 n = normalize(Normal.xyz);
        vec3 u = normalize(cross(abs(n.z) < .9 ? vec3(0,0,1) : vec3(0,1,0), n));
        vec3 v = cross(n, u);
        p = PosSize.xyz + (u * q.x + v * q.y) * size;
    } else p = PosSize.xyz + vec3(q * size, 0);
    gl_Position = ProjMat * vec4(p, 1);
}
