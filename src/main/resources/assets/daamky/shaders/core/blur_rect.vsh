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

layout(location = 0) out vec2 localPos;
layout(location = 1) out vec2 screenUv;
layout(location = 2) out vec4 tintColor;
layout(location = 3) flat out vec2 halfSize;
layout(location = 4) flat out float cornerRadius;
layout(location = 5) flat out float overallAlpha;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    // Backdrop UV straight from clip space: works identically on OpenGL and
    // Vulkan backends (no gl_FragCoord origin assumptions).
    screenUv = gl_Position.xy / gl_Position.w * 0.5 + 0.5;
    localPos = UV0;
    tintColor = Color;
    halfSize = vec2(UV1) / UI_SIZE_SCALE * 0.5;
    cornerRadius = float(UV2.x) / UI_RADIUS_SCALE;
    overallAlpha = float(UV2.y & 255) / 255.0;
}
