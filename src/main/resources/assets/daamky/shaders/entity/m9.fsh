#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D NormalMap;
uniform sampler2D MaterialMap;
layout(location = 0) in vec3 eyePosition;
layout(location = 1) in vec3 eyeNormal;
layout(location = 2) in vec4 materialColor;
layout(location = 3) in vec2 materialUV;
layout(location = 4) in vec3 illumination;
layout(location = 0) out vec4 fragColor;

vec3 surfaceNormal(vec3 n){
    vec3 dx=dFdx(eyePosition),dy=dFdy(eyePosition);
    vec2 ux=dFdx(materialUV),uy=dFdy(materialUV);
    float determinant=ux.x*uy.y-uy.x*ux.y;
    vec3 tangent=dx*uy.y-dy*ux.y;
    if(abs(determinant)<0.00000001 || dot(tangent,tangent)<0.00000001)return n;
    tangent=normalize(tangent*sign(determinant));
    tangent=normalize(tangent-n*dot(n,tangent));
    vec3 bitangent=normalize(cross(n,tangent))*sign(determinant);
    vec3 mapped=texture(NormalMap,materialUV).xyz*2.0-1.0;
    return normalize(mat3(tangent,bitangent,n)*mapped);
}
void main(){
    vec3 base=pow(texture(Sampler0,materialUV).rgb,vec3(2.2));
    vec3 orm=texture(MaterialMap,materialUV).rgb;
    float ao=orm.r,roughness=clamp(orm.g*1.6,0.18,1.0),metallic=orm.b;
    vec3 v=normalize(-eyePosition),n=normalize(eyeNormal);
    if(dot(n,v)<0.0)n=-n;
    n=surfaceNormal(n);
    float height=materialColor.r*1.4-0.5;
    int skin=int(materialColor.g*255.0+0.5);
    // Optional finishes retain the artist's scratches, normals and roughness.
    if(skin>0 && height>0.025 && metallic>0.5){
        float t=clamp(height/0.8,0.0,1.0);
        vec3 finish=skin==1?mix(vec3(0.23,0.35,0.86),vec3(0.96,0.68,0.34),t)
                          :mix(vec3(0.22,0.08,0.10),vec3(0.95,0.40,0.13),t);
        base*=finish*1.3;
    }
    vec3 light=normalize(vec3(-0.40,0.75,0.52));
    float diffuse=max(dot(n,light),0.0);
    vec3 reflected=reflect(-v,n);
    float sky=smoothstep(-0.45,0.8,reflected.y);
    float panel=exp(-pow((reflected.x+0.35*reflected.y-0.12)*2.6,2.0));
    float strip=exp(-pow((reflected.x+0.22*reflected.z+0.18)*mix(22.0,4.0,roughness),2.0));
    vec3 environment=mix(vec3(0.10,0.12,0.16),vec3(0.66,0.73,0.81),sky);
    environment+=vec3(0.28)*panel+vec3(0.52)*strip*(1.0-roughness);
    vec3 f0=mix(vec3(0.04),base,metallic);
    vec3 fresnel=f0+(1.0-f0)*pow(1.0-max(dot(n,v),0.0),5.0);
    vec3 color=base*(0.44+0.45*diffuse)*(1.0-metallic*0.40)*ao;
    color+=environment*fresnel*mix(0.9,0.25,roughness)*mix(0.3,1.0,metallic);
    color*=pow(mix(vec3(0.07),vec3(1.0),illumination),vec3(2.2));
    fragColor=vec4(pow(max(color,vec3(0.0)),vec3(1.0/2.2)),1.0)*ColorModulator;
}
