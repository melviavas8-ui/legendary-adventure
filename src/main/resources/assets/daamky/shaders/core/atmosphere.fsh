#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 2) in vec3 faceNormal;
layout(location = 3) flat in int kind;
layout(location = 4) in float seed;
layout(location = 5) in float viewDepth;
layout(location = 0) out vec4 finalColor;
uniform sampler2D DepthSampler;
layout(std140) uniform AtmosphereUniforms { vec4 Global; vec4 Softness; mat4 View; mat4 InverseProjection; };
void main() {
    float depth=texture(DepthSampler,gl_FragCoord.xy/Global.zw).r;
    float difference=gl_FragCoord.z-depth;
    if(depth>0.000001 && difference<-.000001)discard;
    if(kind==6) {
        if(depth<0.000001)discard;
        vec2 screen=gl_FragCoord.xy/Global.zw;
        vec4 surface=InverseProjection*vec4(screen*2-1,Softness.y>.5?depth:depth*2-1,1);
        float separation=abs(surface.z/surface.w-viewDepth);
        float contact=1-smoothstep(.035,.18,separation);
        float r2=dot(uv,uv);
        float falloff=exp(-r2*3.5)*(1-smoothstep(.55,1.0,r2));
        float energy=min(.24,falloff*contact*tint.a*.6);
        if(energy<.001)discard;
        finalColor=vec4(tint.rgb*energy,energy*.65);
        return;
    }
    float soft=depth<.000001 ? 1:smoothstep(0,Softness.x,max(difference,0));
    float light=Global.y;
    if(Softness.z>.5) {
        // Keep the particle and ribbon cores, with ordinary alpha blending.
        float distance=(kind==3 ? abs(uv.y):length(uv))-.24;
        if(kind==4)distance=abs(length(uv)-.85)-.025;
        if(kind==5 || kind==9)distance=min(abs(uv.x),abs(uv.y))-.035;
        if(kind==7)distance=abs(uv.x)+abs(uv.y)-.62;
        if(kind==8) {
            float angle=atan(uv.y,uv.x);
            float warp=.022*sin(angle*7-Global.x*5)+.012*sin(angle*13+Global.x*3);
            distance=abs(length(uv)-.73-warp)-.025;
        }
        float aa=max(fwidth(distance),.001);
        float alpha=(1-smoothstep(-aa,aa,distance))*tint.a*soft;
        if(alpha<.004)discard;
        finalColor=vec4(tint.rgb*alpha,alpha);
        return;
    }
    if(kind==7) {
        float diamond=abs(uv.x)+abs(uv.y);
        float aa=max(fwidth(diamond),.025);
        float core=1-smoothstep(.62-aa,.62+aa,diamond);
        float halo=exp(-dot(uv,uv)*.75)*light;
        float extent=1+light*2.5;
        float envelope=1-smoothstep(extent*.7,extent,max(abs(uv.x),abs(uv.y)));
        float opacity=tint.a*soft*envelope;
        vec3 energy=mix(tint.rgb,vec3(1,.97,.86),.65)*core*1.3+tint.rgb*halo*.65;
        finalColor=vec4(energy*opacity,(core*.4+halo*.06)*opacity);return;
    }
    if(kind==8) {
        float r=length(uv),angle=atan(uv.y,uv.x);
        float warp=.022*sin(angle*7-Global.x*5)+.012*sin(angle*13+Global.x*3);
        float rim=exp(-pow((r-.73-warp)*40,2));
        float filaments=.55+.45*sin(angle*3-Global.x*2);
        float halo=exp(-pow((r-.73)*6,2))*.55*light;
        float inner=(1-smoothstep(.15,.72,r))*.38;
        float opacity=tint.a*soft;
        vec3 energy=tint.rgb*(rim*(.55+filaments*.35)+halo);
        energy+=mix(tint.rgb,vec3(.6,.9,1),.5)*pow(rim,3)*filaments*.35;
        finalColor=vec4(energy*opacity,(inner+rim*.35+halo*.1)*opacity);return;
    }
    if(kind==9) {
        float r2=dot(uv,uv);
        float star=(exp(-abs(uv.x)*20)+exp(-abs(uv.y)*20))*exp(-r2*6);
        float core=star*.55+exp(-r2*14);
        float halo=exp(-r2*.8)*light*.65;
        float extent=1+light*2.5;
        float envelope=1-smoothstep(extent*.7,extent,length(uv));
        float opacity=tint.a*soft*envelope;
        vec3 energy=mix(tint.rgb,vec3(.85,.95,1),.65)*core+tint.rgb*halo;
        finalColor=vec4(energy*opacity,(core*.25+halo*.06)*opacity);return;
    }
    if(kind==4) {
        float radius=length(uv);
        float ring=exp(-pow((radius-.85)*45,2));
        float halo=exp(-pow((radius-.85)*12,2))*.3*light;
        float energy=(ring+halo)*tint.a;
        finalColor=vec4(tint.rgb*energy,energy*.35);
        return;
    }
    if(kind==5) {
        float rays=exp(-abs(uv.x)*40)+exp(-abs(uv.y)*40);
        float energy=(exp(-dot(uv,uv)*4)+rays*.3)*exp(-length(uv))*tint.a;
        finalColor=vec4(tint.rgb*energy,energy*.1);return;
    }
    float r=kind==3 ? abs(uv.y):length(uv);
    float extent=1+light*2.5;
    float envelope=1-smoothstep(extent*.75,extent,r);
    float core=exp(-r*r*24);
    float inner=exp(-r*r*4.5);
    float halo=exp(-r*r*.75)*light*.24;
    float pulse=.85+.15*sin(Global.x*(1.1+seed)+seed*37);
    vec3 energy=mix(tint.rgb,vec3(1),core*.7)*core*1.4+tint.rgb*(inner*.48+halo*2.2);
    float opacity=tint.a*soft*envelope;
    if(opacity*(core+inner+halo)<.001)discard;
    finalColor=vec4(energy*opacity*pulse,(core*.16+inner*.10+halo*.025)*opacity);
}
