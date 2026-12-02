package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.InventoryUiController;
import spaceinc.ui.menu.SaveList;

/**
 * Where the game over and rescue screens put their panel and buttons, shared by the
 * drawing and the click handling.
 */
public final class SurvivalLayout {
    /** Saved games listed at once on the game over screen. */
    private static final int LISTED_SAVES = 6;

    private static final float PANEL_WIDTH = 520f;
    private static final float DEAD_HEIGHT = 480f;
    private static final float STRANDED_HEIGHT = 250f;
    private static final float MARGIN = 24f;
    private static final float BUTTON_HEIGHT = 32f;

    private SurvivalLayout() {}

    static WindowRect deadPanel(GameState s) {
        return centred(s, DEAD_HEIGHT);
    }

    static WindowRect strandedPanel(GameState s) {
        return centred(s, STRANDED_HEIGHT);
    }

    public static SaveList saveList(GameState s) {
        return new SaveList(LISTED_SAVES, position -> button(deadPanel(s), 112f + position * 38f));
    }

    public static WindowRect newGameButton(GameState s) {
        return button(deadPanel(s), DEAD_HEIGHT - 96f);
    }

    static WindowRect mainMenuButton(GameState s) {
        return button(deadPanel(s), DEAD_HEIGHT - 56f);
    }

    public static WindowRect rescueButton(GameState s) {
        return button(strandedPanel(s), STRANDED_HEIGHT - 56f);
    }

    static boolean contains(WindowRect area, float x, float y) {
        return InventoryUiController.hitRect(x, y, area.x(), area.y(), area.width(), area.height());
    }

    private static WindowRect centred(GameState s, float height) {
        return new WindowRect((s.winWidth - PANEL_WIDTH) * 0.5f, (s.winHeight - height) * 0.5f, PANEL_WIDTH, height);
    }

    private static WindowRect button(WindowRect panel, float fromTop) {
        return new WindowRect(panel.x() + MARGIN, panel.y() + fromTop, panel.width() - MARGIN * 2f, BUTTON_HEIGHT);
    }
}
