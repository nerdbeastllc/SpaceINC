#version 330 core
// Camera-facing quads for glowing effects, built on the CPU by FxBatch.
layout (location = 0) in vec3 aPos;
layout (location = 1) in vec2 aCorner;
layout (location = 2) in vec4 aColor;
layout (location = 3) in vec2 aShapeSeed;

out vec2 vCorner;
out vec4 vColor;
flat out int vShape;
out float vSeed;

uniform mat4 uView;
uniform mat4 uProjection;

void main() {
    vCorner = aCorner;
    vColor = aColor;
    vShape = int(aShapeSeed.x + 0.5);
    vSeed = aShapeSeed.y;
    gl_Position = uProjection * uView * vec4(aPos, 1.0);
}
