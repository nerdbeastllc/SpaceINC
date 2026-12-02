package spaceinc.render;

import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenPixels;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/** The off-screen images the jump gates are drawn with. */
@GraphicsTest
class RenderTargetTest {
    private RenderTarget target;

    @AfterEach
    void dispose() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        if (target != null) target.dispose();
    }

    private static int[] viewport() {
        int[] viewport = new int[4];
        glGetIntegerv(GL_VIEWPORT, viewport);
        return viewport;
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void bindingStartsDrawingIntoACompleteImageOfThatSize(boolean depth) {
        target = new RenderTarget(depth);

        target.bind(64, 32);

        assertArrayEquals(new int[] { 0, 0, 64, 32 }, viewport());
        assertEquals(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(GL_FRAMEBUFFER));
        assertEquals(depth ? GL_RENDERBUFFER : GL_NONE, glGetFramebufferAttachmentParameteri(GL_FRAMEBUFFER,
            GL_DEPTH_ATTACHMENT, GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE));
    }

    @Test
    void whatIsDrawnStaysInTheImageWhileTheSizeIsTheSame() {
        target = new RenderTarget(false);
        target.bind(16, 16);
        glClearColor(1f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        glClearColor(0f, 0f, 0f, 1f);
        int texture = target.texture();
        glBindFramebuffer(GL_FRAMEBUFFER, 0);

        target.bind(16, 16);

        assertEquals(texture, target.texture());
        assertEquals(0xFF0000, ScreenPixels.at(Graphics.capture(16, 16), 8f, 8f));
    }

    private static int textureWidth(int texture) {
        glBindTexture(GL_TEXTURE_2D, texture);
        int width = glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH);
        glBindTexture(GL_TEXTURE_2D, 0);
        return width;
    }

    @ParameterizedTest
    @CsvSource({ "32, 16", "16, 32" })
    void aNewSizeMakesTheImageAgain(int width, int height) {
        target = new RenderTarget(true);
        target.bind(16, 16);

        target.bind(width, height);

        assertEquals(width, textureWidth(target.texture()));
        assertArrayEquals(new int[] { 0, 0, width, height }, viewport());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void disposingFreesTheImageAndItCanBeBoundAgain(boolean depth) {
        target = new RenderTarget(depth);
        target.dispose();
        target.bind(16, 16);
        int texture = target.texture();
        glBindFramebuffer(GL_FRAMEBUFFER, 0);

        target.dispose();
        assertFalse(glIsTexture(texture));
        target.dispose();
        target.bind(16, 16);

        assertTrue(glIsTexture(target.texture()));
    }
}
