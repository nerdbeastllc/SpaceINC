package spaceinc.ui.menu;

import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.ui.WindowRect;

/**
 * The main menu the game starts on: where its buttons are and what they do. No game is
 * being played while it is up.
 */
public final class TitleMenu {
    public enum Item {
        CONTINUE("CONTINUE"),
        NEW_GAME("NEW GAME"),
        LOAD("LOAD GAME"),
        SETTINGS("SETTINGS"),
        LICENSE("LICENSE AGREEMENT"),
        QUIT("QUIT");

        public final String label;

        Item(String label) {
            this.label = label;
        }
    }

    private static final float WIDTH = 340f;
    private static final float BUTTON_HEIGHT = 40f;
    private static final float SPACING = 50f;
    /** The least room above the buttons, for the game's name. */
    private static final float HEADING_ROOM = 130f;

    private TitleMenu() {}

    /** Puts up the main menu, closing whatever game was on screen. */
    public static void open(GameState s) {
        GameLoader.closeWindows(s);
        s.inventoryOpen = false;
        s.fittingOpen = false;
        s.atTitle = true;
        s.continueSave = SaveManager.newestSaveName().orElse(null);
    }

    /** Saves the game being played and goes to the main menu; stays if it cannot be saved. */
    static void leaveGame(GameState s) {
        if (s.autosave.leave(s)) open(s);
    }

    static boolean isAvailable(GameState s, Item item) {
        return item != Item.CONTINUE || s.continueSave != null;
    }

    public static WindowRect button(GameState s, Item item) {
        float top = Math.max(HEADING_ROOM, (s.winHeight - Item.values().length * SPACING) * 0.5f + 30f);
        return new WindowRect((s.winWidth - WIDTH) * 0.5f, top + item.ordinal() * SPACING, WIDTH, BUTTON_HEIGHT);
    }

    /** Returns false if the player chose to quit the game. */
    public static boolean click(GameState s, float x, float y) {
        if (MenuScreens.click(s, x, y)) return true;
        for (Item item : Item.values()) {
            if (button(s, item).contains(x, y) && isAvailable(s, item)) return choose(s, item);
        }
        return true;
    }

    private static boolean choose(GameState s, Item item) {
        switch (item) {
            case CONTINUE -> GameLoader.load(s, s.continueSave);
            case NEW_GAME -> GameLoader.newGame(s);
            case LOAD -> LoadMenu.open(s);
            case SETTINGS -> SettingsMenu.open(s);
            case LICENSE -> s.legal.open(LegalState.Mode.ABOUT);
            case QUIT -> { }
        }
        return item != Item.QUIT;
    }
}
