// Ported from dimasik-offline.jar; see META-INF/licenses/dimasik-sky/PORT.md.
const float SKY_PI = 3.14159265359;

float skyHash2(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float skyHash3(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float skyGradient2(vec2 cell, vec2 offset) {
    int h = int(skyHash2(cell) * 8.0);
    float a = (h & 1) == 0 ? 1.0 : -1.0;
    float b = (h & 2) == 0 ? 1.0 : -1.0;
    vec2 gradient = h < 4 ? vec2(a, b) * 0.70710678
            : ((h & 1) == 0 ? vec2(b, 0.0) : vec2(0.0, b));
    return dot(gradient, offset);
}

float skyGradient3(vec3 cell, vec3 offset) {
    int h = int(skyHash3(cell) * 16.0);
    float u = h < 8 ? offset.x : offset.y;
    float v = h < 4 ? offset.y : (h == 12 || h == 14 ? offset.x : offset.z);
    return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
}

float skyNoise2(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    vec2 w = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return 0.5 + 0.7 * mix(
        mix(skyGradient2(cell, f), skyGradient2(cell + vec2(1.0, 0.0), f - vec2(1.0, 0.0)), w.x),
        mix(skyGradient2(cell + vec2(0.0, 1.0), f - vec2(0.0, 1.0)), skyGradient2(cell + 1.0, f - 1.0), w.x), w.y);
}

float skyNoise3(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = fract(p);
    vec3 w = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float n000 = skyGradient3(cell, f);
    float n100 = skyGradient3(cell + vec3(1.0, 0.0, 0.0), f - vec3(1.0, 0.0, 0.0));
    float n010 = skyGradient3(cell + vec3(0.0, 1.0, 0.0), f - vec3(0.0, 1.0, 0.0));
    float n110 = skyGradient3(cell + vec3(1.0, 1.0, 0.0), f - vec3(1.0, 1.0, 0.0));
    float n001 = skyGradient3(cell + vec3(0.0, 0.0, 1.0), f - vec3(0.0, 0.0, 1.0));
    float n101 = skyGradient3(cell + vec3(1.0, 0.0, 1.0), f - vec3(1.0, 0.0, 1.0));
    float n011 = skyGradient3(cell + vec3(0.0, 1.0, 1.0), f - vec3(0.0, 1.0, 1.0));
    float n111 = skyGradient3(cell + 1.0, f - 1.0);
    return 0.5 + 0.5 * mix(mix(mix(n000, n100, w.x), mix(n010, n110, w.x), w.y),
            mix(mix(n001, n101, w.x), mix(n011, n111, w.x), w.y), w.z);
}

float skyFbm2(vec2 p) {
    float value = skyNoise2(p) * 0.57143;
    p = mat2(1.62, 1.19, -1.19, 1.62) * p + vec2(7.3, 13.1);
    value += skyNoise2(p) * 0.28571;
    p = mat2(1.62, 1.19, -1.19, 1.62) * p + vec2(7.3, 13.1);
    return value + skyNoise2(p) * 0.14286;
}

float skyFbm3(vec3 p) {
    mat3 basis = mat3(0.0, 0.8, 0.6, -0.8, 0.36, -0.48, -0.6, -0.48, 0.64);
    float value = skyNoise3(p) * 0.57143;
    p = basis * p * 2.03 + vec3(13.1, 7.7, 5.3);
    value += skyNoise3(p) * 0.28571;
    p = basis * p * 2.03 + vec3(13.1, 7.7, 5.3);
    return value + skyNoise3(p) * 0.14286;
}

vec3 skyTone(vec3 color) {
    color = max(color, vec3(0.0));
    vec3 mapped = sqrt(color / (vec3(1.0) + color));
    float luminance = dot(mapped, vec3(0.2126, 0.7152, 0.0722));
    float dither = (skyHash2(gl_FragCoord.xy) - 0.5) / 255.0;
    return clamp(mix(vec3(luminance), mapped, 1.45) + dither, 0.0, 1.0);
}

vec3 skyTint(vec3 color, vec3 naturalColor) {
    float peak = max(max(color.r, color.g), color.b);
    return mix(naturalColor, color / max(peak, 0.25), 0.38);
}

vec3 skyBackdrop(vec3 d, vec3 primary, vec3 secondary) {
    float horizon = exp(-abs(d.y) * 6.0);
    vec3 zenith = vec3(0.003, 0.006, 0.019) + primary * 0.012;
    vec3 haze = mix(vec3(0.025, 0.036, 0.065), secondary * 0.095, 0.55);
    return mix(zenith, haze, horizon) * mix(0.55, 1.0, smoothstep(-0.35, 0.05, d.y));
}

vec2 skyOctahedron(vec3 d) {
    d /= max(abs(d.x) + abs(d.y) + abs(d.z), 0.0001);
    vec2 p = d.xz;
    if (d.y < 0.0) p = (1.0 - abs(p.yx)) * mix(vec2(-1.0), vec2(1.0), step(vec2(0.0), p));
    return p;
}

vec3 skyStarLayer(vec2 uv, float scale, float threshold, float time) {
    vec2 grid = uv * scale;
    float footprint = max(length(fwidth(grid)), 0.015);
    vec2 cell = floor(grid);
    float seed = skyHash2(cell);
    if (seed < threshold) return vec3(0.0);
    vec2 center = 0.5 + (vec2(skyHash2(cell + 17.7), skyHash2(cell + 43.1)) - 0.5) * 0.46;
    vec2 p = fract(grid) - center;
    float radius = mix(0.055, 0.11, skyHash2(cell + 9.2));
    float radius2 = radius * radius;
    float filteredRadius2 = radius2 + footprint * footprint * 0.45;
    float point = exp(-dot(p, p) / filteredRadius2 * 2.0) * radius2 / filteredRadius2;
    float twinkle = 0.90 + 0.10 * sin(time * 0.7 + seed * 74.0);
    vec3 color = mix(vec3(0.65, 0.79, 1.0), vec3(1.0, 0.84, 0.66), skyHash2(cell + 27.8));
    return color * point * twinkle * mix(1.3, 3.4, seed);
}

vec3 skyStars(vec3 d, float time, float density) {
    vec2 uv = skyOctahedron(d);
    vec3 stars = skyStarLayer(uv, 158.0, density, time);
    stars += skyStarLayer(uv + vec2(0.173, -0.291), 79.0, 0.997, time) * 1.15;
    return stars * smoothstep(-0.18, 0.12, d.y);
}

vec3 skyViewRay(vec2 uv, vec2 resolution, float fov, vec2 camera) {
    vec2 p = uv * 2.0 - 1.0;
    p.x *= resolution.x / max(resolution.y, 1.0);
    vec3 d = normalize(vec3(p * tan(radians(clamp(fov, 1.0, 175.0)) * 0.5), 1.0));
    float cp = cos(camera.y), sp = sin(camera.y);
    d.yz = mat2(cp, sp, -sp, cp) * d.yz;
    float cy = cos(camera.x), sy = sin(camera.x);
    d.xz = mat2(cy, sy, -sy, cy) * d.xz;
    return d;
}

vec2 skyObjectPlane(vec3 d, vec3 center) {
    vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), center));
    vec3 up = cross(center, right);
    return vec2(dot(d, right), dot(d, up)) / max(dot(d, center), 0.12);
}

