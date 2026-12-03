#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(std140) uniform TrajectoryUniforms { vec4 Style; };
layout(location = 0) out vec4 finalColor;
void main() {
    vec2 p = uv*2.0-1.0;
    float r = length(p), angle = atan(p.y,p.x);
    float aa = max(fwidth(r),.002);
    float d = abs(r-.61);
    float ring = 1.0-smoothstep(.018-aa,.018+aa,d);
    float sweep = pow(.5+.5*cos(angle-Style.x*3.2),7.0);
    float halo = exp(-d*d*170.0);
    vec3 light = tint.rgb*(ring*(.55+.45*sweep)+halo*.18*Style.y);
    light += mix(tint.rgb,vec3(1),.85)*ring*sweep*.65;
    // Empty centre keeps the actual projectile visible inside its moving marker.
    finalColor=vec4(light*tint.a,0);
}
