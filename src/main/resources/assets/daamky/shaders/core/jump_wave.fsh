#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;
uniform sampler2D SceneSampler;
layout(std140) uniform JumpWaveUniforms {vec4 params;vec4 crestColor;};
void main(){
    vec2 p=(uv-.5)*2.;float r=length(p),fade=params.z;
    if(r>.98 || fade<.001)discard;
    float a=atan(p.y,p.x),time=params.x*5.;
    float radius=max(.02,params.x*.68);
    float flow=sin(a*5.+time)*.009+sin(a*9.-time*1.3)*.005;
    float edge=r-radius;
    float aa=max(fwidth(r),.001);
    float core=1.-smoothstep(.0025,.0025+aa,abs(edge));
    float filament=exp(-abs(edge-flow)*160.);
    float halo=exp(-abs(edge)*34.);
    float mist=exp(-abs(edge-flow*2.)*15.);
    float wisps=pow(.5+.5*sin(a*7.+time+sin(a*3.-time)),3.);
    float inner=exp(-abs(edge+.035)*90.)*(.35+.65*wisps);
    float envelope=1.-smoothstep(.83,.98,r);
    float energy=(core*.82+filament*.24+halo*.33+inner*.18+mist*wisps*.14)*params.y;
    float glowAlpha=clamp(energy*fade*envelope*crestColor.a,0.,.95);
    vec3 tint=mix(crestColor.rgb,vec3(1.),core*.28);
    // A shallow Gaussian ridge bends inward and outward on opposite sides.
    float width=.11;
    float q=edge/width;
    float band=exp(-q*q*.5)*envelope;
    float slope=q*band;
    vec2 radial=p/max(r,.0001);
    vec2 localShift=radial*slope*min(params.w,3.)*.06*sqrt(clamp(fade,0.,1.));
    // Invert the local UV derivatives: displacement follows the ground perspective.
    vec2 dx=dFdx(p),dy=dFdy(p);
    float determinant=dx.x*dy.y-dy.x*dx.y;
    vec2 pixelShift=vec2(0);
    if(abs(determinant)>.00000001)
        pixelShift=vec2(dy.y*localShift.x-dy.x*localShift.y,-dx.y*localShift.x+dx.x*localShift.y)/determinant;
    float magnitude=length(pixelShift);
    pixelShift*=min(1.,48./max(magnitude,.0001));
    vec2 screenSize=vec2(textureSize(SceneSampler,0));
    vec2 screen=gl_FragCoord.xy/screenSize;
    vec2 offset=pixelShift/screenSize;
    // Fade refraction near screen edges rather than dragging their last texel out.
    float border=min(min(screen.x,screen.y),min(1.-screen.x,1.-screen.y));
    offset*=smoothstep(0.,.035,border);
    vec3 refracted=texture(SceneSampler,clamp(screen+offset,.5/screenSize,1.-.5/screenSize)).rgb;
    if(glowAlpha<.002 && length(pixelShift)<.02)discard;
    // One refracted scene, not a translucent duplicate of the original pattern.
    finalColor=vec4(refracted+tint*glowAlpha*.8,1.);
}
