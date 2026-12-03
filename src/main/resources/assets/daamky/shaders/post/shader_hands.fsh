#version 330 core
#extension GL_ARB_separate_shader_objects : require
#include <daamky:stable_noise.glsl>
layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;
uniform sampler2D BlurredSampler;
uniform sampler2D MaskSampler;
layout(std140) uniform HandCompositeUniforms { vec4 FlameColor; float Time; };
float hash21(vec2 p){return daamkyHash(p);} float vnoise(vec2 p){vec2 i=floor(p),f=fract(p);vec2 u=f*f*(3.0-2.0*f);return mix(mix(hash21(i),hash21(i+vec2(1,0)),u.x),mix(hash21(i+vec2(0,1)),hash21(i+vec2(1,1)),u.x),u.y);}
void main(){float maskAlpha=texture(MaskSampler,uv).a;if(maskAlpha>.85)discard;vec2 t=1.0/vec2(textureSize(BlurredSampler,0));float field=texture(BlurredSampler,uv).a*.5+texture(BlurredSampler,uv+vec2(t.x,0)).a*.125+texture(BlurredSampler,uv-vec2(t.x,0)).a*.125+texture(BlurredSampler,uv+vec2(0,t.y)).a*.125+texture(BlurredSampler,uv-vec2(0,t.y)).a*.125;if(field<.004)discard;float glow=clamp(field,0,1);float flicker=.92+.08*vnoise(vec2(Time*3,uv.x*9));vec3 c=FlameColor.rgb*(1+glow*.5);finalColor=vec4(c,clamp(glow*FlameColor.a*flicker,0,1));}
