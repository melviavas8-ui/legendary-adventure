#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec4 Center;
layout(location = 1) in vec4 Extent;
layout(location = 2) in vec4 Tint;
layout(location = 3) in vec4 Secondary;
layout(location = 4) in vec4 Settings;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(std140) uniform BoxView { mat4 View; };
layout(location = 0) out vec2 uv;
layout(location = 1) out vec3 local;
layout(location = 2) out vec3 viewPosition;
layout(location = 3) flat out vec3 faceNormal;
layout(location = 4) flat out vec4 tint;
layout(location = 5) flat out vec4 secondary;
layout(location = 6) flat out vec4 settings;
const int TRI[6]=int[6](0,1,2,0,2,3);
const vec2 QUAD[4]=vec2[4](vec2(-1,-1),vec2(1,-1),vec2(1,1),vec2(-1,1));
void main() {
    int face=gl_VertexIndex/6;
    vec2 q=QUAD[TRI[gl_VertexIndex%6]];uv=q*.5+.5;
    local=face<2?vec3(face==0?-1.:1.,q.y,q.x):face<4?vec3(q.x,face==2?-1.:1.,q.y):vec3(q.x,q.y,face==4?-1.:1.);
    tint=Tint;secondary=Secondary;settings=Settings;
    vec3 n=face<2?vec3(local.x,0,0):face<4?vec3(0,local.y,0):vec3(0,0,local.z);
    faceNormal=normalize(mat3(View)*n);
    viewPosition=Center.xyz+mat3(View)*(local*Extent.xyz);
    gl_Position=ProjMat*vec4(viewPosition,1.);
}
