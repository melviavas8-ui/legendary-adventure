#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 2) in vec3 viewPosition;
layout(location = 0) out vec4 finalColor;
void main() {
    if(uv.x>1.5) {
        vec2 p=vec2(uv.x-2.5,uv.y-.5)*2.0;
        float radius=dot(p,p);
        float glow=exp(-radius*5.5)*(1.0-smoothstep(.15,1.0,radius))*tint.a;
        finalColor=vec4(vec3(1.0,.38,.63)*glow*.38,glow);
        return;
    }
    float side=abs(uv.x-.5)*2.0;
    // A small split at the wide tip gives the characteristic cherry-blossom notch.
    float notch=smoothstep(.91,.99,uv.y)*(1.0-smoothstep(.015,.16,abs(uv.x-.5)));
    float edge=1.0-smoothstep(.96,1.0,side);
    float alpha=tint.a*edge*(1.0-notch);
    if(alpha<.003)discard;
    vec3 pink=mix(vec3(.96,.30,.52),vec3(1.0,.84,.92),smoothstep(.04,.95,uv.y));
    float vein=exp(-pow((uv.x-.5)*70.0,2.0))*(1.0-uv.y);
    pink=mix(pink,vec3(1.0,.78,.86),vein*.35);
    pink*=.91+.09*(1.0-side*side);
    vec3 normal=normalize(cross(dFdx(viewPosition),dFdy(viewPosition)));
    float facing=abs(dot(normal,normalize(vec3(-.4,.8,.6))));
    pink*=.74+.26*facing;
    pink+=vec3(1.0,.82,.9)*pow(facing,18.0)*.1;
    finalColor=vec4(pink*tint.rgb,alpha);
}
