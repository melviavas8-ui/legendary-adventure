#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;
uniform sampler2D CurrentSampler;
uniform sampler2D DepthSampler;
layout(std140) uniform MotionBlurUniforms { vec2 Velocity; float TapCount; };
void main() {
 int taps=int(TapCount+0.5); vec4 base=texture(CurrentSampler,uv); if(taps<2){finalColor=base;return;}
 float centerDepth=texture(DepthSampler,uv).r; int pairs=max((taps-1)/2,1); vec3 acc=base.rgb*1.8; float total=1.8;
 for(int i=1;i<8;i++){if(i>pairs)break; float progress=float(i)/float(pairs); float falloff=pow(1.0-progress,1.35)*0.82; vec2 offset=Velocity*progress;
  vec2 p=clamp(uv+offset,vec2(.001),vec2(.999)); float d=texture(DepthSampler,p).r; float w=falloff*(1.0-smoothstep(.0012,.018,abs(d-centerDepth))); acc+=texture(CurrentSampler,p).rgb*w; total+=w;
  vec2 n=clamp(uv-offset,vec2(.001),vec2(.999)); d=texture(DepthSampler,n).r; w=falloff*(1.0-smoothstep(.0012,.018,abs(d-centerDepth))); acc+=texture(CurrentSampler,n).rgb*w; total+=w; }
 finalColor=vec4(acc/total,base.a);
}
