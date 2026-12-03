#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec4 Start;
layout(location = 1) in vec4 End;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec4 Data;
layout(location = 4) in vec4 Sides;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(std140) uniform AtmosphereUniforms { vec4 Global; vec4 Softness; mat4 View; mat4 InverseProjection; };
layout(location = 0) out vec2 uv;
layout(location = 1) out vec4 tint;
layout(location = 2) out vec3 faceNormal;
layout(location = 3) flat out int kind;
layout(location = 4) out float seed;
layout(location = 5) out float viewDepth;
const int TRI[6]=int[6](0,1,2,0,2,3);
const vec2 QUAD[4]=vec2[4](vec2(-1,-1),vec2(1,-1),vec2(1,1),vec2(-1,1));
void main() {
    kind=int(Data.x+.5);seed=Data.z;tint=Color;faceNormal=vec3(0,0,1);
    vec2 q=QUAD[TRI[gl_VertexIndex%6]];
    vec3 p;
    if(kind==7) {
        float a=Data.y*.35+seed*6.283;
        float extent=1+Global.y*2.5;
        vec2 local=q*extent;
        vec2 offset=mat2(cos(a),sin(a),-sin(a),cos(a))*(local*vec2(.8,1.3));
        p=Start.xyz+vec3(offset*Start.w,0);uv=local;
    } else if(kind==8 || kind==9) {
        float extent=kind==9 ? 1+Global.y*2.5 : 1.4;
        p=Start.xyz+vec3(q*Start.w*extent,0);uv=q*extent;
    } else if(kind==4 || kind==6) {
        p=Start.xyz+mat3(View)*vec3(q.x*Start.w,0,q.y*Start.w);uv=q;
    } else if(kind==3) {
        float along=q.x*.5+.5;
        float width=mix(Start.w,End.w,along)*(1+Global.y*2.5);
        vec2 side=mix(Sides.xy,Sides.zw,along);
        p=mix(Start.xyz,End.xyz,along)+vec3(side*q.y*width,0);
        uv=vec2(along,q.y*(1+Global.y*2.5));
        tint.a=mix(Color.a,Data.w,along);
    } else {
        float extent=1+Global.y*2.5;
        p=Start.xyz+vec3(q*Start.w*extent,0);uv=q*extent;
    }
    viewDepth=p.z;
    gl_Position=ProjMat*vec4(p,1);
}
