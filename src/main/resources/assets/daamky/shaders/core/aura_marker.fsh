#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;

uniform sampler2D texSampler;

layout(std140) uniform params {
    vec4 color;
};

void main() {
    vec4 sampleColor = texture(texSampler, uv);
    vec4 outputColor = sampleColor * color;
    if (outputColor.a < 0.01) {
        discard;
    }
    finalColor = outputColor;
}
