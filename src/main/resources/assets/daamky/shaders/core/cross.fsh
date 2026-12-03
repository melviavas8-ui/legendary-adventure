#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
#include <daamky:ui_fragment.glsl>

layout(location = 0) in vec2 localPos;
layout(location = 1) in vec4 fillColor;
layout(location = 3) flat in vec4 cornerRadii;
layout(location = 5) flat in float effectValue;
layout(location = 0) out vec4 fragColor;

void main() {
    // Folding both axes evaluates the union of the two diagonal capsules.
    vec2 p = abs(localPos);
    // Tiny HUD scales still need one physical pixel for each diagonal.
    float pixel = max(length(dFdx(localPos)), length(dFdy(localPos)));
    float halfStroke = max(effectValue * 0.5, pixel * 0.5);
    float end = max(0.0, cornerRadii.x - halfStroke);
    float along = clamp((p.x + p.y) * 0.5, 0.0, end);
    float distanceToCross = length(p - vec2(along)) - halfStroke;
    float coverage = ui_coverage(distanceToCross);
    if (coverage <= 0.0) discard;
    fragColor = fillColor * ColorModulator;
    fragColor.a *= coverage;
}
