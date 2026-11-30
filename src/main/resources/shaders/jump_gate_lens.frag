#version 330 core
// One jump gate drawn as a black hole over the finished scene: light passing near it
// is bent (gravitational lensing), its centre shows the system on the other side, and
// a bright rim marks its edge. Distances from the centre are in "gate radii": the
// angle from the centre of the gate divided by the angle its dark disc covers.
in vec2 vUV;
out vec4 FragColor;

uniform sampler2D uScene;
uniform sampler2D uDepth;
uniform sampler2D uDestination;
uniform mat4 uProjection;
uniform mat4 uInvProjection;
uniform vec3 uCentre;     // gate centre in view space
uniform float uBehind;    // things farther from the camera than this are behind the gate
uniform float uHorizon;   // angle covered by the disc's radius, in radians
uniform float uReach;     // how far out light is bent, in gate radii
uniform float uEinstein;  // radius of the Einstein ring, in gate radii
uniform float uGlow;
uniform vec3 uRimColor;
uniform float uTime;

const float NOTHING = 1.0e30;

vec3 unproject(vec2 uv, float depth) {
    vec4 p = uInvProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

// Distance from the camera to whatever the scene drew at this point.
float sceneDistance(vec2 uv) {
    float depth = texture(uDepth, uv).r;
    return depth >= 0.999999 ? NOTHING : length(unproject(uv, depth));
}

// The nearest thing on or right beside this point, as smooth sampling blends neighbours.
float nearestDistance(vec2 uv) {
    vec2 texel = 1.5 / vec2(textureSize(uDepth, 0));
    float across = min(sceneDistance(uv + vec2(texel.x, 0.0)), sceneDistance(uv - vec2(texel.x, 0.0)));
    float along = min(sceneDistance(uv + vec2(0.0, texel.y)), sceneDistance(uv - vec2(0.0, texel.y)));
    return min(sceneDistance(uv), min(across, along));
}

// What is seen outside the disc: the scene behind the gate, from a bent direction.
// Close to the centre the direction crosses over, mirroring the far side into a ring.
vec3 bentLight(vec3 toGate, vec3 outward, float x, vec3 straight) {
    float fade = 1.0 - smoothstep(min(uEinstein, uReach * 0.6), uReach, x);
    float source = x - uEinstein * uEinstein / x * fade;
    float angle = source * uHorizon;
    vec3 bent = toGate * cos(angle) + outward * sin(angle);
    if (bent.z > -0.05) return straight;

    vec4 clip = uProjection * vec4(bent, 1.0);
    vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
    uv = 1.0 - abs(1.0 - mod(uv, 2.0)); // mirror at the screen edges
    // Things in front of the gate must not be smeared into the lens.
    if (nearestDistance(uv) < uBehind) return straight;

    // Light piles up around the Einstein ring.
    float ringBoost = exp(-pow((x - uEinstein) * 2.5, 2.0));
    return texture(uScene, uv).rgb * (1.0 + 1.5 * ringBoost);
}

// The system on the other side, bulged and twisted as if seen down a well.
vec3 destinationView(vec2 direction, float x) {
    float twist = 0.5 * x * x * x;
    mat2 turn = mat2(cos(twist), sin(twist), -sin(twist), cos(twist));
    vec2 uv = 0.5 + turn * direction * x * (0.72 + 0.28 * x * x) * 0.5;
    float shade = 1.0 - smoothstep(0.80, 0.99, x);
    return texture(uDestination, uv).rgb * shade;
}

// Thin photon ring, soft halo and fine spiral streaks of light winding inwards.
vec3 rimLight(vec2 direction, float x) {
    float outside = smoothstep(0.96, 1.03, x);
    float photon = exp(-pow((x - 1.05) / 0.03, 2.0));
    float halo = exp(-max(x - 1.0, 0.0) * 4.0) * outside;
    float theta = atan(direction.y, direction.x);
    float winding = log(max(x, 0.5));
    // Whole numbers of arms keep the spiral unbroken where the angle wraps round.
    float streaks = pow(0.5 + 0.5 * sin(3.0 * theta + 14.0 * winding + 1.4 * uTime), 3.0)
                  * (0.6 + 0.4 * sin(7.0 * theta + 23.0 * winding + 2.3 * uTime));
    float disc = streaks * outside * exp(-(x - 1.0) * 2.2);
    float limit = 1.0 - smoothstep(uReach * 0.7, uReach, x);
    return uRimColor * (photon * 2.6 + halo * 0.22 + disc * 0.75) * limit * uGlow;
}

void main() {
    vec3 straight = texture(uScene, vUV).rgb;
    vec3 ray = normalize(unproject(vUV, 1.0));
    vec3 toGate = normalize(uCentre);
    float x = atan(length(cross(ray, toGate)), dot(ray, toGate)) / uHorizon;
    float edge = max(fwidth(x), 0.004);

    if (x >= uReach || sceneDistance(vUV) < uBehind) {
        FragColor = vec4(straight, 1.0);
        return;
    }

    vec3 side = ray - toGate * dot(ray, toGate);
    vec3 outward = length(side) > 1.0e-7 ? normalize(side) : vec3(1.0, 0.0, 0.0);
    vec3 right = normalize(cross(toGate, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(right, toGate);
    vec2 direction = vec2(dot(outward, right), dot(outward, up));

    float beyondDisc = smoothstep(1.0 - edge, 1.0 + edge, x);
    vec3 inside = destinationView(direction, min(x, 1.0));
    vec3 outside = bentLight(toGate, outward, max(x, 1.0), straight);
    FragColor = vec4(mix(inside, outside, beyondDisc) + rimLight(direction, x), 1.0);
}
