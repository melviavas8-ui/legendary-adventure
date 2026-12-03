#version 330 core
#extension GL_ARB_separate_shader_objects : require

#include <daamky:stable_noise.glsl>
layout(location = 0) in vec3 localPosition;
layout(location = 0) out vec4 finalColor;
layout(std140) uniform BlockOutlineStyle { vec4 Tint; vec4 Params; };
vec2 hash22(vec2 p) {
    return daamkyHash2(p);
}
void main() {
    vec3 p=localPosition;
    float t=Params.z;
    vec3 normal=normalize(cross(dFdx(p),dFdy(p)));
    vec3 n=abs(normal);
    vec2 q=n.x>n.y&&n.x>n.z?p.zy:(n.y>n.z?p.xz:p.xy);
    float aa=max(length(fwidth(q)),0.001);
    vec2 v=q*5.0, cell=floor(v), f=fract(v);
    float first=10.0,second=10.0;vec2 id=vec2(0);
    for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
        vec2 o=vec2(x,y),h=hash22(cell+o),d=o+0.15+h*0.7-f;
        float distance=dot(d,d);
        if(distance<first){second=first;first=distance;id=h;}else second=min(second,distance);
    }
    float seam=sqrt(second)-sqrt(first);
    float crack=1.0-smoothstep(0.015,0.045+aa*3.0,seam);
    float halo=exp(-seam*8.0);
    float sparkle=pow(0.5+0.5*sin(t*1.4+id.x*18.0),18.0);
    vec3 color=mix(vec3(0.025,0.04,0.16),vec3(0.2,0.3,0.6),id.y);
    color+=vec3(0.25,0.55,0.95)*halo*0.6;
    color+=vec3(0.65,0.8,1.0)*crack*(0.5+sparkle);
    float opacity=0.65+crack*0.25;
    color *= 0.78 + 0.22 * abs(dot(normal, normalize(vec3(0.4,0.85,0.3))));
    if (Params.x > 0.5) {
        float light = max(color.r, max(color.g, color.b));
        color = Tint.rgb * light;
    }
    finalColor=vec4(clamp(color*Params.w,0.0,1.0),clamp(Tint.a*opacity,0.0,1.0));
}
