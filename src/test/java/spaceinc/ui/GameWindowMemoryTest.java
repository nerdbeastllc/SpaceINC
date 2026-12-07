package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/**
 * Remembering the game window's place. It uses a small window of its own, which is shown
 * for a moment without taking the keyboard.
 */
@GraphicsTest
@Tag("visible")
class GameWindowMemoryTest {
    private GameState game;
    private long window;
    private GameWindowMemory memory;

    @BeforeEach
    void openWindow() {
        TestSandbox.empty();
        game = TestGames.sol();
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_FOCUSED, GLFW_FALSE);
        glfwWindowHint(GLFW_FOCUS_ON_SHOW, GLFW_FALSE);
        glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);
        window = glfwCreateWindow(700, 450, "SpaceINC window test", 0L, 0L);
        glfwDefaultWindowHints();
        memory = new GameWindowMemory(window, game);
    }

    @AfterEach
    void closeWindow() {
        glfwDestroyWindow(window);
        glfwPollEvents();
    }

    private WindowRect bounds() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var x = stack.mallocInt(1);
            var y = stack.mallocInt(1);
            var width = stack.mallocInt(1);
            var height = stack.mallocInt(1);
            glfwGetWindowPos(window, x, y);
            glfwGetWindowSize(window, width, height);
            return new WindowRect(x.get(0), y.get(0), width.get(0), height.get(0));
        }
    }

    private static GameWindowPlacement stored() {
        return PlayerSettings.load(PlayerSettings.FILE).gameWindow().orElse(null);
    }

    /** A place that is surely on the main screen. */
    private static WindowRect onScreen() {
        int[] x = new int[1], y = new int[1], width = new int[1], height = new int[1];
        glfwGetMonitorWorkarea(glfwGetPrimaryMonitor(), x, y, width, height);
        return new WindowRect(x[0] + 60f, y[0] + 80f, 660f, 420f);
    }

    private void poll() {
        glfwPollEvents();
    }

    /**
     * Polls until the window shows a change asked of it, or three seconds pass. On X11 the
     * window manager moves, resizes, maximizes and minimizes windows in its own time, so
     * one poll is not always enough.
     */
    private void pollUntil(BooleanSupplier done) {
        long deadline = System.currentTimeMillis() + 3000;
        poll();
        while (!done.getAsBoolean() && System.currentTimeMillis() < deadline) {
            LockSupport.parkNanos(20_000_000L);
            poll();
        }
    }

    private boolean is(int attribute) {
        return glfwGetWindowAttrib(window, attribute) == GLFW_TRUE;
    }

    @Test
    void aNewPlayersWindowIsLeftWhereItOpened() {
        WindowRect before = bounds();

        memory.restore();
        poll();

        assertEquals(before, bounds());
        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    @Test
    void theSavedPlaceAndSizeAreRestored() {
        game.settings.setGameWindow(new GameWindowPlacement(onScreen(), false));

        memory.restore();
        pollUntil(() -> bounds().equals(onScreen()));

        assertEquals(onScreen(), bounds());
        assertEquals(GLFW_FALSE, glfwGetWindowAttrib(window, GLFW_VISIBLE));
    }

    @Test
    void aWindowLeftOffEveryScreenComesBackToOne() {
        game.settings.setGameWindow(new GameWindowPlacement(new WindowRect(-30_000f, -30_000f, 660f, 420f), false));

        memory.restore();
        poll();

        assertTrue(bounds().x() > -10_000f && bounds().y() > -10_000f, bounds().toString());
    }

    @Test
    void showingMakesTheWindowVisibleAndSavesNothingByItself() {
        memory.restore();

        memory.show();
        poll();
        memory.save();

        assertEquals(GLFW_TRUE, glfwGetWindowAttrib(window, GLFW_VISIBLE));
        assertEquals(GLFW_FALSE, glfwGetWindowAttrib(window, GLFW_MAXIMIZED));
        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    @Test
    void aWindowLeftMaximizedIsShownMaximizedAndKeepsItsOtherSize() {
        game.settings.setGameWindow(new GameWindowPlacement(onScreen(), true));
        memory.restore();

        memory.show();
        pollUntil(() -> is(GLFW_MAXIMIZED));
        memory.save();

        assertEquals(GLFW_TRUE, glfwGetWindowAttrib(window, GLFW_MAXIMIZED));
        assertEquals(new GameWindowPlacement(onScreen(), true), game.settings.gameWindow().orElseThrow());
        glfwRestoreWindow(window);
        pollUntil(() -> !is(GLFW_MAXIMIZED));
        memory.save();
        assertFalse(stored().maximized());
    }

    private void showAndMove(float width) {
        memory.restore();
        memory.show();
        pollUntil(() -> is(GLFW_VISIBLE));
        glfwSetWindowSize(window, (int) width, 430);
        pollUntil(() -> bounds().width() == width);
    }

    @Test
    void savingWritesTheWindowAsItIsNow() {
        showAndMove(680f);

        memory.save();

        assertEquals(bounds(), stored().bounds());
        assertEquals(680f, stored().bounds().width());
    }

    @Test
    void aChangeIsSavedOnlyOnceItHasSettled() {
        showAndMove(690f);

        memory.update();
        memory.changed();
        memory.update();
        assertFalse(Files.exists(PlayerSettings.FILE), "still moving");
        waitSeconds(0.55);
        memory.update();

        assertEquals(690f, stored().bounds().width());
    }

    @Test
    void withNoChangeNotedNothingIsSavedLater() {
        showAndMove(690f);

        waitSeconds(0.55);
        memory.update();

        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    private static void waitSeconds(double seconds) {
        double end = glfwGetTime() + seconds;
        while (glfwGetTime() < end) LockSupport.parkNanos(10_000_000L);
    }

    @Test
    void anUnchangedWindowIsNotWrittenAgain() throws IOException {
        showAndMove(680f);
        memory.save();
        Files.delete(PlayerSettings.FILE);

        memory.save();

        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    @Test
    void aMinimizedWindowIsNotRemembered() {
        showAndMove(680f);
        glfwIconifyWindow(window);
        pollUntil(() -> is(GLFW_ICONIFIED));

        memory.save();

        assertEquals(GLFW_TRUE, glfwGetWindowAttrib(window, GLFW_ICONIFIED));
        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    @Test
    void aSettingsFileThatCannotBeWrittenIsReported() {
        showAndMove(680f);
        makeSettingsUnwritable();

        memory.save();

        assertTrue(game.statusMsg.startsWith("COULD NOT SAVE SETTINGS: "), game.statusMsg);
    }

    /** A folder where the settings file belongs cannot be written to as a file. */
    private static void makeSettingsUnwritable() {
        try {
            Files.createDirectories(Path.of("settings.yaml", "in the way"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
