package spaceinc.ui.menu;

import spaceinc.game.GameLoader;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/** NEW GAME's card: STORY or FREE PLAY, each with a line saying what it has. ESC or BACK returns to the menu. */
public final class ModeMenu {
    public static final String MODE = "NEW_GAME_MODE";

    private static final float WIDTH = 620f;
    private static final float HEIGHT = 330f;
    private static final float BUTTON_W = 260f;
    private static final float BUTTON_H = 40f;
    /** Space each mode takes: its button and the line under it. */
    private static final float ROW = 100f;
    private static final String TITLE = "NEW GAME";

    /** What each mode is, as the player reads it under its button. */
    static java.util.List<String> about(GameMode mode) {
        return switch (mode) {
            case STORY -> java.util.List.of("BUILD A COMPANY AND FIND OUT WHAT HAPPENED TO THE FRONTIER.",
                "CHARACTERS, MISSIONS AND AN ENDING. THE INDUCTION TEACHES THE GAME.");
            case FREE_PLAY -> java.util.List.of("BUILD A COMPANY IN THE FRONTIER. EVERY SYSTEM, NO PLOT,",
                "NO ENDING. THE INDUCTION TEACHES THE GAME.");
        };
    }

    private ModeMenu() {}

    static void open(GameState s) {
        s.menuSubMode = MODE;
    }

    private static float left(GameState s) {
        return (s.winWidth - WIDTH) * 0.5f;
    }

    private static float top(GameState s) {
        return (s.winHeight - HEIGHT) * 0.5f;
    }

    public static WindowRect button(GameState s, GameMode mode) {
        return new WindowRect(left(s) + 24f, top(s) + 64f + mode.ordinal() * ROW, BUTTON_W, BUTTON_H);
    }

    static WindowRect backButton(GameState s) {
        return new WindowRect(left(s) + WIDTH - 24f - 150f, top(s) + HEIGHT - 56f, 150f, 36f);
    }

    static void draw(HudOverlay hud, GameState s) {
        float x = left(s), y = top(s);
        hud.drawRect(x, y, WIDTH, HEIGHT, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.98f));
        hud.drawRect(x, y, WIDTH, 2, HudOverlay.CYAN);
        hud.drawText(x + 24, y + 18, 1.9f, TITLE, HudOverlay.CYAN);
        for (GameMode mode : GameMode.values()) {
            WindowRect at = button(s, mode);
            MenuButton.draw(hud, at, mode.label, MenuButton.Style.NORMAL);
            java.util.List<String> lines = about(mode);
            for (int i = 0; i < lines.size(); i++) {
                hud.drawText(at.x(), at.y() + BUTTON_H + 10f + i * 16f, 1.05f, lines.get(i), HudOverlay.MUTED);
            }
        }
        MenuButton.draw(hud, backButton(s), "BACK", MenuButton.Style.QUIT);
    }

    static void click(GameState s, float x, float y) {
        for (GameMode mode : GameMode.values()) {
            if (button(s, mode).contains(x, y)) {
                start(s, mode);
                return;
            }
        }
        if (backButton(s).contains(x, y)) s.menuSubMode = null;
    }

    /** Starts the game in this mode, closing the menu. */
    static void start(GameState s, GameMode mode) {
        s.menuSubMode = null;
        GameLoader.newGame(s, mode, true);
    }
}
