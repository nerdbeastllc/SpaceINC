package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * The menu over a paused game: draws its buttons and carries out what they say.
 */
public final class PauseMenu {
    public enum Item {
        CONTINUE("CONTINUE"),
        SAVE("SAVE"),
        LOAD("LOAD"),
        SETTINGS("SETTINGS"),
        CONTROLS("CONTROLS"),
        INDUCTION("REPLAY INDUCTION"),
        ABOUT("ABOUT"),
        MAIN_MENU("MAIN MENU"),
        QUIT("QUIT");

        public final String label;

        Item(String label) {
            this.label = label;
        }
    }

    private static final float WIDTH = 320f;
    private static final float HEIGHT = 434f;
    private static final float BUTTON_WIDTH = 240f;
    private static final float BUTTON_HEIGHT = 34f;
    /** From one button's top to the next one's, so all nine fit a 400-pixel-high window. */
    private static final float BUTTON_STEP = 40f;

    private PauseMenu() {}

    private static WindowRect panel(GameState s) {
        return new WindowRect((s.winWidth - WIDTH) * 0.5f, (s.winHeight - HEIGHT) * 0.5f, WIDTH, HEIGHT);
    }

    public static WindowRect button(GameState s, Item item) {
        WindowRect panel = panel(s);
        return new WindowRect(panel.x() + (WIDTH - BUTTON_WIDTH) * 0.5f, panel.y() + 58f + item.ordinal() * BUTTON_STEP,
            BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    public static void draw(HudOverlay hud, GameState s) {
        WindowRect panel = panel(s);
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(),
            new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.95f));
        hud.drawRect(panel.x(), panel.y(), panel.width(), 2, HudOverlay.CYAN);
        hud.drawText(panel.x() + 92, panel.y() + 18, 2.0f, "SPACEINC MENU", HudOverlay.CYAN);
        hud.drawText(panel.x() + (WIDTH - BUTTON_WIDTH) * 0.5f, panel.y() + HEIGHT - 18f, 1.1f, s.mode.label, HudOverlay.MUTED);
        for (Item item : Item.values()) {
            MenuButton.Style style = item == Item.QUIT ? MenuButton.Style.QUIT : MenuButton.Style.NORMAL;
            MenuButton.draw(hud, button(s, item), item.label, style);
        }
    }

    /** Returns false if the player chose to quit the game. */
    public static boolean click(GameState s, float x, float y) {
        for (Item item : Item.values()) {
            if (button(s, item).contains(x, y)) return choose(s, item);
        }
        return true;
    }

    private static boolean choose(GameState s, Item item) {
        switch (item) {
            case CONTINUE -> s.pauseMenuOpen = false;
            case SAVE -> SaveMenu.open(s);
            case LOAD -> LoadMenu.open(s);
            case SETTINGS -> SettingsMenu.open(s);
            case CONTROLS -> ControlsMenu.open(s);
            case INDUCTION -> replayInduction(s);
            case ABOUT -> s.legal.open(LegalState.Mode.ABOUT);
            case MAIN_MENU -> TitleMenu.leaveGame(s);
            case QUIT -> { }
        }
        return item != Item.QUIT;
    }

    /** Starts LEDGER's induction again from the first step, back in the game. */
    private static void replayInduction(GameState s) {
        s.pauseMenuOpen = false;
        s.story.induction.take(s);
    }
}
