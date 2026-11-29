package spaceinc;

import java.io.IOException;

/**
 * The pause menu's settings screen: draws it and handles its mouse input.
 */
final class SettingsMenu {
    static final String MODE = "SETTINGS";

    private static final float PANEL_W = 400f;
    private static final float PANEL_H = 190f;
    private static final float MARGIN = 24f;
    private static final float SLIDER_W = PANEL_W - MARGIN * 2f;

    private SettingsMenu() {}

    private static float left(GameState s) {
        return (s.winWidth - PANEL_W) * 0.5f;
    }

    private static float top(GameState s) {
        return (s.winHeight - PANEL_H) * 0.5f;
    }

    static void draw(HudOverlay hud, GameState s) {
        float x = left(s), y = top(s);
        hud.drawRect(x, y, PANEL_W, PANEL_H, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        hud.drawRect(x, y, PANEL_W, 2, HudOverlay.CYAN);
        hud.drawText(x + MARGIN, y + 16, 1.75f, "SETTINGS", HudOverlay.CYAN);

        int volume = s.settings.getMusicVolume();
        hud.drawText(x + MARGIN, y + 58, 1.4f, "MUSIC VOLUME", HudOverlay.MUTED);
        hud.drawText(x + PANEL_W - MARGIN - 48, y + 58, 1.4f, volume + "%", HudOverlay.GOLD);
        drawSlider(hud, x + MARGIN, y + 90, volume / 100f);

        float backY = y + PANEL_H - 48;
        hud.drawRect(x + 18, backY, PANEL_W - 36, 34, new HudOverlay.Rgba(0.16f, 0.10f, 0.12f, 0.95f));
        hud.drawText(x + 162, backY + 10, 1.5f, "BACK", HudOverlay.MUTED);
    }

    private static void drawSlider(HudOverlay hud, float x, float y, float level) {
        hud.drawRect(x, y, SLIDER_W, 10, new HudOverlay.Rgba(0.09f, 0.12f, 0.18f, 0.95f));
        hud.drawRect(x, y, SLIDER_W * level, 10, HudOverlay.CYAN);
        hud.drawRect(x + SLIDER_W * level - 5, y - 6, 10, 22, HudOverlay.WHITE);
    }

    static void click(GameState s, float mouseX, float mouseY) {
        float x = left(s), y = top(s);
        if (InventoryUiController.hitRect(mouseX, mouseY, x + MARGIN - 8, y + 80, SLIDER_W + 16, 30)) {
            s.draggingVolume = true;
            drag(s, mouseX);
        } else if (InventoryUiController.hitRect(mouseX, mouseY, x + 18, y + PANEL_H - 48, PANEL_W - 36, 34)) {
            s.menuSubMode = null;
        }
    }

    static void drag(GameState s, float mouseX) {
        if (!s.draggingVolume || !MODE.equals(s.menuSubMode)) return;
        float level = (mouseX - left(s) - MARGIN) / SLIDER_W;
        s.settings.setMusicVolume(Math.round(level * 100f));
    }

    /** Saves once the player lets go of the slider, not on every movement. */
    static void release(GameState s) {
        if (!s.draggingVolume) return;
        s.draggingVolume = false;
        try {
            s.settings.save();
        } catch (IOException e) {
            s.setStatus("COULD NOT SAVE SETTINGS: " + e.getMessage());
        }
    }
}
