#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
layout(std140) uniform GlassBlurData { vec4 Blur; };
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
void main(){
    // Both passes use full-screen pixel units, even though the intermediate
    // textures are half size. This keeps horizontal and vertical softness equal.
#ifdef HORIZONTAL
    vec2 delta=vec2(Blur.z/Blur.x,0.);
#else
    vec2 delta=vec2(0.,Blur.z/Blur.y);
#endif
    vec2 margin=.5/vec2(textureSize(Sampler0,0));
    vec3 sum=vec3(0.);float weights=0.;
    for(int i=-6;i<=6;i++){
        float weight=exp(-float(i*i)/12.5);
        sum+=texture(Sampler0,clamp(texCoord+delta*float(i),margin,1.-margin)).rgb*weight;
        weights+=weight;
    }
    fragColor=vec4(sum/weights,1.);
}
