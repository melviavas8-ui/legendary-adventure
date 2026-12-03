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
layout(location = 1) out vec4 fillColor;
layout(location = 2) flat out vec2 halfSize;
layout(location = 3) flat out vec4 cornerRadii;
layout(location = 4) flat out vec4 effectColor;
layout(location = 5) flat out float effectValue;
layout(location = 6) flat out float shadowMode;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);

    // UV0 is centered on the rect: corners sit at +-(halfSize + shadow spread).
    localPos = UV0;
    fillColor = Color;
    halfSize = vec2(UV1) / UI_SIZE_SCALE * 0.5;

    // Radii: TL/TR ride full 15-bit shorts, BR/BL share one dual12 float.
    vec2 bottomRadii = ui_unpackDual12(LineWidth);
    cornerRadii = vec4(float(UV2.x) / UI_RADIUS_SCALE, float(UV2.y) / UI_RADIUS_SCALE, bottomRadii.x, bottomRadii.y);

    // Position.z carries mode | border-or-blur value | effect alpha.
    vec3 packedZ = ui_unpackZ(Position.z);
    shadowMode = packedZ.x;
    effectValue = packedZ.y;
    effectColor = vec4(Normal * 0.5 + 0.5, packedZ.z);
}
