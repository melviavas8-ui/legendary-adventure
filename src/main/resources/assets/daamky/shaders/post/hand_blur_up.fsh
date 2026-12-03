#version 330 core
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;

uniform sampler2D CurrentInput;

layout(std140) uniform HandBlurUniforms {
    vec2 TexelSize;
    float Offset;
    float AlphaMultiplier;
};

void main() {
    vec2 delta = TexelSize * Offset;
    vec4 color = vec4(0.0);
    color += texture(CurrentInput, uv + vec2(-delta.x, 0.0));
    color += texture(CurrentInput, uv + vec2(delta.x, 0.0));
    color += texture(CurrentInput, uv + vec2(0.0, -delta.y));
    color += texture(CurrentInput, uv + vec2(0.0, delta.y));
    color += texture(CurrentInput, uv + vec2(-delta.x, -delta.y)) * 2.0;
    color += texture(CurrentInput, uv + vec2(delta.x, -delta.y)) * 2.0;
    color += texture(CurrentInput, uv + vec2(-delta.x, delta.y)) * 2.0;
    color += texture(CurrentInput, uv + vec2(delta.x, delta.y)) * 2.0;
    color *= 1.0 / 12.0;
    finalColor = vec4(color.rgb, color.a * AlphaMultiplier);
}
