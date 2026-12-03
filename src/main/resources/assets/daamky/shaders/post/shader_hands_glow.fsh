#version 330
#extension GL_ARB_separate_shader_objects : require

#include <daamky:stable_noise.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform HandsData { vec4 Motion; vec4 Tint; vec4 Screen; };
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
float hash(vec2 p){
    return daamkyHash(p);
}
float noise(vec2 p){
    vec2 i=floor(p),f=fract(p);f=f*f*f*(f*(f*6.-15.)+10.);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);
}
float flowNoise(vec2 p){
    float a=noise(p),b=noise(p*2.03+vec2(13.7,5.2)),c=noise(p*4.11+vec2(7.1,19.3));
    return a*.57+b*.29+c*.14;
}
void main() {
    ivec2 p=ivec2(gl_FragCoord.xy);
    vec4 scene=texelFetch(Sampler0,p,0),nearest=texelFetch(Sampler2,p,0);
#ifdef PACKED_DISTANCE
    nearest.w=nearest.x>=0.?1.:0.;
#endif
    float inside=step(.000001,texelFetch(Sampler1,p,0).r);
    bool electric=Motion.w>3.5;
    if(electric) {
        vec3 base=Screen.w>0.?scene.rgb:mix(scene.rgb,scene.rgb*.3+Tint.rgb*.025,inside*Motion.z);
        if(nearest.w<.5 || Tint.a<=0.){fragColor=vec4(base,scene.a);return;}
        float d=length(nearest.xy-gl_FragCoord.xy);
        if(d>Screen.z){fragColor=vec4(base,scene.a);return;}
        float time=Motion.x*Motion.y;
        // Continuous coordinates are essential here. Sampling turbulence at a
        // jump-flood seed creates rectangular seams when the nearest seed changes.
        vec2 q=gl_FragCoord.xy*.027;
        vec2 drift=vec2(time*.35,-time*.72);
        vec2 warp=vec2(noise(q*.7+drift),noise(q*.7+vec2(17.3,8.4)-drift))-.5;
        float flow=flowNoise(q+drift+warp*1.7);
        float surge=smoothstep(.3,.72,flow);
        float veins=1.-abs(2.*noise(q*1.8+warp*2.4-drift*.65)-1.);
        float cutoff=1.-smoothstep(Screen.z*.65,Screen.z,d);
        float spread=max(1.2,Screen.z*(.23+.22*surge));
        float rim=exp(-pow(d/(1.3+surge*1.7),2.));
        float corona=exp(-pow(d/spread,1.65))*cutoff;
        float discharge=pow(veins,9.)*corona*(.25+surge*.75);
        float outer=1.-inside*.45;
        vec3 tint=mix(Tint.rgb,Tint.gbr,.12+.12*sin(q.y*.35-time*.45));
        vec3 light=(mix(tint,vec3(1.),.86)*rim*(2.3+surge*2.4)
            +tint*corona*(1.1+surge*2.4)*outer
            +mix(tint,vec3(1.),.25)*discharge*2.5)*Tint.a;
        fragColor=vec4(base+(1.-clamp(base,0.,1.))*(1.-exp(-light)),scene.a);return;
    }
    if(nearest.w<.5 || Tint.a<=0.) { fragColor=scene;return; }
    float distance=length(nearest.xy-gl_FragCoord.xy);
    float t=clamp(distance/Screen.z,0.,1.);
    // Analytic falloff: no blur rings, repeated silhouettes or hard halo cutoff.
    float halo=exp(-4.5*t)*(1.-smoothstep(.65,1.,t))*(1.-inside);
    float core=1.-smoothstep(.35,2.1,distance);
    vec3 light=(Tint.rgb*halo*1.7+mix(Tint.rgb,vec3(1.),.6)*core*3.8)*Tint.a;
    vec3 color=scene.rgb+(1.-clamp(scene.rgb,0.,1.))*(1.-exp(-light));
    float noise=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))))-.5;
    color+=vec3(noise/255.)*smoothstep(0.,.015,(halo+core)*Tint.a);
    fragColor=vec4(color,scene.a);
}
