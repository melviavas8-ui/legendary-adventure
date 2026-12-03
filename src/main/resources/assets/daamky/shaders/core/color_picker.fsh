#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
#include <daamky:ui_fragment.glsl>
layout(location = 0) in vec2 quadUv;
layout(location = 1) in vec2 aspect;
layout(location = 2) in vec4 primaryColor;
layout(location = 4) flat in float mode;
layout(location = 3) flat in vec4 secondaryColor;
layout(location = 5) flat in float elapsed;
layout(location = 6) flat in float cornerRadius;
layout(location = 0) out vec4 fragColor;
vec3 hueRgb(float hue) {
    return clamp(abs(fract(hue+vec3(0,2.0/3.0,1.0/3.0))*6-3)-1,0,1);
}
void main() {
    if(mode>3.5){
        vec2 p=quadUv-.5;
        float sweep=clamp(elapsed,0.,1.)*6.28318530718;
        float angle=mod(atan(-p.x,-p.y)+6.28318530718,6.28318530718);
        float distance=abs(length(p)-.46)-cornerRadius;
        if(elapsed<.999999 && angle>sweep){
            vec2 end=vec2(-sin(sweep),-cos(sweep))*.46;
            distance=min(length(p-vec2(0,-.46)),length(p-end))-cornerRadius;
        }
        float coverage=elapsed<=0.?0.:ui_coverage(distance);
        fragColor=vec4(primaryColor.rgb*ColorModulator.rgb,primaryColor.a*ColorModulator.a*coverage);
        return;
    }
    if(mode>2.5) {
        float radial=length(quadUv-.5);
        float ring=ui_coverage(radial-.35);
        float core=ui_coverage(radial-.215);
        float shadow=(1-smoothstep(.32,.5,radial))*.48;
        float alpha=ring+shadow*(1-ring);
        vec3 rgb=mix(vec3(1),secondaryColor.rgb,core)*ring/max(alpha,.0001);
        fragColor=vec4(rgb*ColorModulator.rgb,alpha*primaryColor.a*ColorModulator.a);
        return;
    }
    vec2 q=abs((quadUv-.5)*aspect)-aspect*.5+cornerRadius;
    float distance=length(max(q,0))+min(max(q.x,q.y),0)-cornerRadius;
    float coverage=ui_coverage(distance);
    vec3 rgb=mode>.5 ? hueRgb(quadUv.x):mix(vec3(1),hueRgb(elapsed),quadUv.x)*(1-quadUv.y);
    if(mode>1.5) {
        vec2 tile=floor(quadUv*aspect*2);
        float checker=mod(tile.x+tile.y,2);
        rgb=mix(vec3(mix(.22,.40,checker)),secondaryColor.rgb,quadUv.x);
    }
    fragColor=vec4(rgb*ColorModulator.rgb,primaryColor.a*ColorModulator.a*coverage);
}
