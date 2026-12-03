#version 330 core
in vec3 vWorldPos;
in vec3 vWorldNormal;
in float vMatZone;

out vec4 FragColor;

uniform vec3 uStarPos;
uniform vec3 uStarLightColor;
uniform int uStarCount;
uniform vec3 uStarPositions[3];
uniform vec3 uStarColors[3];
uniform float uDistanceScale; // world scale of distances, so light fades over the same relative range
uniform vec3 uCameraPos;
uniform float uThrust;
// A faction colour laid over the hull and engines; w is how strongly (0 leaves them as they are).
uniform vec4 uTint;
// A colour for the glowing engines and lights alone, over the tint; w is how strongly (0 leaves them).
uniform vec4 uGlow;

void main() {
    vec3 N = normalize(vWorldNormal);
    vec3 V = normalize(uCameraPos - vWorldPos);

    if (vMatZone > 0.75) {
        // Emissive ion thruster & wingtip accents (HDR > 1.0 for bloom)
        vec3 glowCol = mix(mix(vec3(0.25, 0.85, 2.2), uTint.rgb * 2.2, uTint.w), uGlow.rgb, uGlow.w);
        vec3 engineCol = glowCol * (0.55 + uThrust * 1.35);
        FragColor = vec4(engineCol, 1.0);
        return;
    }

    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
    vec3 baseCol = (vMatZone > 0.35) ? vec3(0.06, 0.08, 0.12) : mix(vec3(0.32, 0.36, 0.42), uTint.rgb * 0.5, uTint.w);
    vec3 ambient = baseCol * 0.14 + vec3(0.04, 0.06, 0.10) * fresnel;

    int count = max(uStarCount, 1);
    vec3 lit = vec3(0.0);
    for (int i = 0; i < count; i++) {
        vec3 sPos = (uStarCount > 0) ? uStarPositions[i] : uStarPos;
        vec3 sCol = (uStarCount > 0) ? uStarColors[i] : uStarLightColor;
        vec3 toStar = sPos - vWorldPos;
        float dist = length(toStar);
        float atten = (count > 1) ? 1.0 / (1.0 + dist / uDistanceScale * 0.0022) : 1.0;
        vec3 L = toStar / max(dist, 0.0001);
        vec3 H = normalize(L + V);
        float diff = max(dot(N, L), 0.0);
        float spec = pow(max(dot(N, H), 0.0), 32.0);
        lit += (baseCol * sCol * diff + sCol * spec * 0.55) * atten;
    }

    FragColor = vec4(ambient + lit, 1.0);
}
