#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
void main(){
    ivec2 p=ivec2(gl_FragCoord.xy),size=textureSize(Sampler0,0);
    // Every possible seed in the 16+8+4+2+1 flood is inside this conservative
    // tile band. Outside it the original algorithm necessarily returns empty.
    if(texelFetch(Sampler1,p/16,0).r<.5){fragColor=vec4(-1.);return;}
    vec2 nearest=vec2(-1.);float best=1e20;
    for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){
        ivec2 q=p+ivec2(x,y)*JUMP;
        if(any(lessThan(q,ivec2(0)))||any(greaterThanEqual(q,size)))continue;
        vec2 seed=texelFetch(Sampler0,q,0).rg;
        vec2 delta=seed-gl_FragCoord.xy;
        float distanceSquared=dot(delta,delta);
        if(seed.x>=0.&&distanceSquared<best){best=distanceSquared;nearest=seed;}
    }
    fragColor=vec4(nearest,0.,1.);
}
