#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
layout(std140) uniform AmbienceUniforms {
    mat4 InverseVP;mat4 VP;vec4 Screen;vec4 Sky;vec4 Fog;vec4 Effects;vec4 FogEnd;vec4 WinterParams;vec4 CameraPos;vec4 Storm;vec4 Lightning;vec4 LightningFrame;vec4 HeightMap;vec4 RainWind;
};
layout(std140) uniform BlurDirection {vec4 Direction;};
float distanceAt(vec2 coord,float depth) {
    if(depth<.000001)return 100000;
    vec4 p=InverseVP*vec4(coord*2-1,Screen.w>.5 ? depth:depth*2-1,1);
    return length(p.xyz/p.w);
}
float distanceAtAlongAxis(vec4 base,vec4 axis,float delta,float depth) {
    if(depth<.000001)return 100000;
    float z=Screen.w>.5 ? depth:depth*2-1;
    vec4 p=base+axis*(2.0*delta)+InverseVP[2]*z;
    return length(p.xyz/p.w);
}
vec3 directionAt(vec2 coord) {
    vec4 p=InverseVP*vec4(coord*2-1,Screen.w>.5 ? .0001:-.9998,1);
    return normalize(p.xyz/p.w);
}
float hazeAt(float distance,float elevation,bool isSky) {
    // The far world and sky share one atmosphere, including its vertical falloff.
    float density=mix(3.2,.45,smoothstep(-.04,.85,elevation));
    float travel=isSky ? 1.0:min(distance/max(Fog.a,1),1.0);
    float haze=1-exp(-travel*travel*density);
    if(isSky && Storm.x>.001)haze*=mix(1.0,.18,Storm.x);
    return haze;
}
void main() {
    float depth=texture(DepthSampler,uv).r;
    float distance=distanceAt(uv,depth);
    vec3 ray=directionAt(uv);
    bool isSky=depth<.000001 || (Storm.x>.001 && ray.y>.06 && distance>96.0);
    vec3 color=texture(SceneSampler,uv).rgb;
    // Radius is measured at 1080p so changing resolution does not change the look.
    float radius=Effects.x*4.0/(Screen.y*1080.0);
    // Blur is distance-based only. Sky elevation changes fog color density, never focus.
    float blurAmount=isSky ? mix(1.0,.6,Storm.x):smoothstep(.02,.45,distance/max(Fog.a,1));
    if(isSky && Storm.x>.001) {
        float highlight=max(max(color.r,color.g),color.b);
        blurAmount*=1.0-smoothstep(.95,1.3,highlight)*.8;
    }
    if(radius>.01 && blurAmount>.001) {
        vec3 sum=vec3(0);float total=0;
        bool horizontal=Direction.x>.5;
        vec4 sampleBase=InverseVP*vec4(uv*2.0-1.0,0.0,1.0);
        vec4 sampleAxis=horizontal ? InverseVP[0]:InverseVP[1];
        // Sample at roughly one pixel intervals; extra subpixel taps add little
        // detail but multiply full-screen depth reconstruction work.
        int taps=int(clamp(ceil(radius),8.0,isSky && Storm.x>.001 ? 16.0:32.0));
        for(int i=-taps;i<=taps;i++) {
            float offset=float(i)/float(taps);
            vec2 coord=clamp(uv+Direction.xy*Screen.xy*radius*offset,Screen.xy*.5,vec2(1)-Screen.xy*.5);
            float otherDepth=texture(DepthSampler,coord).r;
            float delta=horizontal ? coord.x-uv.x:coord.y-uv.y;
            float otherDistance=distanceAtAlongAxis(sampleBase,sampleAxis,delta,otherDepth);
            // Only exclude nearby foreground; depth differences within the fog must not
            // selectively sharpen individual blocks or terrain slopes.
            float foregroundLimit=max(1.0,min(distance,Fog.a*.45)*.35);
            float edge=smoothstep(foregroundLimit*.4,foregroundLimit,otherDistance);
            float weight=exp(-offset*offset*4.5)*edge;
            sum+=texture(SceneSampler,coord).rgb*weight;total+=weight;
        }
        color=mix(color,sum/max(total,.0001),blurAmount);
    }
    if(Direction.y>.5) {
        float haze=hazeAt(distance,ray.y,isSky);
        vec3 fogColor=Fog.rgb;
        if(FogEnd.a>.5) {
            float blend=FogEnd.a<1.5 ? smoothstep(-.22,.65,ray.y)
                    : (isSky ? 1.0:smoothstep(.15,1.0,distance/max(Fog.a,1)));
            fogColor=mix(Fog.rgb,FogEnd.rgb,blend);
        }
        color=mix(color,fogColor,haze);
    }
    finalColor=vec4(color,1);
}