vec4 skyPlanet(vec3 d, vec3 center, float size, vec3 tint, float rings) {
    float facing = dot(d, center);
    if (facing < 0.15) return vec4(0.0);
    vec2 p = skyObjectPlane(d, center) / size;
    float r2 = dot(p, p);
    if (r2 > 12.0) return vec4(0.0);
    float r = sqrt(r2);
    float aa = max(fwidth(r), 0.008);
    float disk = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, r);
    vec3 normal = vec3(p, sqrt(max(1.0 - r2, 0.0)));
    float light = max(dot(normal, normalize(vec3(-0.65, 0.40, 0.60))), 0.0);
    float terrain = skyNoise2(p * 5.0) * 0.6 + skyNoise2(p * 13.0) * 0.4;
    vec3 surface = mix(tint * 0.025, tint * 0.65 + vec3(0.48, 0.46, 0.42), light);
    surface *= 0.65 + terrain * 0.45;
    float rim = pow(max(1.0 - normal.z, 0.0), 3.0) * disk;
    surface += tint * rim * 0.65;
    float ring = 0.0;
    if (rings > 0.0) {
        float cloudBands = skyNoise2(vec2(p.y * 8.0 + terrain, p.x * 1.1)) * 0.7
            + sin(p.y * 34.0 + terrain * 2.0) * 0.15;
        vec3 cloudColor = mix(tint * 1.3, mix(tint, vec3(1.0, 0.32, 0.60), 0.55), smoothstep(0.20, 0.72, cloudBands));
        surface = cloudColor * (0.045 + light * 0.95) * (0.85 + terrain * 0.2) + tint * rim * 0.4;
        vec2 q = mat2(0.93, 0.37, -0.37, 0.93) * p;
        float orbit = length(q * vec2(1.0, 3.8));
        float edge = max(fwidth(orbit), 0.015);
        ring = smoothstep(1.25 - edge, 1.35 + edge, orbit)
            * (1.0 - smoothstep(2.05 - edge, 2.20 + edge, orbit));
        float footprint = fwidth(orbit);
        float fine = exp(-pow(footprint * 58.0, 2.0));
        float coarse = exp(-pow(footprint * 23.0, 2.0));
        float grain = 0.62 + 0.16 * sin(orbit * 58.0) * fine + 0.12 * sin(orbit * 23.0) * coarse;
        ring *= grain * rings * mix(1.0 - disk, 1.0, step(q.y, 0.0));
        surface = mix(surface, mix(tint, vec3(1.0, 0.55, 0.78), 0.35) * 0.9, ring);
    }
    float atmosphere = exp(-max(r - 1.0, 0.0) * 7.0) * (1.0 - disk) * 0.32;
    float opacity = max(disk, max(ring, atmosphere));
    vec3 color = mix(tint * 0.45, surface, max(disk, ring));
    return vec4(color, opacity);
}

