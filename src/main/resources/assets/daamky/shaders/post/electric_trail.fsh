#version 330
#extension GL_ARB_separate_shader_objects : require

#include <daamky:stable_noise.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(std140) uniform TrailData { vec4 Motion; vec4 Tint; vec4 Screen; };
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
float hash(vec2 p){
    return daamkyHash(p);
}
float noise(vec2 p){
    vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);
}
void main(){
    // The live hand always retains its original Electric/glass material.
    if(texture(Sampler1,texCoord).r>.000001)discard;
    float age=texture(Sampler0,texCoord).r;
    if(age<.035)discard;
    vec2 pixel=1./Screen.xy;
    vec2 offset=pixel*max(2.,Screen.z*.24);
    float gx=texture(Sampler0,texCoord+vec2(offset.x,0)).r-texture(Sampler0,texCoord-vec2(offset.x,0)).r;
    float gy=texture(Sampler0,texCoord+vec2(0,offset.y)).r-texture(Sampler0,texCoord-vec2(0,offset.y)).r;
    float contour=clamp(length(vec2(gx,gy))*2.8,0.,1.);
    vec2 q=gl_FragCoord.xy*.025;
    float time=Motion.x*Screen.w;
    vec2 warp=vec2(noise(q*.7+vec2(time*.4,-time*.6)),noise(q*.7+11.-time*.3));
    float field=noise(q*1.6+warp*2.3+vec2(-time*.6,time*.8));
    float seam=1.-abs(field*2.-1.);
    float arc=pow(seam,19.);
    float forks=pow(1.-abs(noise(q*2.7+warp-time*.25)*2.-1.),24.);
    float envelope=age*age*(1.-smoothstep(.90,1.,age));
    vec3 pale=mix(Tint.rgb,vec3(1.),.84);
    vec3 light=Tint.rgb*(.12+contour*.65)+pale*(arc*(.7+contour*1.7)+forks*.22);
    light*=envelope*Tint.a*(.6+Motion.w*.7);
    fragColor=vec4(light,0.);
}
