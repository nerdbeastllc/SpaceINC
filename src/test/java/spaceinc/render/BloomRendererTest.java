package spaceinc.render;

import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/** The off-screen scene and the glow added to its bright parts. */
@GraphicsTest
class BloomRendererTest {
    private static final int SIZE = 256;

    private Mesh quad;
    private BloomRenderer bloom;

    @BeforeEach
    void create() {
        quad = Mesh.createQuad();
        bloom = new BloomRenderer(SIZE, SIZE, quad);
    }

    @AfterEach
    void dispose() {
        bloom.dispose();
        quad.dispose();
        glClearColor(0f, 0f, 0f, 1f);
    }

    /** Composites a scene that is black but for a square of this grey level in the middle. */
    private BufferedImage squareOf(float level, float exposure) {
        bloom.beginScene();
        glEnable(GL_SCISSOR_TEST);
        glScissor(112, 112, 32, 32);
        glClearColor(level, level, level, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        glDisable(GL_SCISSOR_TEST);
        bloom.endSceneAndComposite(bloom.sceneColor(), exposure);
        return Graphics.capture(SIZE, SIZE);
    }

    private static int brightnessAt(BufferedImage picture, int x, int y) {
        return ScreenPixels.brightness(ScreenPixels.at(picture, x, y));
    }

    @Test
    void aVeryBrightPartGlowsBeyondItsEdges() {
        BufferedImage picture = squareOf(8f, 1.15f);

        assertTrue(brightnessAt(picture, 128, 128) > 720, "the square itself");
        assertTrue(brightnessAt(picture, 150, 128) > 60, "just beside it");
        assertTrue(brightnessAt(picture, 150, 128) > brightnessAt(picture, 170, 128), "fading outwards");
        assertTrue(brightnessAt(picture, 8, 8) < 10, "far away");
    }

    @Test
    void anOrdinaryPartDoesNotGlow() {
        BufferedImage picture = squareOf(0.6f, 1.15f);

        assertTrue(brightnessAt(picture, 128, 128) > 300);
        assertEquals(0, brightnessAt(picture, 150, 128));
    }

    @Test
    void moreExposureMakesABrighterPicture() {
        int dim = brightnessAt(squareOf(0.3f, 0.5f), 128, 128);

        int bright = brightnessAt(squareOf(0.3f, 2.0f), 128, 128);

        assertTrue(bright > dim + 100, dim + " and " + bright);
    }

    @Test
    void theNextSceneStartsBlank() {
        squareOf(8f, 1.15f);
        bloom.beginScene();
        bloom.endSceneAndComposite(bloom.sceneColor(), 1.15f);

        assertEquals(0, ScreenPixels.lit(Graphics.capture(SIZE, SIZE), new WindowRect(0f, 0f, SIZE, SIZE)));
    }

    private static int[] sizeOf(int texture) {
        glBindTexture(GL_TEXTURE_2D, texture);
        int[] size = { glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH),
            glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_HEIGHT) };
        glBindTexture(GL_TEXTURE_2D, 0);
        return size;
    }

    @Test
    void theSceneHasColourAndDepthOfTheAskedSize() {
        assertEquals(SIZE, sizeOf(bloom.sceneColor())[0]);
        assertEquals(SIZE, sizeOf(bloom.sceneDepth())[1]);
        bloom.beginScene();

        assertEquals(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(GL_FRAMEBUFFER));
    }

    @ParameterizedTest
    @CsvSource({ "320, 200", "320, 256", "256, 200" })
    void resizingRemakesTheScene(int width, int height) {
        bloom.resize(width, height);

        int[] size = sizeOf(bloom.sceneColor());

        assertEquals(width, size[0]);
        assertEquals(height, size[1]);
    }

    @ParameterizedTest
    @CsvSource({ "0, 200", "200, 0", "-1, 200", "200, -1", "256, 256" })
    void aSizeThatIsEmptyOrUnchangedIsIgnored(int width, int height) {
        bloom.resize(400, 300);
        bloom.resize(SIZE, SIZE);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        int before = sizeOf(bloom.sceneColor())[0];

        bloom.resize(width, height);

        assertEquals(before, sizeOf(bloom.sceneColor())[0]);
    }

    @Test
    void aWindowWithNoSizeStillGetsOnePixel() {
        BloomRenderer tiny = new BloomRenderer(0, -5, quad);

        int[] size = sizeOf(tiny.sceneColor());
        tiny.beginScene();
        tiny.endSceneAndComposite(tiny.sceneColor(), 1f);
        tiny.dispose();

        assertEquals(1, size[0]);
        assertEquals(1, size[1]);
    }
}
