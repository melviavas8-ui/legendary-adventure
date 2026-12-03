#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 1) in vec4 tint;
layout(location = 0) in vec2 uv;
// uv.x: signed pixel distance from the centre line, uv.y: half-width in pixels.
#define edgePx uv.x
#define halfPx uv.y

layout(location = 0) out vec4 fragColor;

void main() {
    float d = abs(edgePx);
    float h = max(halfPx, 0.001);
    float coverage = clamp(h - d + 0.5, 0.0, 1.0);
    if (coverage <= 0.0) {
        discard;
    }
    float n = clamp(d / h, 0.0, 1.0);

    // White-hot filament: stays a pixel or two wide no matter how fat the strip is.
    float sigma = clamp(h * 0.26, 0.65, 2.0);
    float filament = exp(-(d * d) / (2.0 * sigma * sigma));

    // Plasma sheath with a faint ionised rim, which gives the bolt a tube-like edge.
    float sheath = pow(1.0 - n, 1.4);
    float rim = exp(-pow((n - 0.6) / 0.13, 2.0)) * 0.24;

    float luma = dot(tint.rgb, vec3(0.299, 0.587, 0.114));
    vec3 vivid = clamp(tint.rgb + (tint.rgb - vec3(luma)) * 0.35, 0.0, 1.0);
    vec3 color = mix(vivid, vec3(1.0), filament * 0.85) + vivid * rim;

    float alpha = clamp((filament * 1.25 + sheath * 0.55 + rim) * coverage * tint.a, 0.0, 1.0);
    if (alpha <= 0.003) {
        discard;
    }
    fragColor = vec4(min(color, vec3(1.0)), alpha);
}