vec3 skyCosmos(vec3 d, vec3 primary, vec3 secondary, float time) {
    vec3 cold = skyTint(primary, vec3(0.18, 0.33, 0.72));
    vec3 warm = skyTint(secondary, vec3(0.60, 0.30, 0.58));
    float dust = skyFbm3(d * 3.2 + vec3(0.0, 0.0, time * 0.006));
    float veil = smoothstep(0.30, 0.77, dust) * 0.22;
    vec3 color = skyBackdrop(d, cold, warm) + mix(cold, warm, dust) * veil;
    color += skyStars(d, time, 0.990);
    vec4 planet = skyPlanet(d, normalize(vec3(0.57, 0.48, 0.79)), 0.34, mix(cold, warm, 0.28), 1.0);
    return mix(color, planet.rgb, planet.a);
}

vec3 skyMilkyWay(vec3 d, vec3 primary, vec3 secondary, float time) {
    vec3 cold = skyTint(primary, vec3(0.24, 0.40, 0.80));
    vec3 warm = skyTint(secondary, vec3(0.74, 0.51, 0.39));
    float cloud = skyFbm3(d * 5.8 + vec3(time * 0.002, 0.0, 0.0));
    float fine = skyNoise3(d * 24.0 + cloud * 2.0);
    float latitude = dot(d, normalize(vec3(0.24, 0.82, -0.52)));
    float band = exp(-latitude * latitude * 22.0);
    float lane = exp(-pow((latitude + (cloud - 0.5) * 0.095) * 33.0, 2.0));
    float gas = band * smoothstep(0.23, 0.80, cloud) * (0.35 + fine * 0.65);
    vec3 color = skyBackdrop(d, cold, warm);
    color += mix(cold, warm, smoothstep(-0.6, 0.9, d.z)) * gas * 1.25;
    color += mix(cold, warm, 0.45) * exp(-latitude * latitude * 7.0) * 0.10;
    color *= 1.0 - lane * band * 0.68;
    color += warm * pow(max(dot(d, normalize(vec3(-0.25, 0.54, 0.80))), 0.0), 12.0) * band * 0.55;
    color += skyStars(d, time, mix(0.994, 0.982, band)) * (1.0 - lane * 0.62);
    return color;
}

