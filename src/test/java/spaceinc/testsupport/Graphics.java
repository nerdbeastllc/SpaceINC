package spaceinc.testsupport;

import spaceinc.game.GameState;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.MemoryUtil;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * A hidden window with an OpenGL context, shared by all graphics tests. Where there is no
 * display or no suitable graphics card, those tests are skipped. After each test it
 * fails if OpenGL reported an error.
 */
public final class Graphics implements BeforeAllCallback, AfterEachCallback {
    private static long window = 0L;

    @Override
    public void beforeAll(ExtensionContext context) {
        if (window == 0L) window = open();
        Assumptions.assumeTrue(window != 0L, "No display with OpenGL 3.3: graphics tests skipped");
        glfwMakeContextCurrent(window);
        prepare();
    }

    @Override
    public void afterEach(ExtensionContext context) {
        List<Integer> errors = new ArrayList<>();
        for (int error = glGetError(); error != GL_NO_ERROR && errors.size() < 20; error = glGetError()) {
            errors.add(error);
        }
        assertTrue(errors.isEmpty(), "OpenGL errors " + errors);
    }

    private static long open() {
        // GLFW's usual library needs the first thread on a Mac, which tests do not run on.
        if (System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("mac")) {
            Configuration.GLFW_LIBRARY_NAME.set("glfw_async");
        }
        if (!glfwInit()) return 0L;
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        long created = glfwCreateWindow(TestGames.WIDTH, TestGames.HEIGHT, "SpaceINC tests", 0L, 0L);
        if (created != 0L) {
            glfwMakeContextCurrent(created);
            GL.createCapabilities();
        }
        return created;
    }

    /** The drawing settings the game's own loop starts with. */
    private static void prepare() {
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        while (glGetError() != GL_NO_ERROR) {
            // Errors left by an earlier test class belong to that class.
        }
    }

    static long window() {
        return window;
    }

    /** Forgets the window, for a test that has shut GLFW down; the next test opens another. */
    public static void forget() {
        window = 0L;
    }

    /** Sizes the window and the game to match it. */
    public static void resize(GameState s, int width, int height) {
        glfwSetWindowSize(window, width, height);
        glfwPollEvents();
        s.resizeWindow(width, height);
        s.fbWidth = width;
        s.fbHeight = height;
    }

    /** The picture now in the window, top row first. */
    public static BufferedImage capture(int width, int height) {
        ByteBuffer pixels = MemoryUtil.memAlloc(width * height * 4);
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = ((height - 1 - y) * width + x) * 4;
                image.setRGB(x, y, (pixels.get(i) & 255) << 16 | (pixels.get(i + 1) & 255) << 8
                    | (pixels.get(i + 2) & 255));
            }
        }
        MemoryUtil.memFree(pixels);
        return image;
    }
}
