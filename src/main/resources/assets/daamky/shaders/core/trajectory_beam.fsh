#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(std140) uniform TrajectoryUniforms { vec4 Style; };
layout(location = 0) out vec4 finalColor;
void main() {
    float d = abs(uv.y * 2.0 - 1.0);
    float aa = max(fwidth(d), .002);
    float core = 1.0 - smoothstep(.07 - aa, .07 + aa, d);
    float sheath = exp(-d*d*32.0);
    float halo = exp(-d*d*5.0) * (1.0 - smoothstep(.72, 1.0, d));
    float flow = .92 + .08 * sin(uv.x * 2.1 - Style.x * 2.8);
    vec3 light = mix(tint.rgb, vec3(1), .72) * core * .86;
    light += tint.rgb * (sheath*.30 + halo*.26*Style.y) * flow;
    float ignition = exp(-max(uv.x, 0.0)*9.0);
    light += mix(tint.rgb, vec3(1), .85) * ignition * (core*.55 + halo*.25*Style.y);
    finalColor = vec4(light * tint.a, 0);
}
