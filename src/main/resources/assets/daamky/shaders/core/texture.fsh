#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <daamky:ui_common.glsl>
#include <daamky:ui_fragment.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord;
layout(location = 1) in vec4 tintColor;
layout(location = 2) in vec2 localPos;
layout(location = 3) flat in vec2 halfSize;
layout(location = 4) flat in float cornerRadius;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 sampled = texture(Sampler0, texCoord) * tintColor * ColorModulator;

    if (cornerRadius > 0.0 && halfSize.x > 0.0 && halfSize.y > 0.0) {
        float radius = min(cornerRadius, min(halfSize.x, halfSize.y));
        float dist = ui_roundedBoxSdfUniform(localPos, halfSize, radius);
        // Fade alpha only: scaling rgb as well would darken the AA rim.
        sampled.a *= ui_coverage(dist);
    }

    if (sampled.a <= 0.001) {
        discard;
    }
    fragColor = sampled;
}
