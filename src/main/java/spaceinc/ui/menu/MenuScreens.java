package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;

/**
 * Hands drawing and clicks to the save, load, settings or controls screen, whichever the main menu
 * or the pause menu has opened.
 */
public final class MenuScreens {
    private MenuScreens() {}

    /** Returns false if no screen is open, leaving the menu itself to be drawn. */
    public static boolean draw(HudOverlay hud, GameState s) {
        if (SaveMenu.MODE.equals(s.menuSubMode)) {
            SaveMenuOverlay.draw(hud, s);
        } else if (LoadMenu.MODE.equals(s.menuSubMode)) {
            LoadMenu.draw(hud, s);
        } else if (SettingsMenu.MODE.equals(s.menuSubMode)) {
            SettingsMenu.draw(hud, s);
        } else if (ScaleConfirm.MODE.equals(s.menuSubMode)) {
            ScaleConfirm.draw(hud, s);
        } else if (ControlsMenu.MODE.equals(s.menuSubMode)) {
            ControlsMenu.draw(hud, s);
        } else if (ModeMenu.MODE.equals(s.menuSubMode)) {
            ModeMenu.draw(hud, s);
        } else {
            return false;
        }
        return true;
    }

    /** Returns false if no screen is open, leaving the click to the menu itself. */
    public static boolean click(GameState s, float x, float y) {
        if (SaveMenu.MODE.equals(s.menuSubMode)) {
            SaveMenu.click(s, x, y);
        } else if (LoadMenu.MODE.equals(s.menuSubMode)) {
            LoadMenu.click(s, x, y);
        } else if (SettingsMenu.MODE.equals(s.menuSubMode)) {
            SettingsMenu.click(s, x, y);
        } else if (ScaleConfirm.MODE.equals(s.menuSubMode)) {
            ScaleConfirm.click(s, x, y);
        } else if (ControlsMenu.MODE.equals(s.menuSubMode)) {
            ControlsMenu.click(s, x, y);
        } else if (ModeMenu.MODE.equals(s.menuSubMode)) {
            ModeMenu.click(s, x, y);
        } else {
            return false;
        }
        return true;
    }
}
