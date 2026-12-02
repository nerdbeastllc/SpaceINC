package spaceinc.render.fx;

import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Flat quads for glowing effects, collected on the CPU before they go to the GPU in one draw.
 * Each quad faces the camera: a ribbon along a line, or a square around a point. The
 * fragment shader gives each its look from the quad's shape and its corner coordinates.
 * Each vertex is position (3), corner (2), colour (4), shape (1) and seed (1).
 */
final class FxBatch {
    /** How a quad is drawn by the effect shader. */
    enum Shape {
        /** Bright down the middle of a ribbon, fading to its edges. */
        BEAM,
        /** A soft round glow, brightest in the middle. */
        GLOW,
        /** A soft, lumpy puff. */
        SMOKE,
        /** A small, hard-edged, irregular piece of rock. */
        ROCK
    }

    static final int FLOATS_PER_VERTEX = 11;
    private static final int VERTICES_PER_QUAD = 6;
    private static final int[] CORNER_ORDER = {0, 1, 2, 0, 2, 3};
    private static final float[][] CORNERS = {{-1f, -1f}, {1f, -1f}, {1f, 1f}, {-1f, 1f}};

    private final float[] data;
    private final Vector3f eye = new Vector3f();
    private final Vector3f right = new Vector3f(1f, 0f, 0f);
    private final Vector3f up = new Vector3f(0f, 1f, 0f);
    private int floats;

    FxBatch(int maxQuads) {
        data = new float[maxQuads * VERTICES_PER_QUAD * FLOATS_PER_VERTEX];
    }

    /** Where the camera is and which ways are right and up on the screen, for facing quads at it. */
    void faceCamera(Vector3f cameraEye, Vector3f screenRight, Vector3f screenUp) {
        eye.set(cameraEye);
        right.set(screenRight);
        up.set(screenUp);
    }

    void clear() {
        floats = 0;
    }

    /** True when no more quads fit until the batch is drawn and cleared. */
    boolean isFull() {
        return floats + VERTICES_PER_QUAD * FLOATS_PER_VERTEX > data.length;
    }

    int vertexCount() {
        return floats / FLOATS_PER_VERTEX;
    }

    float[] data() {
        return data;
    }

    /** A ribbon this wide from one point to the next, turned to face the camera. */
    void ribbon(Vector3f from, Vector3f to, float width, Vector4f color) {
        Vector3f side = new Vector3f(to).sub(from).cross(new Vector3f(eye).sub(from));
        if (side.lengthSquared() < 1e-12f) return;
        side.normalize(width * 0.5f);
        Vector3f[] at = {
            new Vector3f(from).sub(side), new Vector3f(from).add(side),
            new Vector3f(to).add(side), new Vector3f(to).sub(side)
        };
        // Across the ribbon runs from -1 to 1, which the shader fades to the edges.
        float[][] corners = {{-1f, -1f}, {-1f, 1f}, {1f, 1f}, {1f, -1f}};
        quad(at, corners, color, new float[] {Shape.BEAM.ordinal(), 0f});
    }

    /**
     * A ribbon through each point in turn. Each bend gets a round joint, which fades the same
     * way as the ribbon, so no gap shows on the outside of a sharp bend.
     */
    void ribbons(Vector3f[] points, float width, Vector4f color) {
        for (int i = 1; i < points.length; i++) {
            ribbon(points[i - 1], points[i], width, color);
            if (i < points.length - 1) sprite(points[i], width * 0.5f, 0f, color, Shape.GLOW, 0f);
        }
    }

    /**
     * A square facing the camera, centred on a point.
     *
     * @param radius half the width of the square
     * @param turn   how far the square is turned, in radians, which spins a rock
     */
    void sprite(Vector3f center, float radius, float turn, Vector4f color, Shape shape, float seed) {
        float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
        Vector3f[] at = new Vector3f[4];
        for (int c = 0; c < 4; c++) {
            float x = CORNERS[c][0] * cos - CORNERS[c][1] * sin;
            float y = CORNERS[c][0] * sin + CORNERS[c][1] * cos;
            at[c] = new Vector3f(center).fma(x * radius, right).fma(y * radius, up);
        }
        quad(at, CORNERS, color, new float[] {shape.ordinal(), seed});
    }

    private void quad(Vector3f[] at, float[][] corners, Vector4f color, float[] shapeAndSeed) {
        if (isFull()) return;
        for (int c : CORNER_ORDER) {
            put(at[c].x, at[c].y, at[c].z);
            put(corners[c][0], corners[c][1]);
            put(color.x, color.y, color.z, color.w);
            put(shapeAndSeed);
        }
    }

    private void put(float... values) {
        System.arraycopy(values, 0, data, floats, values.length);
        floats += values.length;
    }
}
