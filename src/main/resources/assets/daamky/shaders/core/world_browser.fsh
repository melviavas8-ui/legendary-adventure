#version 330 core
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D BrowserSampler;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = texture(BrowserSampler, texCoord);
}
