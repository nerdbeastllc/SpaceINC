package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.io.IOException;

/**
 * Asks the player to confirm a new system scale. The game saves, keeps the new scale in the
 * settings and closes, because the systems are only built at the new size when it starts.
 */
final class ScaleConfirm {
    static final String MODE = "SCALE_CONFIRM";

    private static final float WIDTH = 480f;
    private static final float HEIGHT = 250f;
    private static final float BUTTON_W = 150f;
    private static final float BUTTON_H = 36f;
    private static final String[] WARNING = {
        "THE GAME MUST RESTART TO CHANGE THE SYSTEM SCALE.",
        "EVERYTHING KEEPS ITS PLACE IN PROPORTION, BUT YOUR",
        "SHIP, DRONES AND STRUCTURES MAY END UP IN",
        "UNEXPECTED PLACES. THEY ARE MOVED CLEAR OF STARS,",
        "PLANETS AND MOONS.",
        "THE GAME WILL AUTOSAVE, SAVE THE SETTING AND CLOSE."
    };

    private ScaleConfirm() {}

    private static float left(GameState s) {
        return (s.winWidth - WIDTH) * 0.5f;
    }

    private static float top(GameState s) {
        return (s.winHeight - HEIGHT) * 0.5f;
    }

    static WindowRect okButton(GameState s) {
        return new WindowRect(left(s) + 60f, top(s) + HEIGHT - 56f, BUTTON_W, BUTTON_H);
    }

    static WindowRect cancelButton(GameState s) {
        return new WindowRect(left(s) + WIDTH - 60f - BUTTON_W, top(s) + HEIGHT - 56f, BUTTON_W, BUTTON_H);
    }

    static void open(GameState s) {
        s.draggingScale = false;
        s.menuSubMode = MODE;
    }

    static void draw(HudOverlay hud, GameState s) {
        float x = left(s), y = top(s);
        hud.drawRect(0, 0, s.winWidth, s.winHeight, new HudOverlay.Rgba(0f, 0f, 0f, 0.55f));
        hud.drawRect(x, y, WIDTH, HEIGHT, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.98f));
        hud.drawRect(x, y, WIDTH, 2, HudOverlay.GOLD);
        hud.drawText(x + 24, y + 16, 1.75f, "CHANGE SYSTEM SCALE?", HudOverlay.GOLD);
        for (int i = 0; i < WARNING.length; i++) {
            hud.drawText(x + 24, y + 52 + i * 20f, 1.2f, WARNING[i], HudOverlay.MUTED);
        }
        hud.drawText(x + 24, y + 52 + WARNING.length * 20f + 4f, 1.3f,
            "NEW SCALE: " + s.pendingSystemScale + "%  (NOW " + s.settings.getSystemScale() + "%)",
            HudOverlay.WHITE);
        MenuButton.draw(hud, okButton(s), "OK", MenuButton.Style.NORMAL);
        MenuButton.draw(hud, cancelButton(s), "CANCEL", MenuButton.Style.QUIT);
    }

    static void click(GameState s, float x, float y) {
        if (okButton(s).contains(x, y)) confirm(s);
        else if (cancelButton(s).contains(x, y)) cancel(s);
    }

    /** Back to the settings with the slider where the player's setting is. */
    static void cancel(GameState s) {
        s.pendingSystemScale = s.settings.getSystemScale();
        s.menuSubMode = SettingsMenu.MODE;
    }

    /** Autosaves, keeps the setting and asks for the game to close; stays open if either fails. */
    private static void confirm(GameState s) {
        if (!s.autosave.leave(s)) {
            s.setStatus("SYSTEM SCALE NOT CHANGED: " + s.statusMsg);
            cancel(s);
            return;
        }
        int before = s.settings.getSystemScale();
        s.settings.setSystemScale(s.pendingSystemScale);
        try {
            s.settings.save();
        } catch (IOException e) {
            s.settings.setSystemScale(before);
            s.setStatus("SYSTEM SCALE NOT CHANGED, COULD NOT SAVE SETTINGS: " + e.getMessage());
            cancel(s);
            return;
        }
        s.quitRequested = true;
    }
}
