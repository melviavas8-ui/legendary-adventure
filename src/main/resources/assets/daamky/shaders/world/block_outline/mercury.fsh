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
    vec2 v=q*6.0;
    v+=vec2(sin(v.y+t*0.7),cos(v.x-t*0.5))*0.9;
    float pool=sin(v.x+sin(v.y*1.3))+cos(v.y+cos(v.x*1.1+t*0.3));
    float channel=abs(sin(pool*3.0-t*0.35));
    float silver=pow(1.0-channel,8.0);
    float sheen=0.5+0.5*sin(pool*2.0+t*0.5);
    vec3 color=mix(vec3(0.025,0.05,0.1),vec3(0.2,0.48,0.55),sheen);
    color+=vec3(0.65,0.92,1.0)*silver;
    float opacity=0.78;
    color *= 0.78 + 0.22 * abs(dot(normal, normalize(vec3(0.4,0.85,0.3))));
    if (Params.x > 0.5) {
        float light = max(color.r, max(color.g, color.b));
        color = Tint.rgb * light;
    }
    finalColor=vec4(clamp(color*Params.w,0.0,1.0),clamp(Tint.a*opacity,0.0,1.0));
}
