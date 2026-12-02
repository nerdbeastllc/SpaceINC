#version 330 core
// The look of each FxBatch quad, from its shape and its corner coordinates (-1 to 1).
in vec2 vCorner;
in vec4 vColor;
flat in int vShape;
in float vSeed;

out vec4 FragColor;

const int BEAM = 0;
const int GLOW = 1;
const int SMOKE = 2;
const int ROCK = 3;

// Bright down the middle of a ribbon, falling away to nothing at its edges.
float beam(vec2 c) {
    float across = abs(c.y);
    return exp(-across * across * 5.0) * (1.0 - across);
}

// A round glow with a hot centre and a soft skirt.
float glow(vec2 c) {
    float r = length(c);
    if (r >= 1.0) discard;
    return exp(-r * r * 5.0) * (1.0 - r);
}

// A puff with a lumpy edge, lumpier for each particle's own seed.
float smoke(vec2 c) {
    float r = length(c);
    float a = atan(c.y, c.x);
    float edge = 0.78 + 0.12 * sin(a * 3.0 + vSeed * 17.0) + 0.08 * sin(a * 5.0 - vSeed * 29.0);
    if (r >= edge) discard;
    return smoothstep(edge, edge * 0.25, r) * (0.8 + 0.2 * sin(c.x * 6.0 + c.y * 4.0 + vSeed * 40.0));
}

// A number from 0 to 1 that depends only on its inputs.
float hash(float n, float seed) {
    return fract(sin(n * 12.9898 + seed * 78.233) * 43758.5453);
}

const int ROCK_SIDES = 6;

// A corner of a rock's outline: its own distance out, at its own place around the middle.
vec2 corner(float index, float seed) {
    float step = 6.2831853 / float(ROCK_SIDES);
    float angle = (index + 0.35 * (hash(index + 5.0, seed) - 0.5)) * step - 3.14159265;
    return (0.68 + 0.27 * hash(index, seed)) * vec2(cos(angle), sin(angle));
}

// A small piece of rock: a polygon with straight sides and uneven corners, each facet
// between the middle and a side shaded differently, darkening towards the edge.
vec4 rock(vec2 c) {
    float turn = (atan(c.y, c.x) + 3.14159265) / (6.2831853 / float(ROCK_SIDES));
    float side = floor(turn);
    // Corners are a little off their even spacing, so look at the facets either side too.
    for (float d = -1.0; d <= 1.0; d += 1.0) {
        float i = mod(side + d + float(ROCK_SIDES), float(ROCK_SIDES));
        vec2 a = corner(i, vSeed);
        vec2 b = corner(mod(i + 1.0, float(ROCK_SIDES)), vSeed);
        // Inside the triangle of the middle and this side.
        float outside = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
        bool between = a.x * c.y - a.y * c.x >= 0.0 && c.x * b.y - c.y * b.x >= 0.0;
        if (between && outside >= 0.0) {
            float inset = outside / length(b - a);
            float facet = 0.55 + 0.45 * hash(i + 17.0, vSeed);
            float rim = 0.65 + 0.35 * smoothstep(0.0, 0.25, inset);
            return vec4(vColor.rgb * facet * rim, vColor.a);
        }
    }
    discard;
}

void main() {
    if (vShape == ROCK) {
        FragColor = rock(vCorner);
        return;
    }
    float strength = vShape == BEAM ? beam(vCorner)
                   : vShape == GLOW ? glow(vCorner)
                   : smoke(vCorner);
    FragColor = vec4(vColor.rgb, vColor.a * strength);
}
