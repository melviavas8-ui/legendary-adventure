#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
void main(){
    ivec2 p=ivec2(gl_FragCoord.xy),size=textureSize(Sampler0,0);
    float occupied=0.;
#ifdef EXPAND_TILES
    // A maximum flood travel of 31 pixels spans at most two 16-pixel tiles.
    for(int y=-2;y<=2;y++)for(int x=-2;x<=2;x++){
        ivec2 q=clamp(p+ivec2(x,y),ivec2(0),size-1);
        occupied=max(occupied,texelFetch(Sampler0,q,0).r);
    }
#else
    ivec2 origin=p*16;
    for(int y=0;y<16;y++)for(int x=0;x<16;x++){
        ivec2 q=origin+ivec2(x,y);
        if(all(lessThan(q,size))&&texelFetch(Sampler0,q,0).r>=0.){
            fragColor=vec4(1.);return;
        }
    }
#endif
    fragColor=vec4(occupied);
}
