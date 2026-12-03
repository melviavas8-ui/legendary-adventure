#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
layout(std140) uniform MaskData { vec4 Selection; };
layout(location=0) in vec2 texCoord;
layout(location=0) out float fragDepth;
void main(){
    ivec2 p=ivec2(gl_FragCoord.xy);
    bool right=gl_FragCoord.x>=Selection.x*.5;
    fragDepth=(right==(Selection.y>.5))?texelFetch(Sampler0,p,0).r:0.;
}
