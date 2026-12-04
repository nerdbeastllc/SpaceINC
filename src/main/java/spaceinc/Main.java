package spaceinc;

import spaceinc.audio.CombatSounds;
import spaceinc.audio.MusicPlayer;
import spaceinc.audio.SoundBank;
import spaceinc.audio.SoundMixer;
import spaceinc.audio.VoicePlayer;
import spaceinc.audio.Soundtrack;
import spaceinc.config.SoundRules;
import spaceinc.game.GameState;
import spaceinc.ui.console.DevConsole;
import spaceinc.game.Simulation;
import spaceinc.render.AsteroidField;
import spaceinc.render.SceneRenderer;
import spaceinc.ui.GameWindowMemory;
import spaceinc.ui.UiController;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.menu.LegalController;
import spaceinc.ui.menu.TitleMenu;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class Main {
    private long window;
    private final GameState state = new GameState();
    private UiController ui;
    private GameWindowMemory windowMemory;
    /** Plays the sounds each frame of fighting asks for. */
    private SoundMixer sounds;

    public static void main(String[] args) {
        new Main().run();
    }

    public void run() {
        initWindow();
        try (MusicPlayer music = new MusicPlayer(Soundtrack.tracks(), state.settings::getMusicVolume);
             SoundMixer effects = new SoundMixer(SoundBank.load(SoundRules.get()), state.settings::getSfxVolume);
             VoicePlayer voice = new VoicePlayer(state.settings::getSfxVolume)) {
            music.start();
            effects.start();
            voice.start();
            state.story.comms.hearOn(voice);
            sounds = effects;
            loop();
        }
        // Closing the window leaves the game too, so it can be continued next time.
        if (!state.autosave.leave(state)) System.err.println(state.statusMsg);
        windowMemory.save();

        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);
        glfwTerminate();
        GLFWErrorCallback cb = glfwSetErrorCallback(null);
        if (cb != null) cb.free();
    }

    private void initWindow() {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) throw new IllegalStateException("Unable to initialize GLFW");

        configureWindowHints();
        window = glfwCreateWindow(state.winWidth, state.winHeight, "SpaceINC — 3D Space Simulation", NULL, NULL);
        if (window == NULL) throw new RuntimeException("Failed to create GLFW window");

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();
        windowMemory = new GameWindowMemory(window, state);
        windowMemory.restore();
        updateSizes();

        ui = new UiController(state, window);
        TitleMenu.open(state);
        LegalController.requireAcceptanceIfNeeded(state);
        registerCallbacks();
        windowMemory.show();
    }

    private static void configureWindowHints() {
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
    }

    private void registerCallbacks() {
        glfwSetFramebufferSizeCallback(window, (w, width, height) -> {
            state.fbWidth = Math.max(1, width);
            state.fbHeight = Math.max(1, height);
        });
        glfwSetWindowSizeCallback(window, (w, width, height) -> {
            state.resizeWindow(width, height);
            windowMemory.changed();
        });
        glfwSetWindowPosCallback(window, (w, x, y) -> windowMemory.changed());
        glfwSetWindowMaximizeCallback(window, (w, maximized) -> windowMemory.changed());
        glfwSetScrollCallback(window, (w, xoff, yoff) -> {
            double[] mx = new double[1], my = new double[1];
            glfwGetCursorPos(window, mx, my);
            if (xoff != 0) ui.handleSidewaysScroll(xoff, (float) mx[0], (float) my[0]);
            if (yoff != 0) ui.handleScroll(yoff, (float) mx[0], (float) my[0]);
        });
        glfwSetMouseButtonCallback(window, (w, button, action, mods) -> {
            double[] mx = new double[1], my = new double[1];
            glfwGetCursorPos(window, mx, my);
            if (button == GLFW_MOUSE_BUTTON_RIGHT) ui.handleRightButton(action, (float) mx[0], (float) my[0]);
            else if (button == GLFW_MOUSE_BUTTON_LEFT) ui.handleLeftButton(action, mods, (float) mx[0], (float) my[0]);
        });
        glfwSetCursorPosCallback(window, (w, xpos, ypos) -> ui.handleMouseMove((float) xpos, (float) ypos));
        glfwSetCharCallback(window, (w, codepoint) -> ui.handleCharInput(codepoint));
        glfwSetKeyCallback(window, (w, key, scancode, action, mods) -> {
            // Held keys repeat in the console, so backspace can clear a line.
            boolean repeat = action == GLFW_REPEAT && state.console.isOpen() && !DevConsole.isToggleKey(key);
            if (action == GLFW_PRESS || repeat) ui.handleKeyPress(key, mods);
        });
    }

    private void updateSizes() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer fw = stack.mallocInt(1), fh = stack.mallocInt(1);
            glfwGetFramebufferSize(window, fw, fh);
            state.fbWidth = Math.max(1, fw.get(0));
            state.fbHeight = Math.max(1, fh.get(0));

            IntBuffer ww = stack.mallocInt(1), wh = stack.mallocInt(1);
            glfwGetWindowSize(window, ww, wh);
            state.resizeWindow(ww.get(0), wh.get(0));
        }
    }

    private void loop() {
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);

        state.asteroidField = new AsteroidField(1150, 1500);
        state.starSystem.loadSystem(state.galaxyMap.findById("SOL"), state.galaxyMap);
        state.asteroidField.setCoreFederation(true);
        state.ship.initTrail();

        SceneRenderer renderer = new SceneRenderer(state.fbWidth, state.fbHeight);
        HudOverlay hud = new HudOverlay();

        double lastTime = glfwGetTime(), fpsTimer = lastTime;
        int frames = 0, currentFps = 60;

        while (!glfwWindowShouldClose(window)) {
            double now = glfwGetTime();
            float dt = (float) Math.min(0.05, now - lastTime);
            lastTime = now;
            state.currentElapsed = (float) now;

            frames++;
            if (now - fpsTimer >= 0.5) {
                currentFps = (int) Math.round(frames / (now - fpsTimer));
                frames = 0;
                fpsTimer = now;
            }

            glfwPollEvents();
            if (state.quitRequested) glfwSetWindowShouldClose(window, true);
            windowMemory.update();
            updateSimulation(dt);
            renderer.renderFrame(state, hud, currentFps);
            glfwSwapBuffers(window);
        }

        renderer.dispose();
        hud.dispose();
        state.asteroidField.dispose();
        state.starSystem.dispose();
        state.ship.dispose();
    }

    private void updateSimulation(float dt) {
        Simulation.frame(state, this::isKeyDown, dt);
        CombatSounds.play(state, sounds);
    }

    private boolean isKeyDown(int key) {
        // While the console is open, typing in it does not fly the ship.
        return !state.console.isOpen() && !state.storyWindows.typing() && glfwGetKey(window, key) == GLFW_PRESS;
    }
}
