#version 330 core
#extension GL_ARB_separate_shader_objects : require

#include <daamky:stable_noise.glsl>
layout(location = 0) in vec2 uv;
layout(location = 1) flat in int kind;
layout(location = 2) in vec4 tint;
layout(location = 3) in float life;
layout(location = 4) in float seed;
layout(location = 0) out vec4 fragColor;
float hash(vec2 p) {
    return daamkyHash(p);
}
float noise(vec2 p) {
    vec2 i=floor(p), f=fract(p); f=f*f*(3-2*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);
}
float cloud(vec2 p) { return noise(p)*.57+noise(p*2.1+7.3)*.29+noise(p*4.3+3.1)*.14; }
float coverage(float d) { float aa=max(.006,fwidth(d)); return 1-smoothstep(-aa,aa,d); }
void main() {
    vec2 q=uv;
    vec3 rgb=tint.rgb;
    float alpha=0;
    bool emission=false;
    if (kind == 0) {
        // Wet, slightly asymmetric droplets; specular reflection is confined to the liquid.
        vec2 p=vec2(q.x*(1+.18*q.x),q.y*1.17);
        float d=length(p)-.66;
        alpha=coverage(d)*tint.a;
        vec3 n=normalize(vec3(p,sqrt(max(.01,.45-dot(p,p)))));
        float light=.28+.62*max(0,dot(n,normalize(vec3(-.35,.65,.9))));
        float gloss=pow(max(0,dot(n,normalize(vec3(-.35,.45,1)))),45);
        rgb=rgb*light+vec3(.7,.6,.56)*gloss*.65;
    } else if (kind == 1) {
        float core=exp(-dot(q*vec2(1.2,8),q*vec2(1.2,8))*3);
        float halo=exp(-dot(q*vec2(1.2,2.8),q*vec2(1.2,2.8))*2.4)*.32;
        rgb=mix(rgb,vec3(1,.97,.85),core*.85)*(core*1.7+halo)*tint.a;
        alpha=core*tint.a*.08; emission=true;
    } else if (kind == 2) {
        float d=max(dot(q,vec2(0,1)),max(dot(q,vec2(.866,-.5)),dot(q,vec2(-.866,-.5))))-.43;
        if (seed>.55) d=max(abs(q.x)*.9+abs(q.y)*.55-.66,abs(q.y)-.72);
        float edge=1-smoothstep(-.09,0,d);
        float facet=step(.0,q.x+.4*q.y)*.24+step(q.y,-.08)*.17;
        float crack=exp(-abs(q.y+.37*q.x)*100)*.35;
        rgb=mix(rgb*(.53+facet),vec3(.9,.98,1),clamp((1-edge)*.85+crack,0,1));
        alpha=coverage(d)*tint.a*(.58+(1-edge)*.27);
    } else if (kind == 3) {
        float n=cloud(q*2.8+seed*40+vec2(life*.8,-life*.5));
        float density=1-smoothstep(.17,.96,length(q)+(n-.5)*.38);
        alpha=density*(.55+.45*n)*tint.a;
        rgb*=.55+.45*n+.13*q.y;
    } else if (kind == 4) {
        float r=length(q);
        float core=exp(-r*r*26);
        float halo=exp(-r*r*5)*.38;
        rgb=(rgb*(core*.7+halo)+vec3(.9,.85,1)*core)*tint.a;
        alpha=core*tint.a*.06; emission=true;
    } else if (kind == 5) {
        float angle=atan(q.y,q.x);
        float radius=.55+.08*sin(angle*5+seed*31)+.055*sin(angle*9+seed*50);
        float d=length(q)-radius;
        for(int i=0;i<4;i++) {
            float a=seed*40+float(i)*2.4;
            vec2 offset=vec2(cos(a),sin(a))*(.65+hash(vec2(seed,float(i)))*.12);
            d=min(d,length(q-offset)-(.035+.045*hash(offset)));
        }
        alpha=coverage(d)*tint.a*(.78+.12*noise(q*21+seed));
        float gloss=exp(-dot((q-vec2(-.18,.17))*vec2(9,16),(q-vec2(-.18,.17))*vec2(9,16)))*(1-life)*.15;
        rgb=rgb*(.32-.13*life)+vec3(gloss);
    } else {
        float ring=exp(-pow((length(q)-.77)*31,2));
        rgb=(rgb+vec3(.28))*ring*tint.a*(1-life);
        alpha=ring*tint.a*.04; emission=true;
    }
    if (!emission) rgb*=alpha;
    if (max(max(rgb.r,rgb.g),max(rgb.b,alpha))<.001) discard;
    fragColor=vec4(rgb,alpha);
}
