package spaceinc;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/** The shapes the game is built from, and that they draw. */
@GraphicsTest
class MeshTest {
    private static final int SIZE = 200;

    private final List<Mesh> made = new ArrayList<>();

    private Mesh keep(Mesh mesh) {
        made.add(mesh);
        return mesh;
    }

    @AfterEach
    void dispose() {
        made.forEach(Mesh::dispose);
    }

    /** Draws a mesh in white on black, seen straight on, with one unit as fifty pixels. */
    private static BufferedImage drawFlat(Mesh mesh, Matrix4f view) {
        Shader shader = new Shader("shaders/line.vert", "shaders/line.frag");
        clear();
        shader.use();
        shader.setMat4("uView", view);
        shader.setMat4("uProjection", new Matrix4f().ortho(-2f, 2f, -2f, 2f, -10f, 10f));
        shader.setVec3("uColor", 1f, 1f, 1f);
        shader.setFloat("uOpacity", 1f);
        mesh.draw();
        shader.dispose();
        return Graphics.capture(SIZE, SIZE);
    }

    private static void clear() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, SIZE, SIZE);
        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    private static boolean white(BufferedImage picture, int x, int y) {
        return ScreenPixels.at(picture, x, y) == 0xFFFFFF;
    }

    private static int whitePixels(BufferedImage picture) {
        return ScreenPixels.count(picture, new WindowRect(0f, 0f, SIZE, SIZE), c -> c == 0xFFFFFF);
    }

    @Test
    void theQuadCoversTheSquareFromMinusOneToOne() {
        BufferedImage picture = drawFlat(keep(Mesh.createQuad()), new Matrix4f());

        assertEquals(100 * 100, whitePixels(picture));
        assertTrue(white(picture, 51, 51) && white(picture, 148, 148));
    }

    @Test
    void anOrbitCircleIsDrawnAsAThinClosedLine() {
        BufferedImage picture = drawFlat(keep(Mesh.createOrbitCircle(360, 1.5f)),
            new Matrix4f().rotateX((float) Math.PI / 2f));

        int lit = whitePixels(picture);
        assertTrue(lit > 300 && lit < 700, "pixels " + lit);
        assertFalse(white(picture, 100, 100));
    }

    @ParameterizedTest
    @ValueSource(floats = { 1f, 36f })
    void anOrbitCirclesPointsLieOnItsRadius(float radius) {
        ScreenMeshData data = ScreenMeshData.read(keep(Mesh.createOrbitCircle(12, radius)));

        assertEquals(12, data.vertices().size());
        assertTrue(data.vertices().stream()
            .allMatch(v -> Math.abs(v.position().length() - radius) < 1e-3f && v.position().y == 0f));
    }

    @Test
    void aRingIsFlatWithAHoleInTheMiddle() {
        Mesh ring = keep(Mesh.createRing(90, 1f, 1.5f));

        // Seen from below, which is the side the ring's triangles face; the game draws both sides.
        BufferedImage picture = drawFlat(ring, new Matrix4f().rotateX((float) -Math.PI / 2f));
        ScreenMeshData data = ScreenMeshData.read(ring);

        assertFalse(white(picture, 100, 100));
        assertEquals(Math.PI * (75 * 75 - 50 * 50), whitePixels(picture), 250.0);
        for (ScreenMeshData.Vertex v : data.vertices()) {
            assertEquals(v.v() == 0f ? 1f : 1.5f, v.position().length(), 1e-4f);
        }
    }

    @Test
    void aSphereIsRoundWithItsNormalsPointingOut() {
        Mesh sphere = keep(Mesh.createSphere(20, 30));

        ScreenMeshData data = ScreenMeshData.read(sphere);

        assertEquals(21 * 31, data.vertices().size());
        assertEquals(20 * 30 * 6, data.indices().length);
        assertTrue(data.vertices().stream().allMatch(v -> Math.abs(v.position().length() - 1f) < 1e-5f
            && v.normal().distance(v.position()) < 1e-6f));
        assertTrue(data.triangles().stream().filter(t -> t.facing().length() > 1e-6f)
            .allMatch(t -> t.facing().dot(t.middle()) > 0f));
    }

    @Test
    void aSphereIsDrawnAsADiscOfItsRadius() {
        BufferedImage picture = drawFlat(keep(Mesh.createSphere(40, 60)), new Matrix4f());

        assertEquals(Math.PI * 50 * 50, whitePixels(picture), 200.0);
    }

    @Test
    void prominencesRiseFromTheSurfaceAndAreAlwaysTheSame() {
        ScreenMeshData first = ScreenMeshData.read(keep(Mesh.createProminences(26, 32)));

        ScreenMeshData second = ScreenMeshData.read(keep(Mesh.createProminences(26, 32)));

        assertEquals(26 * 33 * 2, first.vertices().size());
        assertEquals(first.vertices(), second.vertices());
        assertTrue(first.vertices().stream()
            .allMatch(v -> v.position().length() > 0.93f && v.position().length() < 1.5f));
        assertTrue(first.vertices().stream().anyMatch(v -> v.position().length() > 1.2f));
    }

    @Test
    void aSingleProminenceCanBeMade() {
        assertEquals(10, ScreenMeshData.read(keep(Mesh.createProminences(1, 4))).vertices().size());
    }

    private static boolean unitNormals(ScreenMeshData data) {
        return data.vertices().stream().allMatch(v -> Math.abs(v.normal().length() - 1f) < 1e-4f);
    }

    private static boolean knownMaterials(ScreenMeshData data) {
        return data.vertices().stream().allMatch(v -> v.u() == 0.1f || v.u() == 0.5f || v.u() == 0.9f);
    }

    @Test
    void theShipIsSymmetricalAndPointsForward() {
        ScreenMeshData ship = ScreenMeshData.read(keep(Mesh.createSpaceship()));

        assertTrue(unitNormals(ship) && knownMaterials(ship));
        assertEquals(1.8f, ship.vertices().stream().map(v -> v.position().z).max(Float::compare).orElseThrow());
        for (ScreenMeshData.Vertex v : ship.vertices()) {
            Vector3f mirrored = new Vector3f(v.position()).mul(-1f, 1f, 1f);
            assertTrue(ship.vertices().stream().anyMatch(o -> o.position().distance(mirrored) < 1e-4f),
                v.position().toString());
        }
    }

    @Test
    void theStationIsARingAroundASpire() {
        ScreenMeshData station = ScreenMeshData.read(keep(Mesh.createStation()));

        assertTrue(unitNormals(station) && knownMaterials(station));
        assertTrue(station.vertices().stream().allMatch(v -> Math.abs(v.position().y) <= 1.6f
            && radial(v.position()) <= 2.2f));
        assertTrue(station.triangles().stream().filter(t -> t.isEveryCorner(v -> radial(v.position()) < 0.46f))
            .allMatch(t -> t.facing().dot(new Vector3f(t.middle().x, 0f, t.middle().z)) > 0f));
    }

    /** How far a point is from the upright axis. */
    private static float radial(Vector3f p) {
        return (float) Math.hypot(p.x, p.z);
    }

    private static long count(List<ScreenMeshData.Triangle> triangles, Predicate<ScreenMeshData.Triangle> in) {
        return triangles.stream().filter(in).count();
    }

    @Test
    @Disabled("BUG: the ship's hull triangles are wound inside out, so culling hides the near side")
    void theShipsHullFacesOutward() {
        // The main hull is the first twelve triangles, around this point.
        List<ScreenMeshData.Triangle> hull = ScreenMeshData.read(keep(Mesh.createSpaceship()))
            .triangles().subList(0, 12);
        Vector3f inside = new Vector3f(0f, 0.05f, -0.2f);

        assertEquals(0, count(hull, t -> t.facing().dot(t.middle().sub(inside)) <= 0f));
    }

    @Test
    @Disabled("BUG: the station's trade ring is wound inside out, so culling hides the near side")
    void theStationsRingFacesOutward() {
        List<ScreenMeshData.Triangle> ring = ScreenMeshData.read(keep(Mesh.createStation())).triangles()
            .stream().filter(t -> t.isEveryCorner(v -> radial(v.position()) > 1.44f)).toList();

        assertEquals(0, count(ring, t -> {
            Vector3f middle = t.middle();
            // The middle of the ring's cross section, in the direction of this triangle.
            Vector3f core = new Vector3f(middle.x, 0f, middle.z).normalize(1.8f);
            return t.facing().dot(middle.sub(core)) <= 0f;
        }));
    }

    /** The ship seen from straight behind, lit as the game lights it. */
    private static BufferedImage shipFromBehind(Mesh ship) {
        Shader shader = new Shader("shaders/ship.vert", "shaders/ship.frag");
        clear();
        shader.use();
        shader.setMat4("uModel", new Matrix4f());
        shader.setMat4("uView", new Matrix4f().lookAt(new Vector3f(0f, 0f, -5f), new Vector3f(),
            new Vector3f(0f, 1f, 0f)));
        shader.setMat4("uProjection", new Matrix4f().ortho(-2f, 2f, -2f, 2f, 0.1f, 20f));
        shader.setFloat("uThrust", 1f);
        ship.draw();
        shader.dispose();
        return Graphics.capture(SIZE, SIZE);
    }

    @Test
    @Disabled("BUG: the engine nozzles face forward, so the thrusters do not show from behind")
    void theThrustersGlowWhenSeenFromBehind() {
        BufferedImage picture = shipFromBehind(keep(Mesh.createSpaceship()));

        // A nozzle sits at 0.32 to each side; blue is its glow.
        int nozzle = ScreenPixels.at(picture, 100 - 16, 100 - 2);

        assertTrue(ScreenPixels.blue(nozzle) > 200, Integer.toHexString(nozzle));
    }

    @Test
    void disposingAMeshFreesItsBuffers() {
        Mesh mesh = Mesh.createQuad();
        int buffer = ScreenMeshData.intField(mesh, "vbo");
        int array = ScreenMeshData.intField(mesh, "vao");

        mesh.dispose();

        assertFalse(org.lwjgl.opengl.GL15.glIsBuffer(buffer));
        assertFalse(glIsVertexArray(array));
    }
}
