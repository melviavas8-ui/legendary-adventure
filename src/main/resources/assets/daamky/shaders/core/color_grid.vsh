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

layout(location = 0) out vec2 localPos;
layout(location = 1) out vec4 tintColor;
layout(location = 2) flat out vec2 rectSize;
layout(location = 3) flat out float cornerRadius;
layout(location = 4) flat out vec2 gridSize;
layout(location = 5) flat out vec4 highlightData;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    localPos = UV0;
    tintColor = Color;
    rectSize = vec2(UV1) / UI_SIZE_SCALE;
    cornerRadius = LineWidth;
    gridSize = vec2(float(UV2.y & 255), float((UV2.y >> 8) & 255));

    // Position.z packs (index + 1) pairs, 0 = no highlight; UV2.x packs the
    // ring thicknesses at 1/8 px.
    vec2 indices = ui_unpackDual12Raw(Position.z) - 1.0;
    vec2 thickness = vec2(float(UV2.x & 255), float((UV2.x >> 8) & 255)) / UI_SIZE_SCALE;
    highlightData = vec4(indices.x, thickness.x, indices.y, thickness.y);
}
