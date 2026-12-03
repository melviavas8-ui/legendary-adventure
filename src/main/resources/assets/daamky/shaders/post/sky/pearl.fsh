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
vec3 atmosphericClientSky(vec3 d, float t, int mode) {
    vec3 primary = max(Color1.rgb, vec3(0.005));
    vec3 secondary = max(Color2.rgb, vec3(0.005));
    bool pearl = mode == 11;
    float elevation = smoothstep(-0.12, 0.85, d.y);
    float horizon = exp(-abs(d.y) * 5.0);
    vec3 zenith = pearl ? primary * 0.2 + secondary * 0.07 : secondary * 0.025 + primary * 0.012;
    vec3 horizonColor = primary * (pearl ? 0.55 : 0.16) + secondary * (pearl ? 0.1 : 0.04);
    vec3 atmosphere = mix(zenith, horizonColor, horizon);
    atmosphere *= mix(0.65, 1.0, smoothstep(-0.5, 0.05, d.y));
    vec3 sunDirection = normalize(vec3(-0.55, 0.19, 0.8));
    float sunFacing = max(dot(d, sunDirection), 0.0);
    vec3 lightColor = pearl ? mix(primary, vec3(1.0), 0.48) : primary;
    atmosphere += lightColor * pow(sunFacing, 8.0) * (pearl ? 0.24 : 0.035);
    vec3 cloud = skyWeatherClouds(d, t, pearl ? 1.4 : 1.05, vec2(0.012, -0.006));
    vec2 p = d.xz / (max(d.y, 0.0) + 0.38);
    vec2 flow = vec2(t * 0.012, -t * 0.006);
    float bank = skyFbm2(p * vec2(0.9, mode == 12 ? 2.2 : 1.0) + flow);
    float detail = skyFbm2(p * 4.2 + flow * 1.6 + vec2(cloud.x * 0.7));
    float mass = mix(cloud.x, bank, mode == 12 ? 0.58 : 0.25) + (detail - 0.5) * 0.085;
    float cover = smoothstep(pearl ? 0.43 : 0.34, pearl ? 0.64 : 0.6, mass);
    float upper = smoothstep(-0.15, 0.12, d.y);
    float gap = 0.0;
    if (mode == 13) {
        float plane = dot(d, normalize(vec3(0.52, -0.73, 0.44)));
        float bend = (skyFbm3(d * 2.8 + vec3(t * 0.01)) - 0.5) * 0.28;
        float distanceToOpening = abs(plane + bend);
        gap = 1.0 - smoothstep(0.055, 0.25, distanceToOpening);
        cover *= 1.0 - gap * 0.94;
        atmosphere += primary * gap * 0.24;
    }
    float light = clamp(cloud.y * 0.7 + detail * 0.3, 0.0, 1.0);
    float interior = smoothstep(0.48, 0.78, mass);
    vec3 shadow = pearl ? secondary * 0.12 + primary * 0.065 : secondary * 0.017 + primary * 0.009;
    vec3 lit = lightColor * (pearl ? 0.82 : 0.3);
    vec3 cloudColor = mix(shadow, lit, light * (1.0 - interior * 0.68));
    float edgeLight = (1.0 - smoothstep(0.43, 0.61, mass)) * cover;
    cloudColor += lightColor * edgeLight * pow(sunFacing, 5.0) * (pearl ? 0.55 : 0.1);
    if (mode == 13) cloudColor += primary * gap * 0.32;
    vec3 color = mix(atmosphere, cloudColor, cover * upper * 0.94);
    float cirrus = smoothstep(0.5, 0.75, skyFbm3(d * vec3(5.0, 1.5, 5.0) + vec3(t * 0.006)));
    color += lightColor * cirrus * upper * (1.0 - cover) * 0.045;
    if (!pearl && true) {
        color += skyStars(d, t, 0.998) * (1.0 - cover * upper) * smoothstep(0.05, 0.45, d.y) * 0.12;
    }
    return color;
}

void main() {
    vec3 dir = importedSkyDirection();
    fragColor = vec4(skyAtmosphereTone(atmosphericClientSky(dir, Params.x, 11) * Params.y), 1.0);
}
