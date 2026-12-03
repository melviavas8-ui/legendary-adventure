#version 330 core
#extension GL_ARB_separate_shader_objects : require
// GLSL effect port; only the render interface is adapted to Daamky.
layout(std140) uniform SkyData {
    mat4 InvViewProj;
    vec4 Color1;
    vec4 Color2;
    vec4 Params;
};
layout(location = 0) in vec2 vNdc;
layout(location = 0) out vec4 fragColor;
vec3 importedSkyDirection() {
    vec4 nearPoint = InvViewProj * vec4(vNdc, 1.0, 1.0);
    vec4 farPoint = InvViewProj * vec4(vNdc, Params.z, 1.0);
    return normalize(farPoint.xyz * nearPoint.w - nearPoint.xyz * farPoint.w);
}
#moj_import <daamky:dimasik_sky_atmosphere.glsl>

void main() {
    vec3 dir = importedSkyDirection();
    fragColor = vec4(skyTone(skyAurora(dir, Color1.rgb, Color2.rgb, Params.x)) * Params.y, 1.0);
}
