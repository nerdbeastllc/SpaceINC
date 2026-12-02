package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.game.SystemScale;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.InventoryUiController;

/**
 * The system scale rows of the settings screen: a slider that moves in steps, and the Apply
 * button. Moving the slider changes nothing by itself. Apply asks the player to confirm.
 */
final class SystemScaleMenu {
    private static final float LABEL_Y = 130f;
    private static final float SLIDER_Y = 162f;
    private static final float NOTE_Y = 182f;
    private static final float APPLY_Y = 206f;
    private static final float APPLY_H = 34f;

    private SystemScaleMenu() {}

    static WindowRect applyButton(GameState s) {
        return new WindowRect(SettingsMenu.left(s) + 18, SettingsMenu.top(s) + APPLY_Y,
            SettingsMenu.panelWidth() - 36, APPLY_H);
    }

    static boolean hasChange(GameState s) {
        return s.pendingSystemScale != s.settings.getSystemScale();
    }

    static void draw(HudOverlay hud, GameState s, float x, float y) {
        float margin = SettingsMenu.margin();
        hud.drawText(x + margin, y + LABEL_Y, 1.4f, "SYSTEM SCALE", HudOverlay.MUTED);
        hud.drawText(x + SettingsMenu.panelWidth() - margin - 64, y + LABEL_Y, 1.4f,
            s.pendingSystemScale + "%", HudOverlay.GOLD);
        SettingsMenu.drawSlider(hud, x + margin, y + SLIDER_Y, SystemScale.level(s.pendingSystemScale));
        hud.drawText(x + margin, y + NOTE_Y, 1.1f, "APPLYING RESTARTS THE GAME", HudOverlay.MUTED);
        MenuButton.draw(hud, applyButton(s), "APPLY",
            hasChange(s) ? MenuButton.Style.NORMAL : MenuButton.Style.DISABLED);
    }

    /** Returns true if the click was on the slider or the Apply button. */
    static boolean click(GameState s, float mouseX, float mouseY, float x, float y) {
        float margin = SettingsMenu.margin();
        if (InventoryUiController.hitRect(mouseX, mouseY, x + margin - 8, y + SLIDER_Y - 10,
                SettingsMenu.SLIDER_W + 16, 30)) {
            s.draggingScale = true;
            drag(s, mouseX, x);
            return true;
        }
        if (!applyButton(s).contains(mouseX, mouseY)) return false;
        if (hasChange(s)) ScaleConfirm.open(s);
        return true;
    }

    static void drag(GameState s, float mouseX, float left) {
        if (!s.draggingScale) return;
        float level = (mouseX - left - SettingsMenu.margin()) / SettingsMenu.SLIDER_W;
        s.pendingSystemScale = SystemScale.fromLevel(Math.max(0f, Math.min(1f, level)));
    }
}
