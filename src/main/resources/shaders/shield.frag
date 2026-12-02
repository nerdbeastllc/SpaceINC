#version 330 core
in vec3 vLocalPos;
in vec3 vWorldPos;
in vec3 vWorldNormal;

out vec4 FragColor;

uniform vec3 uCameraPos;
uniform float uTime;
uniform vec3 uShieldColor;
// How strongly the bubble shows: 1 for a shield array, a faint wisp for the ship.
uniform float uStrength;

void main() {
    vec3 N = normalize(vWorldNormal);
    vec3 V = normalize(uCameraPos - vWorldPos);
    float fresnel = pow(1.0 - abs(dot(N, V)), 2.3);

    float wave = 0.5 + 0.5 * sin(vLocalPos.y * 12.0 - uTime * 3.0 + sin(vLocalPos.x * 8.0 + vLocalPos.z * 8.0));
    float grid = smoothstep(0.68, 0.96, abs(sin(vLocalPos.x * 16.0) * sin(vLocalPos.y * 16.0) * sin(vLocalPos.z * 16.0)));

    float alpha = clamp(0.05 + fresnel * 0.58 + grid * 0.18 * fresnel + wave * 0.06 * fresnel, 0.04, 0.78);
    vec3 col = uShieldColor * (0.70 + 1.30 * fresnel + 0.50 * grid);
    FragColor = vec4(col, alpha * uStrength);
}
