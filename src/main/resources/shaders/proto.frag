#version 330 core
in vec3 vLocalPos;
in vec3 vWorldPos;
in vec3 vWorldNormal;

out vec4 FragColor;

uniform vec3 uCameraPos;
uniform float uTime;
uniform vec3 uProtoColor;
uniform float uAlpha;

void main() {
    vec3 N = normalize(vWorldNormal);
    vec3 V = normalize(uCameraPos - vWorldPos);
    float fresnel = pow(1.0 - abs(dot(N, V)), 1.6);
    float scan = 0.75 + 0.25 * sin(vLocalPos.y * 18.0 - uTime * 3.5);
    float alpha = clamp((0.18 + 0.55 * fresnel) * uAlpha * scan, 0.08, 0.72);
    FragColor = vec4(uProtoColor * (0.75 + 0.85 * fresnel), alpha);
}
