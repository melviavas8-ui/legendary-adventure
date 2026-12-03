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

layout(location = 0) out vec2 quadUv;
layout(location = 1) out vec2 aspect;
layout(location = 2) out vec4 primaryColor;
layout(location = 3) flat out vec4 secondaryColor;
layout(location = 4) flat out float mode;
layout(location = 5) flat out float elapsed;
layout(location = 6) flat out float cornerRadius;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    quadUv = UV0;
    primaryColor = Color;
    secondaryColor = ui_unpackColor(UV1.x, UV1.y);
    // Position.z carries elapsed seconds; UV2.x the background mode index.
    elapsed = Position.z;
    mode = float(UV2.x);
    // Panel aspect ratio so the noise stays isotropic (no horizontal stretch).
    aspect = vec2(max(float(UV2.y) / UI_RADIUS_SCALE, 0.0001), 1.0);
    // LineWidth carries the corner radius normalized by panel height, so the
    // fill matches the panel's rounded shape at any size.
    cornerRadius = LineWidth;
}