vec3 skyPurple(vec3 d, vec3 primary, vec3 secondary, float time) {
    vec3 lavender = skyTint(primary, vec3(0.49, 0.31, 0.72));
    vec3 blue = skyTint(secondary, vec3(0.24, 0.29, 0.58));
    float height = smoothstep(-0.12, 0.85, d.y);
    vec3 color = mix(lavender * 0.19, blue * 0.035, height);
    vec3 p = d * vec3(2.7, 5.5, 2.7) + vec3(time * 0.012, 0.0, time * 0.006);
    float cloud = skyFbm3(p);
    float detail = skyNoise3(p * 2.8 + cloud);
    float wisps = smoothstep(0.30, 0.76, cloud + (detail - 0.5) * 0.15);
    float cover = smoothstep(-0.05, 0.24, d.y);
    vec3 cloudLight = mix(lavender, vec3(0.87, 0.56, 0.95), smoothstep(0.35, 0.70, detail) * 0.55);
    color = mix(color, cloudLight * (0.18 + detail * 0.38), wisps * cover * 0.92);
    color += skyStars(d, time, 0.996) * (1.0 - wisps * 0.92) * height * 0.55;
    return color;
}

vec3 skyAurora(vec3 d, vec3 primary, vec3 secondary, float time) {
    vec3 lower = skyTint(primary, vec3(0.18, 0.90, 0.57));
    vec3 upper = skyTint(secondary, vec3(0.48, 0.23, 0.85));
    vec3 color = skyBackdrop(d, lower, upper) + skyStars(d, time, 0.994) * 0.7;
    float azimuth = atan(d.z, d.x + 0.00001);
    float detail = skyFbm3(vec3(d.xz * 6.5, d.y * 1.3 - time * 0.012));
    for (int i = 0; i < 3; i++) {
        float layer = float(i);
        float phase = layer * 2.1;
        float base = 0.10 + layer * 0.15 + sin(azimuth * 2.0 + phase + time * 0.08) * 0.17
            + sin(azimuth * 5.0 - time * 0.04 + phase) * 0.07;
        float altitude = d.y - base;
        float curtain = smoothstep(-0.025, 0.055, altitude) * exp(-max(altitude, 0.0) * (4.2 - layer * 0.35));
        float folds = 0.18 + 0.82 * pow(0.5 + 0.5 * sin(azimuth * 31.0 + detail * 6.0 + phase), 2.0);
        float ribbon = exp(-altitude * altitude * 550.0) * 0.22;
        vec3 tint = mix(lower, upper, smoothstep(0.0, 0.32, altitude));
        color += tint * (curtain * folds * 0.68 + ribbon) / (1.0 + layer * 0.45);
    }
    return color;
}

