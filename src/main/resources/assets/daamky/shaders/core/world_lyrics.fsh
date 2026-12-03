#version 330 core
#extension GL_ARB_separate_shader_objects : require

#include <daamky:stable_noise.glsl>
uniform sampler2D WordSampler;
layout(std140) uniform DissolveUniforms { vec4 Words[32]; };
vec3 masksAt(vec2 p){if(any(lessThan(p,vec2(0))) || any(greaterThan(p,vec2(1))))return vec3(0);return texture(WordSampler,p).rgb;}
float grain(vec2 p){
    return daamkyHash(p);
}
layout(location = 0) in vec2 uv;
layout(location = 1) in vec3 normal;
layout(location = 2) in vec3 viewPosition;
layout(location = 3) flat in float side;
layout(location = 4) flat in vec4 tint;
layout(location = 5) flat in vec4 data;
layout(location = 0) out vec4 fragColor;
void main(){
    if(data.z<0.){
        float radius=length(uv-.5);
#ifdef GLOW_PASS
        float halo=exp(-radius*radius*22.)*.65*tint.a;
        fragColor=vec4(tint.rgb*halo,halo*.3);
#else
        float core=data.z< -1.5?1.-smoothstep(.24,.42,max(abs(uv.x-.5),abs(uv.y-.5))):1.-smoothstep(.13,.21,radius);
        if(core<.01)discard;
        fragColor=vec4(mix(tint.rgb,vec3(1.),.8)*core*tint.a,core*tint.a);
#endif
        return;
    }
    float passed=-1.;
    for(int i=0;i<32;i++)if(Words[i].w>.5 && uv.x>=Words[i].x && uv.x<=Words[i].y){passed=data.y-Words[i].z;break;}
    float dissolve=clamp(passed/.5,0.,1.);
    vec2 cell=floor(uv*vec2(max(data.z,1.)*150.,150.));
    float random=grain(cell);
    float remaining=1.-smoothstep(random-.18,random+.18,dissolve);
    if(passed<=0.)remaining=1.;
    if(dissolve>=1.)remaining=0.;
#ifdef GLOW_PASS
    float dust=0.;
    vec3 masks=masksAt(uv);
    float halo=((masks.g*.45+masks.b*1.5)*remaining+dust)*data.x;
    fragColor=vec4(tint.rgb*halo*tint.a,clamp(halo*.2,0.,1.)*tint.a);
#else
    float mask=side>.5?1.:texture(WordSampler,uv).r;
    if(mask<.35 || tint.a<.015 || remaining<.015)discard;
    vec3 n=normalize(normal),v=normalize(-viewPosition),light=normalize(vec3(-.5,.8,.8));
    float diffuse=abs(dot(n,light));
    float shine=pow(max(dot(reflect(-light,n),v),0.),24.);
    vec3 face=mix(vec3(1.),tint.rgb,smoothstep(.15,.85,uv.y));
    vec3 color=side>.5?tint.rgb*(.25+.5*diffuse)+vec3(shine*.35):face*(.8+.2*diffuse);
    fragColor=vec4(color*mask*tint.a*remaining,mask*tint.a*remaining);
#endif
}
