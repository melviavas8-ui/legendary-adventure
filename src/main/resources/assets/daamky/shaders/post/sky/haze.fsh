#version 330 core
// Ported from daamky-1.21.11 ShaderSky; original effect math retained.
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform SkyData {
    mat4 InvViewProj;
    vec4 Color1;
    vec4 Color2;
    vec4 Params;
};

layout(location = 0) in vec2 vNdc;
layout(location = 0) out vec4 fragColor;

float rand(vec2 n) {
    return fract(cos(dot(n, vec2(2.9898, 20.1414))) * 5.5453);
}

float noise(vec2 n) {
    const vec2 d = vec2(0.0, 1.0);
    vec2 b = floor(n), f = smoothstep(vec2(0.0), vec2(1.000002), fract(n));
    return mix(mix(rand(b), rand(b + d.yx), f.x), mix(rand(b + d.xy), rand(b + d.yy), f.x), f.y);
}

float fbm(vec2 n) {
    float total = 0.0, amplitude = 2.5;
    for (int i = 0; i < 1; i++) {
        total += noise(n) * amplitude;
        n += n;
        amplitude *= 0.45;
    }
    return total;
}

void main() {
    vec4 t4 = InvViewProj * vec4(vNdc, Params.z, 1.0);
    vec3 dir = normalize(t4.xyz / t4.w);
    float time = Params.x;

    const vec2 speed = vec2(0.70, 0.50);
    const float shift = 1.50;

    float up = clamp(dir.y, -1.0, 1.0);

    // Базовый градиент: светло-серая дымка у горизонта, почти чёрный зенит
    vec3 base = mix(vec3(0.052, 0.054, 0.058), vec3(0.010, 0.011, 0.013),
                    pow(clamp(up, 0.0, 1.0), 0.6));
    // Мягкое свечение у самой линии горизонта
    base += vec3(0.020, 0.021, 0.024) * exp(-max(up, 0.0) * 7.0) * step(0.0, up);

    // Облака: чем ближе к горизонту, тем сильнее растворяем в градиент -
    // иначе проекция растягивает шум в вертикальные полосы
    float horizonFade = smoothstep(0.02, 0.32, dir.y);
    vec2 p = (dir.xz / (0.55 + max(dir.y, 0.0))) * 4.0;

    float q = fbm(p - time * 0.7);
    vec2 r = vec2(fbm(p + q + time * speed.x - p.x - p.y),
                  fbm(p + q - time * speed.y));
    vec3 originalColor = mix(vec3(0.169, 0.169, 0.169), vec3(0.337, 0.337, 0.337), fbm(p + r));

    vec3 cloudCol = originalColor * 0.2;
    float grad = clamp(dir.y, 0.0, 1.0);
    cloudCol *= cos(shift * grad) * (2.15 - grad);

    vec3 col = mix(base, cloudCol, horizonFade);

    // Под горизонтом плавно уходим в темноту
    col *= smoothstep(-0.35, 0.02, dir.y);

    col = max(col, vec3(0.0));
    fragColor = vec4(col * Params.y, 1.0);
}
