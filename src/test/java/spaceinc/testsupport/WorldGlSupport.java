package spaceinc.testsupport;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;

/**
 * Helpers for the graphics tests of space and flight: a blank window to draw on, reading
 * back what was drawn, and looking up the graphics card objects behind a game object.
 */
public final class WorldGlSupport {
    private WorldGlSupport() {}

    /** A black window of the test size, ready to be drawn on. */
    public static void clearScreen() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glDisable(GL_SCISSOR_TEST);
        glDisable(GL_BLEND);
        glViewport(0, 0, TestGames.WIDTH, TestGames.HEIGHT);
        glClearColor(0f, 0f, 0f, 1f);
        glDepthMask(true);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    public static BufferedImage picture() {
        return Graphics.capture(TestGames.WIDTH, TestGames.HEIGHT);
    }

    /** Pixels that are not black in a square of this half width around a point. */
    static int litAround(BufferedImage picture, int x, int y, int half) {
        int lit = 0;
        for (int py = Math.max(0, y - half); py < Math.min(picture.getHeight(), y + half); py++) {
            for (int px = Math.max(0, x - half); px < Math.min(picture.getWidth(), x + half); px++) {
                if ((picture.getRGB(px, py) & 0xFFFFFF) != 0) lit++;
            }
        }
        return lit;
    }

    public static int litMiddle(BufferedImage picture, int half) {
        return litAround(picture, picture.getWidth() / 2, picture.getHeight() / 2, half);
    }

    /** The graphics card name an object keeps in one of its private fields. */
    public static int handle(Object owner, String fieldName) {
        try {
            Field field = owner.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.getInt(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(owner.getClass().getSimpleName() + " has no number " + fieldName, e);
        }
    }
}
