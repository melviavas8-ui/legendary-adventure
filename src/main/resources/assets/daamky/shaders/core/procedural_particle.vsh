#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 PosSize;
layout(location = 1) in vec4 Dynamics;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec4 Params;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) out vec2 particleUv;
layout(location = 1) flat out int particleShape;
layout(location = 2) out vec4 particleColor;
layout(location = 3) out float particleLife;
layout(location = 4) out float particleSeed;
layout(location = 5) out float particlePhase;
layout(location = 6) flat out float particleAdditivity;
layout(location = 7) flat out float particleGlow;

const int CORNER_MAP[6] = int[6](0, 1, 2, 0, 2, 3);
const vec2 CORNERS[4] = vec2[4](
    vec2(-1.0, -1.0),
    vec2(1.0, -1.0),
    vec2(1.0, 1.0),
    vec2(-1.0, 1.0)
);

void main() {
    vec2 corner = CORNERS[CORNER_MAP[gl_VertexIndex]];
    float cosine = cos(Dynamics.x);
    float sine = sin(Dynamics.x);
    vec2 rotated = vec2(
        corner.x * cosine - corner.y * sine,
        corner.x * sine + corner.y * cosine
    );
    vec3 viewPosition = PosSize.xyz + vec3(rotated * PosSize.w, 0.0);
    gl_Position = ProjMat * vec4(viewPosition, 1.0);
    particleUv = corner;
    particleShape = int(Params.x + 0.5);
    particleColor = Color;
    particleLife = Dynamics.y;
    particleSeed = Dynamics.z;
    particlePhase = Dynamics.w;
    particleAdditivity = Params.y;
    particleGlow = Params.z;
}
