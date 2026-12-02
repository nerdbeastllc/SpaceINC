package spaceinc.ui;

import spaceinc.game.GameState;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * Remembers where the player puts their windows. Whatever moves or changes size
 * between a mouse press and its release is saved to the settings file.
 */
public final class WindowLayouts {
    private final Map<UiWindow, WindowRect> atPress = new EnumMap<>(UiWindow.class);

    /**
     * Puts every window with a saved layout back where the player left it, as far as
     * the screen allows. The saved layout is kept, so a window squeezed by a small
     * screen returns when the screen grows again.
     */
    public static void restore(GameState s) {
        for (UiWindow window : UiWindow.values()) {
            s.settings.windowLayout(window.key).ifPresent(saved ->
                window.apply(s, saved.fittedInto(window, s.winWidth, s.winHeight)));
        }
    }

    void mousePressed(GameState s) {
        for (UiWindow window : UiWindow.values()) atPress.put(window, window.read(s));
    }

    void mouseReleased(GameState s) {
        boolean changed = false;
        for (Map.Entry<UiWindow, WindowRect> before : atPress.entrySet()) {
            WindowRect now = before.getKey().read(s);
            if (!now.equals(before.getValue())) {
                s.settings.setWindowLayout(before.getKey().key, now);
                changed = true;
            }
        }
        atPress.clear();
        if (changed) save(s);
    }

    private static void save(GameState s) {
        try {
            s.settings.save();
        } catch (IOException e) {
            s.setStatus("COULD NOT SAVE SETTINGS: " + e.getMessage());
        }
    }
}
