#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform HandsData { vec4 Motion; vec4 Tint; vec4 Screen; };
layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 fragColor;
float depthAt(ivec2 p,float center){
    float depth=texelFetch(Sampler1,clamp(p,ivec2(0),ivec2(Screen.xy)-1),0).r;
    return depth>.000001?depth:center;
}
void main(){
    ivec2 p=ivec2(gl_FragCoord.xy);
    vec4 scene=texelFetch(Sampler0,p,0);
    float depth=texelFetch(Sampler1,p,0).r;
    if(depth<=.000001){fragColor=scene;return;}
    vec2 gradient=vec2(depthAt(p+ivec2(1,0),depth)-depthAt(p-ivec2(1,0),depth),
                       depthAt(p+ivec2(0,1),depth)-depthAt(p-ivec2(0,1),depth));
    vec3 normal=normalize(vec3(gradient*Screen.y*3.,1.));
    float opacity=Screen.w;
    vec2 refraction=normal.xy*(1.5+opacity*3.)/Screen.xy;
    vec2 uv=clamp(texCoord+refraction,.5/Screen.xy,1.-.5/Screen.xy);
    vec3 background=texture(Sampler2,uv).rgb;
    float fresnel=pow(1.-normal.z,3.);
    float highlight=pow(max(0.,dot(normal,normalize(vec3(-.45,.55,1.)))),30.);
    vec3 glassTint=mix(vec3(.88,.94,1.),Tint.rgb,.16);
    vec3 glass=mix(background,glassTint,opacity*(.16+.5*fresnel));
    glass+=mix(vec3(1.),Tint.rgb,.12)*opacity*(highlight*.18+fresnel*.12);
    fragColor=vec4(glass,scene.a);
}
