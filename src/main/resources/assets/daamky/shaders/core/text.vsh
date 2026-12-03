#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <daamky:ui_common.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;
layout(location = 6) in float LineWidth;

layout(location = 0) out vec2 texCoord;
layout(location = 1) out vec4 fillColor;
layout(location = 2) flat out vec4 outlineColor;
layout(location = 3) flat out float pxRange;
layout(location = 4) flat out float outlineSdf;
layout(location = 5) flat out float weightSdf;
layout(location = 6) flat out float sdfOnly;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    texCoord = UV0;
    fillColor = Color;
    outlineColor = ui_unpackColor(UV1.x, UV1.y);
    pxRange = float(UV2.x) / UI_RADIUS_SCALE;

    // Position.z = local px per SDF unit; converts px-domain effects
    // (outline thickness, synthetic weight) into distance-field units so
    // they stay correct under any pose/gui scaling.
    float localPxPerSdfUnit = max(Position.z, 0.0001);
    outlineSdf = LineWidth / localPxPerSdfUnit;
    weightSdf = Normal.x / localPxPerSdfUnit;
    sdfOnly = step(0.5, Normal.y);
}