vec3 skyPlasma(vec3 d, vec3 primary, vec3 secondary, float time) {
    vec3 cyan = skyTint(primary, vec3(0.12, 0.67, 0.92));
    vec3 violet = skyTint(secondary, vec3(0.73, 0.18, 0.58));
    vec3 color = skyBackdrop(d, cyan, violet) + skyStars(d, time, 0.997);
    vec3 center = normalize(vec3(0.04, 0.48, 0.88));
    if (dot(d, center) < 0.12) return color;
    vec2 p = skyObjectPlane(d, center) * 0.85;
    float r2 = dot(p, p);
    float radius = sqrt(r2 + 0.00001);
    float turbulence = skyNoise2(p * 4.0 + vec2(time * 0.012, 0.0));
    float angle = atan(p.y, p.x + 0.00001);
    float phase = angle * 2.0 - radius * 8.0 + turbulence * 1.8 + time * 0.22;
    float ribbons = pow(0.5 + 0.5 * sin(phase), 3.0);
    float glow = exp(-r2 * 1.25);
    vec3 tint = mix(cyan, violet, 0.5 + 0.5 * sin(phase * 0.5 + radius * 2.0));
    color += tint * glow * (0.08 + ribbons * 0.75);
    color += mix(tint, vec3(0.85, 0.91, 1.0), 0.45) * exp(-r2 * 24.0) * 0.65;
    return color;
}

vec3 skyPulsar(vec3 d, vec3 primary, float time, float scale, float intensity) {
    vec3 blue = skyTint(primary, vec3(0.22, 0.55, 0.95));
    vec3 color = skyBackdrop(d, blue, vec3(0.30, 0.19, 0.48)) + skyStars(d, time, 0.992);
    vec3 center = normalize(vec3(0.20, 0.54, 0.82));
    if (dot(d, center) < 0.1) return color;
    float size = sqrt(clamp(scale / 5.0, 0.2, 4.0));
    vec2 p = skyObjectPlane(d, center) / (size * 1.8);
    float r2 = dot(p, p);
    float pulse = 0.88 + 0.12 * sin(time * 2.2);
    float angle = 0.22 + sin(time * 0.18) * 0.14;
    p = mat2(cos(angle), sin(angle), -sin(angle), cos(angle)) * p;
    float jetWidth = 0.013 + abs(p.y) * 0.055;
    float jets = exp(-p.x * p.x / (jetWidth * jetWidth)) * exp(-abs(p.y) * 2.5);
    float rings = exp(-pow((length(p * vec2(1.0, 3.0)) - 0.16) * 65.0, 2.0));
    float coreWidth = max(fwidth(p.x) + fwidth(p.y), 0.022);
    float core = exp(-r2 / (coreWidth * coreWidth)) * 3.0;
    float halo = exp(-r2 * 120.0) * 0.42 + exp(-r2 * 13.0) * 0.12;
    vec3 light = vec3(0.78, 0.89, 1.0) * core + blue * (jets * 1.0 + rings * 0.55 + halo);
    return color + light * pulse * clamp(intensity * 100.0, 0.1, 5.0);
}

vec3 skyShine(vec3 d, vec3 primary, vec3 secondary, float time, float softness, float coverage) {
    vec3 gold = skyTint(primary, vec3(0.88, 0.59, 0.27));
    vec3 lilac = skyTint(secondary, vec3(0.43, 0.30, 0.65));
    float height = smoothstep(-0.15, 0.9, d.y);
    vec3 color = mix(gold * 0.13, lilac * 0.025, height);
    vec3 source = normalize(vec3(-0.32, 0.20 + coverage * 0.20, 0.90));
    vec2 p = skyObjectPlane(d, source);
    float r2 = dot(p, p);
    float radius = sqrt(r2 + 0.00001);
    float facing = smoothstep(0.12, 0.4, dot(d, source));
    float cloud = skyFbm3(d * vec3(4.0, 7.0, 4.0) + vec3(time * 0.008, 0.0, 0.0));
    float ringWidth = mix(20.0, 9.0, softness);
    float ring = exp(-pow((radius - 0.38 - cloud * 0.08) * ringWidth, 2.0));
    float corona = exp(-r2 * 6.0) * (0.65 + cloud * 0.35);
    float core = exp(-r2 * 160.0);
    vec3 sunlight = mix(gold, vec3(1.0, 0.82, 0.58), 0.48);
    color += (sunlight * (corona * 0.38 + core * 2.3) + mix(gold, lilac, cloud) * ring * 0.32) * facing;
    color += lilac * smoothstep(0.35, 0.78, cloud) * height * 0.11;
    color += skyStars(d, time, 0.998) * height * 0.28;
    return color;
}

