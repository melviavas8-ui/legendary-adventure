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
layout(location = 1) out vec4 tintColor;
layout(location = 2) out vec2 localPos;
layout(location = 3) flat out vec2 halfSize;
layout(location = 4) flat out float cornerRadius;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    texCoord = UV0;
    tintColor = Color;
    // UV1 = centered local coords, UV2 = quad size (both 1/8 px fixed-point),
    // LineWidth = corner radius in plain px.
    localPos = vec2(UV1) / UI_SIZE_SCALE;
    halfSize = vec2(UV2) / UI_SIZE_SCALE * 0.5;
    cornerRadius = LineWidth;
}
