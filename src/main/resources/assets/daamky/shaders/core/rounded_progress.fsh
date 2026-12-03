#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <daamky:ui_common.glsl>
#include <daamky:ui_fragment.glsl>

layout(location = 0) in vec4 tintColor;
layout(location = 1) in vec2 localPos;
layout(location = 2) flat in vec2 halfSize;
layout(location = 3) flat in vec2 borderParams;
layout(location = 4) flat in float cornerRadius;

layout(location = 0) out vec4 fragColor;

float clockwiseDistance(vec2 point, vec2 size, float radius) {
    float straightW = size.x - 2.0 * radius;
    float straightH = size.y - 2.0 * radius;
    float quarter = 0.5 * 3.14159265359 * radius;
    float topHalf = straightW * 0.5;
    float x = point.x;
    float y = point.y;

    if (x >= size.x - radius && y <= radius) {
        float angle = atan(y - radius, x - (size.x - radius));
        return topHalf + (angle + 0.5 * 3.14159265359) * radius;
    }
    if (x >= size.x - radius && y < size.y - radius) {
        return topHalf + quarter + (y - radius);
    }
    if (x >= size.x - radius && y >= size.y - radius) {
        float angle = atan(y - (size.y - radius), x - (size.x - radius));
        return topHalf + quarter + straightH + angle * radius;
    }
    if (y >= size.y - radius && x > radius) {
        return topHalf + 2.0 * quarter + straightH + (size.x - radius - x);
    }
    if (x <= radius && y >= size.y - radius) {
        float angle = atan(y - (size.y - radius), x - radius);
        return topHalf + 2.0 * quarter + straightH + straightW
             + (angle - 0.5 * 3.14159265359) * radius;
    }
    if (x <= radius && y > radius) {
        return topHalf + 3.0 * quarter + straightH + straightW
             + (size.y - radius - y);
    }
    if (x <= radius && y <= radius) {
        float angle = atan(y - radius, x - radius);
        if (angle < 0.0) angle += 2.0 * 3.14159265359;
        return topHalf + 3.0 * quarter + 2.0 * straightH + straightW
             + (angle - 3.14159265359) * radius;
    }

    float perimeter = 2.0 * (straightW + straightH) + 2.0 * 3.14159265359 * radius;
    if (x <= size.x * 0.5) {
        return perimeter - (size.x * 0.5 - x);
    }
    return x - size.x * 0.5;
}

void main() {
    float thickness = borderParams.x;
    float progress = clamp(borderParams.y, 0.0, 1.0);
    float radius = min(cornerRadius, min(halfSize.x, halfSize.y));
    float borderDistance = abs(ui_roundedBoxSdfUniform(localPos, halfSize, radius)) - thickness * 0.5;
    float borderCoverage = ui_coverage(borderDistance);

    vec2 size = halfSize * 2.0;
    vec2 point = clamp(localPos + halfSize, vec2(0.0), size);
    float perimeter = 2.0 * (size.x + size.y - 4.0 * radius)
                    + 2.0 * 3.14159265359 * radius;
    float pathDistance = clockwiseDistance(point, size, radius);
    float threshold = perimeter * (1.0 - progress);
    float progressCoverage = progress >= 0.9999 ? 1.0 : ui_coverage(threshold - pathDistance);

    vec4 color = tintColor * ColorModulator;
    color.a *= borderCoverage * progressCoverage;
    if (color.a <= 0.001) discard;
    fragColor = color;
}
