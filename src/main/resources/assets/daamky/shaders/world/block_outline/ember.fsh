#version 330 core
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 localPosition;
layout(location = 0) out vec4 finalColor;
layout(std140) uniform BlockOutlineStyle { vec4 Tint; vec4 Params; };
void main() {
    vec3 p = localPosition;
    float t = Params.z;
    vec3 normal = normalize(cross(dFdx(p), dFdy(p)));
    vec3 n = abs(normal);
    vec2 q = n.x > n.y && n.x > n.z ? p.zy : (n.y > n.z ? p.xz : p.xy);
    float aa = max(length(fwidth(q)), 0.001);
    float vein = sin(p.x * 15.0 + sin(p.y * 12.0 + t * 0.4)) + sin(p.y * 13.0 + p.z * 11.0 - t * 0.3);
    float crack = 1.0 - smoothstep(0.025, 0.12 + aa * 5.0, abs(vein));
    float halo = exp(-abs(vein) * 3.5);
    float pulse = 0.75 + 0.25 * sin(t * 1.7 + p.y * 8.0);
    vec3 color = vec3(0.075, 0.025, 0.04) + vec3(1.0, 0.19, 0.025) * halo * pulse;
    color += vec3(1.0, 0.75, 0.22) * crack * pulse;
    float opacity = 0.65 + crack * 0.3;
    color *= 0.72 + 0.28 * abs(dot(normal, normalize(vec3(0.4, 0.85, 0.3))));
    if (Params.x > 0.5) {
        float light = max(color.r, max(color.g, color.b));
        color = Tint.rgb * light;
    }
    finalColor = vec4(clamp(color * Params.w, 0.0, 1.0), clamp(Tint.a * opacity, 0.0, 1.0));
}
