#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>

uniform sampler2D Sampler2;
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

layout(location = 0) out vec3 eyePosition;
layout(location = 1) out vec3 eyeNormal;
layout(location = 2) out vec4 materialColor;
layout(location = 3) out vec2 materialUV;
layout(location = 4) out vec3 illumination;
void main(){
    vec4 position=ModelViewMat*vec4(Position,1.0);
    gl_Position=ProjMat*position;
    eyePosition=position.xyz;
    eyeNormal=mat3(ModelViewMat)*Normal;
    materialColor=Color;
    materialUV=UV0;
    illumination=sample_lightmap(Sampler2,UV2).rgb;
}
