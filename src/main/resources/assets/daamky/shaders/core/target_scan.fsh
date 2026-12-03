#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform Uniforms {
    mat4 InverseMvp;
    vec4 Screen;
    vec4 CenterBand;
    vec4 DirectionTime;
    vec4 FirstColor;
    vec4 SecondColor;
    vec4 Style;
};

uniform sampler2D TargetDepthSampler;
uniform sampler2D SceneDepthSampler;
layout(location = 0) out vec4 fragColor;

float grain(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float rawDepth = texelFetch(TargetDepthSampler, pixel, 0).r;
    float opacity = clamp(DirectionTime.w, 0.0, 1.0);
    if (rawDepth <= 0.0 || opacity <= 0.0) discard;
    vec2 uv = gl_FragCoord.xy * Screen.zw;
    vec4 surface = InverseMvp * vec4(uv * 2.0 - 1.0, (Style.w > 0.5 ? rawDepth : rawDepth * 2.0 - 1.0), 1.0);
    if (abs(surface.w) < 0.000001) discard;
    vec3 pos = surface.xyz / surface.w;
    if (any(isnan(pos)) || any(isinf(pos))) discard;

    if (Style.z < 0.5) {
        float sceneDepth = texelFetch(SceneDepthSampler, pixel, 0).r;
        if (sceneDepth > rawDepth && sceneDepth > 0.0) {
            vec4 scene = InverseMvp * vec4(uv * 2.0 - 1.0, (Style.w > 0.5 ? sceneDepth : sceneDepth * 2.0 - 1.0), 1.0);
            if (abs(scene.w) > 0.000001 && length(scene.xyz / scene.w) + 0.015 < length(pos)) discard;
        }
    }

    vec2 radial = pos.xz - CenterBand.xz;
    float theta = dot(radial, radial) > 0.00000001 ? atan(radial.y, radial.x) : 0.0;
    float phase = DirectionTime.z;
    // The donor's two small angular waves follow the actual captured surface.
    float wave = 0.03 * (sin(theta * 3.0 + phase * 13.0)
                      + 0.45 * sin(theta * 5.0 - phase * 17.0));
    float d = pos.y - (CenterBand.w + wave);
    float distance = abs(d);
    float aa = clamp(fwidth(d) * 0.7, 0.0015, 0.018);
    float core = 1.0 - smoothstep(max(0.0, 0.014 - aa), 0.02 + aa, distance);
    float hot = 1.0 - smoothstep(max(0.0, 0.005 - aa), 0.009 + aa, distance);
    float glow = Style.y > 0.5 ? exp(-distance / 0.12) * 0.6 : 0.0;
    float ambient = Style.y > 0.5 ? exp(-distance / 0.55) * 0.12 : 0.0;
    float behind = -d * DirectionTime.x;
    float trailLength = 0.5 * (0.25 + 0.75 * clamp(DirectionTime.y, 0.0, 1.0));
    float trail = behind > 0.0 ? (1.0 - clamp(behind / trailLength, 0.0, 1.0)) * 0.5 : 0.0;
    // Periodic grain motion avoids a jump when the animation clock wraps.
    vec2 grainOffset = vec2(sin(phase * 23.0), cos(phase * 19.0)) * 13.0;
    float dither = 0.75 + 0.5 * grain(gl_FragCoord.xy + grainOffset);
    float energy = core * 2.8 + hot * 1.6 + (glow + ambient + trail) * dither;
    float alpha = opacity * min(0.97, 1.0 - exp(-energy));
    float height = clamp((pos.y - CenterBand.y) / max(Style.x, 0.05), 0.0, 1.0);
    vec3 tint = mix(FirstColor.rgb, SecondColor.rgb, smoothstep(0.0, 1.0, height));
    vec3 highlight = mix(tint, vec3(1.0), 0.7);
    vec3 light = mix(tint, highlight, clamp(hot + core * 0.35, 0.0, 1.0));
    fragColor = vec4(clamp(light, 0.0, 1.0) * alpha, alpha);
}
