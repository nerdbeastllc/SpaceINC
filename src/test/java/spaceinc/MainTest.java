package spaceinc;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.save.SaveManager;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.GameWindowMemory;
import spaceinc.ui.UiController;
import spaceinc.ui.WindowRect;
import spaceinc.ui.menu.LegalState;
import spaceinc.ui.menu.SaveMenu;
import spaceinc.ui.menu.TitleMenu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;

/**
 * The game's own window and loop. Each test opens the real window for a moment, with the
 * music turned right down, and shuts GLFW down again afterwards.
 */
@Tag("graphics")
@Timeout(90)
@Tag("visible")
class MainTest {
    /** The longest a game is left running before it is told to close whatever happens. */
    private static final long PATIENCE_NANOS = 30_000_000_000L;

    private Main main;
    private GameState state;

    @BeforeEach
    void prepare() throws IOException {
        TestSandbox.empty();
        Assumptions.assumeTrue(glfwInit(), "No display: the game cannot be started");
        Files.writeString(Path.of("settings.yaml"), "musicVolume: 0\nacceptedAgreement: 1000\n");
        main = new Main();
        state = (GameState) read("state");
    }

    @AfterEach
    void shutDown() {
        // GLFW has been or is about to be shut down, so the shared test window goes too.
        glfwTerminate();
        Graphics.forget();
    }

