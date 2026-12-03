#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 0) out vec4 finalColor;

uniform sampler2D BloomSampler;

layout(std140) uniform WorldParticleUniforms {
    vec4 params; // x = brightness multiplier
};

// Plain textured additive sprite, same light model as the old client's ghost shader:
// added light = texel * tint.rgb * tint.a, no white-hot core remapping.
void main() {
    vec4 texel = texture(BloomSampler, uv);
    float coverage = texel.a * tint.a;
    if (coverage <= 0.002) {
        discard;
    }
    finalColor = vec4(texel.rgb * tint.rgb * coverage * params.x, coverage);
}