vec3 skyOrigin(vec3 d, vec3 primary, vec3 secondary, float time, float phase, float stars) {
    vec3 dusk = skyTint(primary, vec3(0.81, 0.45, 0.37));
    vec3 night = skyTint(secondary, vec3(0.25, 0.36, 0.68));
    float horizon = exp(-max(d.y, 0.0) * 7.5);
    vec3 color = mix(night * 0.025, dusk * 0.16, horizon);
    vec3 p = d * vec3(2.5, 7.0, 2.5) + vec3(time * 0.007, 0.0, -time * 0.004);
    float cloud = skyFbm3(p);
    float wisps = smoothstep(0.50, 0.78, cloud) * smoothstep(0.02, 0.28, d.y);
    color = mix(color, night * 0.16 + dusk * 0.06, wisps * 0.78);
    color += skyStars(d, time, 0.994) * stars * (1.0 - wisps * 0.80);
    vec3 moonDir = normalize(vec3(0.55 + sin(phase * SKY_PI * 2.0) * 0.15, 0.46, 0.82));
    vec4 moon = skyPlanet(d, moonDir, 0.19, vec3(0.65, 0.73, 0.86), 0.0);
    return mix(color, moon.rgb, moon.a * (1.0 - wisps * 0.65));
}

vec3 skyAtmosphereTone(vec3 color) {
    vec3 mapped = sqrt(vec3(1.0) - exp(-max(color, vec3(0.0))));
    float dither = (skyHash2(gl_FragCoord.xy) - 0.5) / 255.0;
    return clamp(mapped + dither, 0.0, 1.0);
}

vec3 skyWeatherClouds(vec3 d, float time, float scale, vec2 wind) {
    vec2 p = d.xz / (max(d.y, 0.0) + 0.32) * scale + wind * time;
    float mass = skyFbm2(p);
    float detail = skyNoise2(p * 3.2 + mass * 0.8);
    float light = clamp(0.55 + (skyNoise2(p + vec2(-0.24, 0.18)) - mass) * 3.0, 0.08, 1.0);
    return vec3(mass + (detail - 0.5) * 0.13, light, detail);
}

vec3 skySunset(vec3 d, float time) {
    float height = max(d.y, 0.0);
    float horizon = exp(-height * 5.2);
    vec3 sun = normalize(vec3(-0.48, 0.075, 0.87));
    float facing = max(dot(d, sun), 0.0);
    vec3 color = mix(vec3(0.035, 0.065, 0.19), vec3(0.82, 0.25, 0.10), horizon);
    color += vec3(1.0, 0.32, 0.08) * pow(facing, 8.0) * horizon * 0.58;
    float distanceToSun = length(d - sun);
    float aa = max(fwidth(distanceToSun), 0.0005);
    float disk = 1.0 - smoothstep(0.038 - aa, 0.038 + aa, distanceToSun);
    color += vec3(1.0, 0.76, 0.38) * (disk * 3.0 + exp(-distanceToSun * 22.0) * 0.45);
    vec3 clouds = skyWeatherClouds(d, time, 1.45, vec2(0.022, -0.009));
    float cover = smoothstep(0.43, 0.62, clouds.x) * smoothstep(-0.015, 0.13, d.y);
    float backlight = pow(facing, 6.0);
    vec3 shadow = mix(vec3(0.095, 0.055, 0.115), vec3(0.28, 0.075, 0.055), horizon);
    vec3 lit = mix(vec3(0.48, 0.22, 0.24), vec3(1.15, 0.52, 0.20), horizon);
    vec3 cloudColor = mix(shadow, lit, clouds.y * 0.75 + backlight * 0.18);
    float silver = exp(-pow((clouds.x - 0.49) * 27.0, 2.0)) * backlight;
    cloudColor += vec3(1.0, 0.52, 0.22) * silver * 0.45;
    color = mix(color, cloudColor, cover * 0.96);
    return mix(color, vec3(0.29, 0.12, 0.10), smoothstep(0.0, 0.38, -d.y));
}