    private Object read(String name) {
        try {
            Field field = Main.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(main);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void call(String name) {
        try {
            Method method = Main.class.getDeclaredMethod(name);
            method.setAccessible(true);
            method.invoke(main);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void await(BooleanSupplier done, long deadline) {
        while (!done.getAsBoolean() && System.nanoTime() < deadline) LockSupport.parkNanos(20_000_000L);
    }

    /** Waits for the loop to have drawn on for a little while. */
    private void awaitFrames(long deadline) {
        float from = state.currentElapsed;
        await(() -> state.currentElapsed > from + 0.8f, deadline);
    }

    /**
     * Runs the game, doing something once it is on screen, and then closes its window.
     * Returns whether the game was still drawing frames when it was told to close.
     */
    private boolean play(Runnable meanwhile) {
        boolean[] drew = new boolean[1];
        Thread closer = new Thread(() -> {
            long deadline = System.nanoTime() + PATIENCE_NANOS;
            awaitFrames(deadline);
            meanwhile.run();
            awaitFrames(deadline);
            drew[0] = System.nanoTime() < deadline;
            glfwSetWindowShouldClose((long) read("window"), true);
        });
        closer.setDaemon(true);
        closer.start();
        main.run();
        return drew[0];
    }

    @Test
    void theGameStartsOnTheMainMenuAndClosingThereSavesNoGame() {
        boolean[] atTitle = new boolean[1];

        boolean drew = play(() -> atTitle[0] = state.atTitle && !state.legal.isOpen());

        assertTrue(drew && atTitle[0]);
        assertTrue(SaveManager.listSaveNames().isEmpty());
        assertEquals("SOL", state.currentSystemId);
    }

    @Test
    void closingTheWindowDuringAGameSavesItSoItCanBeContinued() {
        // Stands in for choosing NEW GAME on the menu.
        boolean drew = play(() -> state.atTitle = false);

        assertTrue(drew);
        assertEquals(List.of("SAVE_1-autosave"), SaveManager.listSaveNames());
        assertTrue(state.starSystem.orbitSeconds() > 0.0, "the world moved while playing");
    }

    @Test
    void aGameThatCannotBeSavedOnTheWayOutSaysSo() throws IOException {
        // A file where the folder of saves belongs.
        Files.writeString(Path.of("saves"), "in the way");
        PrintStream usual = System.err;
        ByteArrayOutputStream said = new ByteArrayOutputStream();
        System.setErr(new PrintStream(said, true));
        try {
            play(() -> state.atTitle = false);
        } finally {
            System.setErr(usual);
        }

        assertTrue(said.toString().contains("AUTOSAVE FAILED"), said.toString());
    }

    @Test
    void aNewPlayerIsAskedToAcceptTheAgreement() throws IOException {
        Files.writeString(Path.of("settings.yaml"), "musicVolume: 0\n");
        main = new Main();

        call("initWindow");

        assertEquals(LegalState.Mode.ACCEPT, ((GameState) read("state")).legal.mode);
        closeWindow();
    }

    /** Opens the window without starting the loop, so that events can be handed to it. */
    private long openWindow() {
        call("initWindow");
        return (long) read("window");
    }

    private void closeWindow() {
        long window = (long) read("window");
        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);
    }

    @Test
    void theWindowIsShownWithTheGameSizedToIt() {
        long window = openWindow();
        int[] width = new int[1], height = new int[1];

        glfwGetWindowSize(window, width, height);

        assertEquals(GLFW_TRUE, glfwGetWindowAttrib(window, GLFW_VISIBLE));
        assertEquals(width[0], state.winWidth);
        assertEquals(height[0], state.winHeight);
        assertTrue(state.atTitle);
        closeWindow();
    }

    @Test
    void newSizesReachTheGame() {
        long window = openWindow();
        var framebuffer = glfwSetFramebufferSizeCallback(window, null);
        var size = glfwSetWindowSizeCallback(window, null);
        glfwSetFramebufferSizeCallback(window, framebuffer);
        glfwSetWindowSizeCallback(window, size);

        framebuffer.invoke(window, 800, 600);
        size.invoke(window, 700, 500);
        assertEquals(List.of(800, 600, 700, 500),
            List.of(state.fbWidth, state.fbHeight, state.winWidth, state.winHeight));
        framebuffer.invoke(window, 0, 0);

        assertEquals(List.of(1, 1), List.of(state.fbWidth, state.fbHeight));
        closeWindow();
    }

    @Test
    void keysAndTypingReachTheInterface() {
        long window = openWindow();
        var key = glfwSetKeyCallback(window, null);
        var typed = glfwSetCharCallback(window, null);
        glfwSetKeyCallback(window, key);
        glfwSetCharCallback(window, typed);
        state.atTitle = false;

        key.invoke(window, GLFW_KEY_I, 0, GLFW_PRESS, 0);
        key.invoke(window, GLFW_KEY_I, 0, GLFW_RELEASE, 0);
        key.invoke(window, GLFW_KEY_I, 0, GLFW_REPEAT, 0);
        assertTrue(state.inventoryOpen);
        state.pauseMenuOpen = true;
        SaveMenu.open(state);
        state.saveNameInput = "";
        typed.invoke(window, 'a');

        assertEquals("A", state.saveNameInput);
        closeWindow();
    }

    @Test
    void theMouseReachesTheInterface() {
        long window = openWindow();
        var button = glfwSetMouseButtonCallback(window, null);
        var cursor = glfwSetCursorPosCallback(window, null);
        glfwSetMouseButtonCallback(window, button);
        glfwSetCursorPosCallback(window, cursor);

        cursor.invoke(window, 123.0, 45.0);
        assertEquals(123.0, state.lastMouseX);
        button.invoke(window, GLFW_MOUSE_BUTTON_RIGHT, GLFW_PRESS, 0);
        assertTrue(state.rightDragging);
        button.invoke(window, GLFW_MOUSE_BUTTON_RIGHT, GLFW_RELEASE, 0);
        assertFalse(state.rightDragging);
        state.draggingInv = true;
        button.invoke(window, GLFW_MOUSE_BUTTON_MIDDLE, GLFW_RELEASE, 0);
        assertTrue(state.draggingInv, "the middle button does nothing");
        button.invoke(window, GLFW_MOUSE_BUTTON_LEFT, GLFW_RELEASE, 0);

        assertFalse(state.draggingInv);
        closeWindow();
    }

    @Test
    void theWheelReachesTheInterfaceWhicheverWayItTurns() {
        long window = openWindow();
        var scroll = glfwSetScrollCallback(window, null);
        glfwSetScrollCallback(window, scroll);
        state.legal.open(LegalState.Mode.ABOUT);

        scroll.invoke(window, 1.0, 0.0);
        assertEquals(0, state.legal.scroll);
        scroll.invoke(window, 0.0, -1.0);

        assertEquals(3, state.legal.scroll);
        closeWindow();
    }

    @Test
    void quittingFromTheMenuAsksTheWindowToClose() {
        long window = openWindow();
        UiController ui = (UiController) read("ui");
        WindowRect quit = TitleMenu.button(state, TitleMenu.Item.QUIT);

        assertFalse(glfwWindowShouldClose(window));
        ui.handleLeftButton(GLFW_PRESS, 0, quit.x() + 5f, quit.y() + 5f);

        assertTrue(glfwWindowShouldClose(window));
        closeWindow();
    }

    @Test
    void withNoKeyHeldTheWheelMovesTheRefineryUpAndDown() {
        openWindow();
        UiController ui = (UiController) read("ui");
        state.atTitle = false;
        state.jumpToSystem(state.galaxyMap.findById("SOL"));
        state.activeStation = ScreenScenes.station(state);
        state.refineryOpen = true;
        state.getRefineryFor(state.activeStation).addNode(RefineryNodeKind.OUTPUT, 2400f, 1800f);

        ui.handleScroll(-1, state.winWidth * 0.5f, state.winHeight * 0.5f);

        assertEquals(48f, state.refineryView.scrollY);
        assertEquals(0f, state.refineryView.scrollX);
        closeWindow();
    }

    @Test
    void movingTheWindowIsRememberedOnceItSettles() throws IOException {
        long window = openWindow();
        Files.delete(Path.of("settings.yaml"));
        int[] x = new int[1], y = new int[1];
        glfwGetWindowPos(window, x, y);

        glfwSetWindowPos(window, x[0] + 24, y[0] + 16);
        glfwPollEvents();
        double end = glfwGetTime() + 0.6;
        await(() -> glfwGetTime() >= end, System.nanoTime() + PATIENCE_NANOS);
        ((GameWindowMemory) read("windowMemory")).update();

        assertEquals(x[0] + 24f, PlayerSettings.load(PlayerSettings.FILE).gameWindow().orElseThrow().bounds().x());
        closeWindow();
    }

    @Test
    void maximizingTheWindowIsNoticed() throws IOException {
        long window = openWindow();
        var maximize = glfwSetWindowMaximizeCallback(window, null);
        var position = glfwSetWindowPosCallback(window, null);
        glfwSetWindowMaximizeCallback(window, maximize);
        glfwSetWindowPosCallback(window, position);
        Files.delete(Path.of("settings.yaml"));
        glfwSetWindowSize(window, 700, 500);

        maximize.invoke(window, true);
        position.invoke(window, 10, 10);
        double end = glfwGetTime() + 0.6;
        await(() -> glfwGetTime() >= end, System.nanoTime() + PATIENCE_NANOS);
        ((GameWindowMemory) read("windowMemory")).update();

        assertTrue(Files.exists(Path.of("settings.yaml")));
        closeWindow();
    }
}
