package spaceinc.render;

import spaceinc.game.GameState;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.WorldGlSupport;

import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL15.glIsBuffer;
import static org.lwjgl.opengl.GL30.glIsVertexArray;

/** Drawing the asteroids, which must appear where picking says they are. */
@GraphicsTest
class AsteroidFieldDrawTest {
    private static final float ASPECT = (float) TestGames.WIDTH / TestGames.HEIGHT;

    private static Shader shader;

    private GameState game;
    private AsteroidField lone;

    @BeforeAll
    static void compile() {
        shader = new Shader("shaders/asteroid.vert", "shaders/asteroid.frag");
    }

    @AfterAll
    static void disposeShader() {
        if (shader != null) shader.dispose();
    }

    @BeforeEach
    void oneAsteroid() {
        game = TestGames.sol();
        lone = new AsteroidField(1, 0);
        game.camera.restoreZoom(12f);
    }

    @AfterEach
    void disposeField() {
        lone.dispose();
    }

    private Vector3f asteroidAt(float time) {
        return lone.getTargetInfo(0, () -> time).getPosition();
    }

    /** The picture of the field with the camera centred on a point. */
    private BufferedImage drawLookingAt(Vector3f point) {
        game.camera.update(100f, point, ASPECT);
        WorldGlSupport.clearScreen();
        lone.draw(shader, game);
        return WorldGlSupport.picture();
    }

    @ParameterizedTest
    @ValueSource(floats = {0f, 4000f})
    void anAsteroidIsDrawnWhereItIsSaidToBe(float time) {
        game.starSystem.setOrbitSeconds(time);

        BufferedImage picture = drawLookingAt(asteroidAt(time));

        assertTrue(WorldGlSupport.litMiddle(picture, 30) > 50);
    }

    @Test
    void anAsteroidMovesOnWithTheClock() {
        Vector3f first = asteroidAt(0f);
        game.starSystem.setOrbitSeconds(4000.0);

        BufferedImage picture = drawLookingAt(first);

        assertEquals(0, WorldGlSupport.litMiddle(picture, 100));
    }

    @Test
    void asteroidsAreLitInASystemOfSeveralStars() {
        game = TestGames.in("RIGEL");
        game.camera.restoreZoom(12f);

        BufferedImage picture = drawLookingAt(asteroidAt(0f));

        assertTrue(WorldGlSupport.litMiddle(picture, 30) > 50);
    }

    @Test
    void theShapeIsSentToTheGraphicsCardOnlyOnce() {
        drawLookingAt(asteroidAt(0f));
        int first = WorldGlSupport.handle(lone, "vao");

        drawLookingAt(asteroidAt(0f));

        assertEquals(first, WorldGlSupport.handle(lone, "vao"));
        assertTrue(glIsVertexArray(first));
    }

    @Test
    void disposingFreesEverythingSentToTheGraphicsCard() {
        AsteroidField field = new AsteroidField(2, 2);
        field.draw(shader, game);

        field.dispose();

        assertFalse(glIsVertexArray(WorldGlSupport.handle(field, "vao")));
        for (String buffer : new String[] {"vbo", "ebo", "instanceVbo"}) {
            assertFalse(glIsBuffer(WorldGlSupport.handle(field, buffer)), buffer);
        }
    }
}
