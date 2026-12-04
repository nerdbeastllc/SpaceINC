package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.InventoryUiController;

import java.io.IOException;

/**
 * The pause menu's settings screen: draws it and handles its mouse input.
 */
public final class SettingsMenu {
    public static final String MODE = "SETTINGS";

    private static final float PANEL_W = 400f;
    static final float PANEL_H = 470f;
    private static final float DIFFICULTY_Y = 254f;
    /** Where the LEDGER tips switch is, down from the panel's top. */
    private static final float TIPS_Y = 372f;
    /** Where the music and sound effect volume sliders are, down from the panel's top. */
    static final float MUSIC_SLIDER_Y = 90f;
    static final float SFX_SLIDER_Y = 330f;
    private static final float MARGIN = 24f;
    static final float SLIDER_W = PANEL_W - MARGIN * 2f;

    private SettingsMenu() {}

    /** Shows the screen with the system scale slider at the player's current setting. */
    static void open(GameState s) {
        s.pendingSystemScale = s.settings.getSystemScale();
        s.draggingScale = false;
        s.menuSubMode = MODE;
    }

    static float left(GameState s) {
        return (s.winWidth - PANEL_W) * 0.5f;
    }

    static float top(GameState s) {
        return (s.winHeight - PANEL_H) * 0.5f;
    }

    static float panelWidth() {
        return PANEL_W;
    }

    static float margin() {
        return MARGIN;
    }

    static void draw(HudOverlay hud, GameState s) {
        float x = left(s), y = top(s);
        hud.drawRect(x, y, PANEL_W, PANEL_H, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        hud.drawRect(x, y, PANEL_W, 2, HudOverlay.CYAN);
        hud.drawText(x + MARGIN, y + 16, 1.75f, "SETTINGS", HudOverlay.CYAN);

        drawVolume(hud, x, y + MUSIC_SLIDER_Y, "MUSIC VOLUME", s.settings.getMusicVolume());
        drawVolume(hud, x, y + SFX_SLIDER_Y, "EFFECTS VOLUME", s.settings.getSfxVolume());

        SystemScaleMenu.draw(hud, s, x, y);
        hud.drawText(x + MARGIN, y + DIFFICULTY_Y + 9, 1.4f, "DIFFICULTY", HudOverlay.MUTED);
        MenuButton.draw(hud, difficultyButton(s), s.settings.difficulty().name(), MenuButton.Style.NORMAL);
        hud.drawText(x + MARGIN, y + TIPS_Y + 9, 1.4f, "LEDGER TIPS", HudOverlay.MUTED);
        MenuButton.draw(hud, tipsButton(s), s.settings.ledgerTips() ? "ON" : "OFF", MenuButton.Style.NORMAL);

        float backY = y + PANEL_H - 48;
        hud.drawRect(x + 18, backY, PANEL_W - 36, 34, new HudOverlay.Rgba(0.16f, 0.10f, 0.12f, 0.95f));
        hud.drawText(x + 162, backY + 10, 1.5f, "BACK", HudOverlay.MUTED);
    }

    /** Steps through the difficulty settings; a change takes effect at once. */
    static WindowRect difficultyButton(GameState s) {
        return new WindowRect(left(s) + PANEL_W - MARGIN - 160f, top(s) + DIFFICULTY_Y, 160f, 30f);
    }

    /** Turns LEDGER's tips on or off; alerts about danger come either way. */
    static WindowRect tipsButton(GameState s) {
        return new WindowRect(left(s) + PANEL_W - MARGIN - 160f, top(s) + TIPS_Y, 160f, 30f);
    }

    /** A volume's label, its percent, and its slider at this height. */
    private static void drawVolume(HudOverlay hud, float x, float sliderY, String label, int percent) {
        hud.drawText(x + MARGIN, sliderY - 32, 1.4f, label, HudOverlay.MUTED);
        hud.drawText(x + PANEL_W - MARGIN - 48, sliderY - 32, 1.4f, percent + "%", HudOverlay.GOLD);
        drawSlider(hud, x + MARGIN, sliderY, percent / 100f);
    }

    /** True if the point is on the volume slider at this height. */
    private static boolean onSlider(GameState s, float mouseX, float mouseY, float sliderY) {
        return InventoryUiController.hitRect(mouseX, mouseY, left(s) + MARGIN - 8, top(s) + sliderY - 10, SLIDER_W + 16, 30);
    }

    static void drawSlider(HudOverlay hud, float x, float y, float level) {
        hud.drawRect(x, y, SLIDER_W, 10, new HudOverlay.Rgba(0.09f, 0.12f, 0.18f, 0.95f));
        hud.drawRect(x, y, SLIDER_W * level, 10, HudOverlay.CYAN);
        hud.drawRect(x + SLIDER_W * level - 5, y - 6, 10, 22, HudOverlay.WHITE);
    }

    static void click(GameState s, float mouseX, float mouseY) {
        float x = left(s), y = top(s);
        if (onSlider(s, mouseX, mouseY, MUSIC_SLIDER_Y)) {
            s.draggingVolume = true;
            drag(s, mouseX);
        } else if (onSlider(s, mouseX, mouseY, SFX_SLIDER_Y)) {
            s.draggingSfxVolume = true;
            drag(s, mouseX);
        } else if (SystemScaleMenu.click(s, mouseX, mouseY, x, y)) {
            return;
        } else if (difficultyButton(s).contains(mouseX, mouseY)) {
            s.settings.setDifficulty(s.settings.difficulty().next());
            saveSettings(s);
        } else if (tipsButton(s).contains(mouseX, mouseY)) {
            s.settings.setLedgerTips(!s.settings.ledgerTips());
            saveSettings(s);
        } else if (InventoryUiController.hitRect(mouseX, mouseY, x + 18, y + PANEL_H - 48, PANEL_W - 36, 34)) {
            s.menuSubMode = null;
        }
    }

    public static void drag(GameState s, float mouseX) {
        if (!MODE.equals(s.menuSubMode)) return;
        SystemScaleMenu.drag(s, mouseX, left(s));
        int percent = Math.round((mouseX - left(s) - MARGIN) / SLIDER_W * 100f);
        if (s.draggingVolume) s.settings.setMusicVolume(percent);
        if (s.draggingSfxVolume) s.settings.setSfxVolume(percent);
    }

    /** Saves once the player lets go of the volume slider, not on every movement. */
    public static void release(GameState s) {
        s.draggingScale = false;
        if (!s.draggingVolume && !s.draggingSfxVolume) return;
        s.draggingVolume = false;
        s.draggingSfxVolume = false;
        saveSettings(s);
    }

    private static void saveSettings(GameState s) {
        try {
            s.settings.save();
        } catch (IOException e) {
            s.setStatus("COULD NOT SAVE SETTINGS: " + e.getMessage());
        }
    }
}
