package spaceinc.render;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/** Jump gates drawn over a finished scene. */
@GraphicsTest
class JumpGateRendererTest {
    private static final int WIDTH = 640;
    private static final int HEIGHT = 400;
    private static final WindowRect ALL = new WindowRect(0f, 0f, WIDTH, HEIGHT);

    private GameState game;
    private Mesh quad;
    private BloomRenderer bloom;
    private JumpGateRenderer gates;
    /** The destinations whose stars were painted into a preview, in order. */
    private final List<StarSystem.StarType> previewed = new ArrayList<>();

    @BeforeEach
    void create() {
        // Vega has no well, so only the gates a test adds bend the light.
        game = TestGames.in("VEGA");
        Graphics.resize(game, WIDTH, HEIGHT);
        quad = Mesh.createQuad();
        bloom = new BloomRenderer(WIDTH, HEIGHT, quad);
        gates = new JumpGateRenderer(quad, (type, position, radius, from, time) -> previewed.add(type));
        game.starSystem.jumpGates.clear();
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);
    }

    @AfterEach
    void dispose() {
        gates.dispose();
        bloom.dispose();
        quad.dispose();
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glClearColor(0f, 0f, 0f, 1f);
    }

    private StarSystem.JumpGate gate(String destination, boolean frontier, Vector3f at) {
        StarSystem.JumpGate gate = new StarSystem.JumpGate(destination, destination, frontier, at);
        game.starSystem.jumpGates.add(gate);
        return gate;
    }

    /** A plain grey scene with the gates drawn over it, as a texture. */
    private int apply() {
        bloom.beginScene();
        glClearColor(0.3f, 0.3f, 0.3f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        return gates.apply(game, bloom.sceneColor(), bloom.sceneDepth());
    }

    private static BufferedImage read(int texture) {
        int frame = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, frame);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0);
        BufferedImage picture = Graphics.capture(WIDTH, HEIGHT);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glDeleteFramebuffers(frame);
        return picture;
    }

    @Test
    void withNoGatesTheSceneIsLeftAsItIs() {
        assertEquals(bloom.sceneColor(), apply());
        assertTrue(previewed.isEmpty());
        assertTrue(glIsEnabled(GL_DEPTH_TEST));
    }

    @Test
    void aGateBehindTheCameraIsNotDrawn() {
        gate("VEGA", true, towards(-20f, 0f));

        assertEquals(bloom.sceneColor(), apply());
        assertTrue(previewed.isEmpty());
    }

    @Test
    void aGateInViewShowsItsDestinationInADarkDiscOnTheScene() {
        // Far enough off that its pull on the light stays near the middle of the view.
        gate("SIRIUS", false, towards(8f, 0f));

        int picture = apply();

        assertNotEquals(bloom.sceneColor(), picture);
        assertEquals(StarSystemConfig.loadSystemStars("SIRIUS", "SIRIUS", StarSystem.StarType.A_WHITE_BLUE).size(),
            previewed.size());
        BufferedImage seen = read(picture);
        // Untouched away from the gate.
        ScreenPixels.assertColor(0x4D4D4D, ScreenPixels.at(seen, 5f, 5f));
        assertNotEquals(0x4D4D4D, ScreenPixels.at(seen, WIDTH * 0.5f, HEIGHT * 0.5f));
    }

    /** How much redder than blue the picture is in total, with one gate of this kind on it. */
    private long warmthWithGate(boolean frontier) {
        game.starSystem.jumpGates.clear();
        gate("VEGA", frontier, towards(4f, 0f));
        BufferedImage seen = read(apply());
        long warmth = 0;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int color = ScreenPixels.at(seen, x, y);
                warmth += ScreenPixels.red(color) - ScreenPixels.blue(color);
            }
        }
        return warmth;
    }

    @Test
    void frontierGatesHaveAWarmerRimThanFederationGates() {
        long federation = warmthWithGate(false);

        long frontier = warmthWithGate(true);

        assertTrue(frontier > federation + 50_000, frontier + " and " + federation);
    }

    /** A place on the way from the camera to the middle of the view, nudged sideways. */
    private Vector3f towards(float share, float aside) {
        return new Vector3f(game.camera.getEyePos()).lerp(ScreenScenes.EMPTY_SPACE, share).add(aside, 0f, -aside);
    }

    /** The stars painted into the previews of these destinations, in this order. */
    private List<StarSystem.StarType> starsOf(String... systemIds) {
        return Arrays.stream(systemIds).map(game.galaxyMap::findById)
            .flatMap(n -> StarSystemConfig.loadSystemStars(n.id, n.name, n.starType).stream())
            .map(star -> star.starType).toList();
    }

    @ParameterizedTest
    @CsvSource({ "1.6, TEIDE, BETELGEUSE", "0.6, BETELGEUSE, TEIDE" })
    void severalGatesAreDrawnFarthestFirstOneOverTheOther(float second, String farther, String nearer) {
        gate("BETELGEUSE", true, towards(1f, 0f));
        int one = apply();
        gate("TEIDE", false, towards(second, 3f));
        previewed.clear();

        int two = apply();

        assertNotEquals(one, two);
        assertNotEquals(bloom.sceneColor(), two);
        assertEquals(starsOf(farther, nearer), previewed);
    }

    @Test
    void aThirdGateReusesTheFirstImage() {
        gate("VEGA", true, towards(1f, 0f));
        int one = apply();
        gate("SIRIUS", false, towards(0.9f, 3f));
        gate("CRAB", true, towards(1.1f, -3f));

        assertEquals(one, apply());
    }

    @Test
    void aFarGateStaysLargeEnoughToSee() {
        gate("VEGA", true, towards(60f, 0f));

        BufferedImage seen = read(apply());

        assertTrue(ScreenPixels.count(seen, ALL, c -> c != 0x4D4D4D) > 100);
    }

    @Test
    void aGateTheCameraIsInsideStillDraws() {
        gate("VEGA", true, new Vector3f(game.camera.getEyePos()).add(0f, 0.5f, 0f));

        assertNotEquals(bloom.sceneColor(), apply());
    }
}