vec3 skyStorm(vec3 d, float time) {
    float height = max(d.y, 0.0);
    float horizon = exp(-height * 4.0);
    vec3 lightDir = normalize(vec3(0.62, 0.16, 0.77));
    float facing = max(dot(d, lightDir), 0.0);
    vec3 color = mix(vec3(0.018, 0.030, 0.058), vec3(0.22, 0.30, 0.34), horizon);
    color += vec3(0.30, 0.35, 0.33) * pow(facing, 10.0) * horizon;
    vec3 clouds = skyWeatherClouds(d, time, 1.20, vec2(-0.032, 0.014));
    float cover = smoothstep(0.30, 0.54, clouds.x);
    float heightFade = smoothstep(-0.06, 0.20, d.y);
    vec3 shadow = vec3(0.012, 0.020, 0.034);
    vec3 lit = mix(vec3(0.15, 0.20, 0.25), vec3(0.34, 0.34, 0.29), pow(facing, 5.0));
    vec3 cloudColor = mix(shadow, lit, clouds.y * clouds.y);
    float rim = exp(-pow((clouds.x - 0.37) * 22.0, 2.0));
    cloudColor += vec3(0.30, 0.35, 0.38) * rim * pow(facing, 6.0) * 0.28;
    color = mix(color, cloudColor, cover * heightFade * 0.98);
    float mist = exp(-abs(d.y) * 16.0);
    color = mix(color, vec3(0.19, 0.24, 0.26), mist * 0.38);
    return mix(color, vec3(0.065, 0.085, 0.10), smoothstep(0.0, 0.38, -d.y));
}

vec3 skyMoonlit(vec3 d, float time) {
    float height = max(d.y, 0.0);
    float horizon = exp(-height * 5.0);
    vec3 moonDir = normalize(vec3(0.48, 0.42, 0.77));
    float facing = max(dot(d, moonDir), 0.0);
    vec3 color = mix(vec3(0.003, 0.008, 0.026), vec3(0.065, 0.12, 0.19), horizon);
    float distanceToMoon = length(d - moonDir);
    color += vec3(0.24, 0.34, 0.50) * exp(-distanceToMoon * 6.0) * 0.15;
    color += skyStars(d, time, 0.991) * 0.62;
    if (facing > 0.94) {
        vec2 p = skyObjectPlane(d, moonDir) / 0.052;
        float r2 = dot(p, p);
        float radius = sqrt(r2);
        float aa = max(fwidth(radius), 0.003);
        float disk = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, radius);
        vec3 normal = vec3(p, sqrt(max(1.0 - r2, 0.0)));
        float light = smoothstep(-0.18, 0.20, dot(normal, normalize(vec3(-0.42, 0.24, 0.87))));
        float terrain = skyNoise2(p * 4.2) * 0.65 + skyNoise2(p * 11.0) * 0.35;
        vec3 moonColor = vec3(0.82, 0.91, 1.0) * (0.62 + terrain * 0.43) * (0.06 + light * 1.65);
        color = mix(color, moonColor, disk);
    }
    vec3 clouds = skyWeatherClouds(d, time, 1.65, vec2(0.015, 0.008));
    float cover = smoothstep(0.49, 0.65, clouds.x) * smoothstep(0.0, 0.20, d.y);
    vec3 cloudColor = mix(vec3(0.012, 0.024, 0.055), vec3(0.11, 0.17, 0.25), clouds.y);
    float rim = exp(-pow((clouds.x - 0.53) * 30.0, 2.0));
    cloudColor += vec3(0.19, 0.28, 0.41) * rim * pow(facing, 9.0) * 0.55;
    color = mix(color, cloudColor, cover * 0.94);
    return mix(color, vec3(0.025, 0.045, 0.075), smoothstep(0.0, 0.38, -d.y));
}
