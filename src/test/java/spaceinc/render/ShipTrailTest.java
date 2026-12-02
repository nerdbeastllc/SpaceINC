package spaceinc.render;

import spaceinc.ship.Ship;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.WorldGlSupport;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.glIsEnabled;
import static org.lwjgl.opengl.GL15.glIsBuffer;
import static org.lwjgl.opengl.GL30.glIsVertexArray;

/** The glowing trail behind the ship. */
@GraphicsTest
class ShipTrailTest {
    private static final float STEP = 0.05f;
    /** Looks straight down on a square 100 km on a side, centred on the origin: 10 px to the km across. */
    private static final Matrix4f VIEW = new Matrix4f().lookAt(0f, 100f, 0f, 0f, 0f, 0f, 0f, 0f, -1f);
    private static final Matrix4f PROJECTION = new Matrix4f().ortho(-72f, 72f, -45f, 45f, 1f, 200f);

    private static Shader shader;

    private Ship ship;

    @BeforeAll
    static void compile() {
        shader = new Shader("shaders/line.vert", "shaders/line.frag");
    }

    @AfterAll
    static void disposeShader() {
        if (shader != null) shader.dispose();
    }

    @BeforeEach
    void shipWithATrail() {
        ship = new Ship();
        ship.position.set(-40f, 0f, 0f);
        ship.initTrail();
    }

    @AfterEach
    void dispose() {
        ship.dispose();
    }

    private void flyEast(int frames) {
        Vector3f east = new Vector3f(1f, 0f, 0f);
        for (int i = 0; i < frames; i++) ship.update(STEP, east, false);
    }

    private BufferedImage draw() {
        WorldGlSupport.clearScreen();
        ship.drawTrail(shader, VIEW, PROJECTION);
        return WorldGlSupport.picture();
    }

    private static int screenX(float worldX) {
        return Math.round(TestGames.WIDTH * 0.5f + worldX * 10f);
    }

    private static int brightestRed(BufferedImage picture, int x) {
        int best = 0;
        for (int y = picture.getHeight() / 2 - 4; y <= picture.getHeight() / 2 + 4; y++) {
            for (int px = x - 8; px <= x + 8; px++) best = Math.max(best, picture.getRGB(px, y) >> 16 & 255);
        }
        return best;
    }

    @Test
    void aSinglePointDrawsNothing() {
        flyEast(1);

        BufferedImage picture = draw();

        assertEquals(0, WorldGlSupport.litMiddle(picture, 800));
    }

    @Test
    void theTrailRunsBehindTheShipAndFadesAway() {
        ship.yaw = (float) Math.PI / 2f;
        flyEast(40);

        BufferedImage picture = draw();

        int near = brightestRed(picture, screenX(ship.position.x - 4f));
        int tail = brightestRed(picture, screenX(-36f));
        assertTrue(near > tail && tail > 0, near + " near the ship, " + tail + " at the tail");
        assertEquals(0, brightestRed(picture, screenX(ship.position.x + 5f)), "nothing ahead of the ship");
        assertFalse(glIsEnabled(GL_BLEND), "blending is switched off again");
    }

    @Test
    void theOldestPointsDropOffALongTrail() {
        ship.yaw = (float) Math.PI / 2f;
        ship.position.set(-60f, 0f, 0f);
        flyEast(120);

        BufferedImage picture = draw();

        // Ninety points, one a frame at 20 km/s, reach about 90 km back, short of where the ship began.
        assertTrue(ship.position.x > 40f, "flew to " + ship.position.x);
        assertEquals(0, brightestRed(picture, screenX(-55f)));
        assertTrue(brightestRed(picture, screenX(ship.position.x - 10f)) > 0);
    }

    @Test
    void disposingFreesTheTrail() {
        int vao = WorldGlSupport.handle(ship, "trailVao");
        int vbo = WorldGlSupport.handle(ship, "trailVbo");
        flyEast(3);
        draw();

        ship.dispose();

        assertFalse(glIsVertexArray(vao));
        assertFalse(glIsBuffer(vbo));
    }
}
