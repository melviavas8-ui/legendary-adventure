#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
layout(std140) uniform TrailData { vec4 Motion; vec4 Tint; vec4 Screen; };
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
void main(){
    float history=texture(Sampler0,texCoord).r*Motion.y;
    float hand=step(.000001,texture(Sampler1,texCoord).r)*Motion.z;
    fragColor=vec4(max(history,hand));
}
