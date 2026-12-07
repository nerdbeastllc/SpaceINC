package spaceinc.ui;

import spaceinc.game.GameState;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Remembers the size and position of the game's own window between games. Changes are
 * saved once the window has stopped moving, and again when the game closes.
 */
public final class GameWindowMemory {
    /** Seconds without a change before saving, so that a drag is not saved at every step. */
    private static final double SETTLE_SECONDS = 0.5;
    private static final float USUAL_TITLE_HEIGHT = 30f;

    private final long window;
    private final GameState state;
    /** Wayland does not let a program read or choose where its window is. */
    private final boolean canPosition = glfwGetPlatform() != GLFW_PLATFORM_WAYLAND;
    /** The bounds to return to when the window is no longer maximized. */
    private WindowRect normalBounds;
    private GameWindowPlacement saved;
    private double changedAt = -1;

    public GameWindowMemory(long window, GameState state) {
        this.window = window;
        this.state = state;
    }

    /** Puts the hidden window where the player left it, ready for {@link #show}. */
    public void restore() {
        normalBounds = state.settings.gameWindow()
            .map(placement -> placement.fittedTo(screens(), titleHeight()))
            .map(this::apply)
            .orElseGet(this::currentBounds);
    }

    /**
     * Shows the window, maximized if it was left that way. It has to be visible first:
     * Windows forgets the size to go back to if a hidden window is maximized.
     */
    public void show() {
        glfwShowWindow(window);
        if (state.settings.gameWindow().map(GameWindowPlacement::maximized).orElse(false)) {
            glfwMaximizeWindow(window);
            // Not read back: the window manager may not have maximized it yet.
            saved = new GameWindowPlacement(normalBounds, true);
        } else {
            saved = current().orElse(null);
        }
    }

    /**
     * Asks for the window to be put in place and returns the bounds asked for. The window
     * manager may take a moment to act on it, so reading the window back straight away
     * can give its old place.
     */
    private WindowRect apply(GameWindowPlacement placement) {
        WindowRect r = placement.bounds();
        // Move first: the new screen may have its own scaling, which can alter the size.
        if (canPosition) glfwSetWindowPos(window, Math.round(r.x()), Math.round(r.y()));
        glfwSetWindowSize(window, Math.round(r.width()), Math.round(r.height()));
        return r;
    }

    /** Notes that the window has been moved, resized, maximized or restored. */
    public void changed() {
        changedAt = glfwGetTime();
    }

    /** Called every frame; saves a change once it has settled. */
    public void update() {
        if (changedAt >= 0 && glfwGetTime() - changedAt >= SETTLE_SECONDS) save();
    }

    /** Saves the window as it is now, if that differs from what is saved. */
    public void save() {
        changedAt = -1;
        Optional<GameWindowPlacement> now = current();
        if (now.isEmpty() || now.get().equals(saved)) return;
        saved = now.get();
        state.settings.setGameWindow(saved);
        try {
            state.settings.save();
        } catch (IOException e) {
            state.setStatus("COULD NOT SAVE SETTINGS: " + e.getMessage());
        }
    }

    /** Empty while the window is minimized, when it has no meaningful size or position. */
    private Optional<GameWindowPlacement> current() {
        if (glfwGetWindowAttrib(window, GLFW_ICONIFIED) == GLFW_TRUE) return Optional.empty();
        boolean maximized = glfwGetWindowAttrib(window, GLFW_MAXIMIZED) == GLFW_TRUE;
        if (!maximized) normalBounds = currentBounds();
        return Optional.of(new GameWindowPlacement(normalBounds, maximized));
    }

    private WindowRect currentBounds() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x = stack.callocInt(1), y = stack.callocInt(1);
            IntBuffer width = stack.mallocInt(1), height = stack.mallocInt(1);
            if (canPosition) glfwGetWindowPos(window, x, y);
            glfwGetWindowSize(window, width, height);
            return new WindowRect(x.get(0), y.get(0), width.get(0), height.get(0));
        }
    }

    private float titleHeight() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer top = stack.callocInt(1);
            glfwGetWindowFrameSize(window, null, top, null, null);
            return top.get(0) > 0 ? top.get(0) : USUAL_TITLE_HEIGHT;
        }
    }

    /** The usable area of each screen, the main one first; none where windows cannot be placed. */
    private List<WindowRect> screens() {
        List<WindowRect> areas = new ArrayList<>();
        PointerBuffer monitors = glfwGetMonitors();
        if (!canPosition || monitors == null) return areas;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x = stack.mallocInt(1), y = stack.mallocInt(1);
            IntBuffer width = stack.mallocInt(1), height = stack.mallocInt(1);
            for (int i = 0; i < monitors.limit(); i++) {
                glfwGetMonitorWorkarea(monitors.get(i), x, y, width, height);
                areas.add(new WindowRect(x.get(0), y.get(0), width.get(0), height.get(0)));
            }
        }
        return areas;
    }
}
