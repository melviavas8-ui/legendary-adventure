#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;
uniform sampler2D MaskSampler;
layout(std140) uniform HandFillUniforms { vec4 FillColor; vec4 FillParams; };
void main() {
    float mask=texture(MaskSampler,uv).a;
    if(mask<.01)discard;
    vec2 p=uv*vec2(5.,8.);
    float t=FillParams.x*.55;
    float warp=sin(p.x*1.4+t)*.65+sin(p.y*.8-p.x*.6-t*.7)*.42;
    float wave=p.y*1.5+p.x*.75+warp-t;
    float curtain=.5+.5*sin(wave);
    float ribbon=pow(.5+.5*cos(wave*2.7+sin(p.x-t)),12.);
    float shimmer=pow(.5+.5*sin(p.x*5.+p.y*2.-t*1.4),24.)*ribbon;
    vec3 cool=FillColor.rgb*.55;
    vec3 warm=mix(FillColor.rgb,vec3(1.),.28);
    vec3 color=mix(cool,warm,curtain)*(.4+.55*curtain);
    color+=mix(FillColor.rgb,vec3(1.),.7)*(ribbon*.75+shimmer*.3);
    finalColor=vec4(clamp(color,0.,1.),mask*FillColor.a);
}
