#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec3 local;
layout(location = 2) in vec3 viewPosition;
layout(location = 3) flat in vec3 faceNormal;
layout(location = 4) flat in vec4 tint;
layout(location = 5) flat in vec4 secondary;
layout(location = 6) flat in vec4 settings;
layout(location = 0) out vec4 fragColor;
void main() {
    int flags=int(settings.x+.5),style=flags&3;
    vec2 nearEdge=min(uv,1.-uv);
    vec2 pixel=max(fwidth(uv),vec2(.00001));
    vec2 distance=nearEdge/pixel;
    float edge=1.-smoothstep(settings.y*.5-.5,settings.y*.5+.5,min(distance.x,distance.y));
    if(style==1)edge*=1.-smoothstep(.235,.255,max(nearEdge.x,nearEdge.y));
    if(style==2) {
        float along=distance.x<distance.y?uv.y:uv.x;
        float rate=distance.x<distance.y?pixel.y:pixel.x;
        float repeats=max(2.,floor(1./(rate*12.)));
        float phase=fract(along*repeats);
        float aa=min(.15,fwidth(along*repeats));
        edge*=smoothstep(0.,aa,phase)*(1.-smoothstep(.62-aa,.62+aa,phase));
    }
    vec3 color=(flags&8)!=0?mix(secondary.rgb,tint.rgb,local.y*.5+.5):tint.rgb;
    float fill=settings.z*.5;
    float alpha=edge*.85+(1.-edge)*fill;
    if((flags&4)!=0) {
        vec3 viewDirection=normalize(-viewPosition);
        float facing=abs(dot(normalize(faceNormal),viewDirection));
        float rim=pow(1.-facing,3.);
        float edgeDistance=min(distance.x,distance.y);
        float innerLight=exp(-edgeDistance/max(2.,settings.y*2.5));

        // One restrained sweep per cycle, continuous across the six box faces.
        float cycle=mod(settings.w,5.5);
        float sweep=1.25-cycle*.85;
        float band=exp(-pow((local.y-sweep)/.13,2.));
        float envelope=smoothstep(0.,.35,cycle)*(1.-smoothstep(2.5,3.,cycle));
        float pulse=band*envelope;
        vec3 reflected=reflect(-viewDirection,normalize(faceNormal));
        float sheen=pow(max(dot(reflected,normalize(vec3(-.4,.8,.5))),0.),12.);
        vec3 highlight=mix(color,vec3(1.),.28);
        vec3 surface=color*(.42+.35*rim)+highlight*(sheen*.2+innerLight*.18+pulse*.16);
        vec3 outline=color*(.9+.2*rim)+highlight*pulse*.5;
        color=mix(surface,outline,edge);
        // Surface lighting remains controlled by Fill; disabling it keeps a hollow frame.
        float surfaceAlpha=fill*(.28+.48*rim+.25*innerLight+.12*sheen+.18*pulse);
        alpha=edge*(.9+.1*pulse)+(1.-edge)*surfaceAlpha;
    }
    alpha*=tint.a;
    if(alpha<.001)discard;
    fragColor=vec4(clamp(color,0.,1.),clamp(alpha,0.,1.));
}
