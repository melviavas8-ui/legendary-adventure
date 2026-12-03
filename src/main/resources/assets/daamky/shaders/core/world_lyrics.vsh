#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec4 MeshPosition;
layout(location = 1) in vec4 MeshNormal;
layout(location = 2) in vec4 MeshUv;
layout(location = 3) in vec4 Center;
layout(location = 4) in vec4 Right;
layout(location = 5) in vec4 Up;
layout(location = 6) in vec4 Tint;
layout(location = 7) in vec4 Data;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(location = 0) out vec2 uv;
layout(location = 1) out vec3 normal;
layout(location = 2) out vec3 viewPosition;
layout(location = 3) flat out float side;
layout(location = 4) flat out vec4 tint;
layout(location = 5) flat out vec4 data;
void main(){
    vec3 front=normalize(cross(Right.xyz,Up.xyz));
    vec4 vertex=MeshPosition;
#ifdef GLOW_PASS
    if(Data.z>=0.)vertex.y=vertex.y*1.9-.25;
#endif
    uv=vec2(vertex.x+.5,.5-vertex.y);side=MeshPosition.w;tint=Tint;data=Data;
    normal=normalize(Right.xyz*MeshNormal.x/max(Right.w,.001)+Up.xyz*MeshNormal.y/max(Up.w,.001)+front*MeshNormal.z);
    viewPosition=Center.xyz+Right.xyz*vertex.x*Right.w+Up.xyz*vertex.y*Up.w+front*MeshPosition.z*Data.w;
    gl_Position=ProjMat*vec4(viewPosition,1.);
}
