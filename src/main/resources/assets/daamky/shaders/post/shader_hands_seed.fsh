#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
float mask(ivec2 p) {
    // Clamp so a hand leaving the viewport does not create a glowing screen border.
    p=clamp(p,ivec2(0),textureSize(Sampler0,0)-1);
    return step(.000001,texelFetch(Sampler0,p,0).r);
}
void main() {
    ivec2 p=ivec2(gl_FragCoord.xy);
    float inside=mask(p);
    if(inside<.5){
#ifdef PACKED_DISTANCE
        fragColor=vec4(-1.);
#else
        fragColor=vec4(0.);
#endif
        return;
    }
    vec2 gradient=vec2(mask(p+ivec2(1,0))-mask(p-ivec2(1,0)),
                       mask(p+ivec2(0,1))-mask(p-ivec2(0,1)));
    // Seed the silhouette only, ignoring depth discontinuities within the hands/items.
    float slope=length(gradient);
    if(slope<.01) {
#ifdef PACKED_DISTANCE
        fragColor=vec4(-1.);
#else
        fragColor=vec4(0.);
#endif
        return;
    }
    fragColor=vec4(gl_FragCoord.xy-gradient/slope*.5,1.,1.);
}
