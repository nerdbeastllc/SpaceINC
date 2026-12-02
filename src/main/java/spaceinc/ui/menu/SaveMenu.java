package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.save.AutosaveFiles;
import spaceinc.save.SaveManager;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.InventoryUiController;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;

/**
 * The pause menu's save screen. The player types a name or picks an earlier save from
 * the list, and has to confirm before an existing save is replaced.
 */
public final class SaveMenu {
    public static final String MODE = "SAVE";
    /** Earlier saves listed at once. */
    private static final int ROWS = 5;
    private static final int MAX_NAME_LENGTH = 20;

    private static final float WIDTH = 420f;
    private static final float HEIGHT = 380f;
    /** Short enough that its buttons are nowhere near SAVE, so a double click cannot confirm. */
    private static final float CONFIRM_HEIGHT = 170f;
    private static final float MARGIN = 18f;
    private static final float BUTTON_WIDTH = 184f;
    private static final float BUTTON_HEIGHT = 34f;

    private SaveMenu() {}

    public static void open(GameState s) {
        // Autosaves are not offered: the game replaces and deletes them itself.
        s.availableSaves = SaveManager.listSaveNames().stream()
            .filter(name -> !AutosaveFiles.isAutosave(name)).toList();
        s.saveNameInput = s.gameName;
        s.saveScroll = 0;
        s.saveToOverwrite = null;
        s.menuSubMode = MODE;
    }

    /** Escape: from the confirmation back to the save screen, otherwise back to the menu. */
    public static void leave(GameState s) {
        if (ScaleConfirm.MODE.equals(s.menuSubMode)) ScaleConfirm.cancel(s);
        else if (s.saveToOverwrite != null) s.saveToOverwrite = null;
        else s.menuSubMode = null;
    }

    static void click(GameState s, float x, float y) {
        if (s.saveToOverwrite != null) {
            clickConfirmation(s, x, y);
        } else if (contains(saveButton(s), x, y)) {
            requestSave(s);
        } else if (contains(cancelButton(s), x, y)) {
            s.menuSubMode = null;
        } else {
            pickRow(s, x, y);
        }
    }

    private static void clickConfirmation(GameState s, float x, float y) {
        if (contains(overwriteButton(s), x, y)) write(s, s.saveToOverwrite);
        else if (contains(keepButton(s), x, y)) s.saveToOverwrite = null;
    }

    private static void pickRow(GameState s, float x, float y) {
        list(s).clicked(s, x, y).ifPresent(name -> s.saveNameInput = name);
    }

    public static void key(GameState s, int key) {
        if (!isTyping(s)) return;
        if (key == GLFW_KEY_BACKSPACE && !s.saveNameInput.isEmpty()) {
            s.saveNameInput = s.saveNameInput.substring(0, s.saveNameInput.length() - 1);
        } else if (key == GLFW_KEY_ENTER) {
            requestSave(s);
        }
    }

    public static void type(GameState s, int codepoint) {
        if (!isTyping(s)) return;
        char c = (char) codepoint;
        if (hasRoomFor(s.saveNameInput, c)) s.saveNameInput += Character.toUpperCase(c);
    }

    private static boolean hasRoomFor(String name, char c) {
        return name.length() < MAX_NAME_LENGTH && isNameCharacter(c);
    }

    private static boolean isShown(GameState s) {
        return s.pauseMenuOpen && MODE.equals(s.menuSubMode);
    }

    private static boolean isTyping(GameState s) {
        return isShown(s) && s.saveToOverwrite == null;
    }

    private static boolean isNameCharacter(char c) {
        // Only what a file name can keep, so the name shown is the name the save gets.
        return (c < 128 && Character.isLetterOrDigit(c)) || c == '_' || c == '-' || c == ' ';
    }

    private static void requestSave(GameState s) {
        // A name ending like an autosave's would be rotated away, so the ending is dropped.
        String name = AutosaveFiles.gameNameOf(SaveManager.sanitizeFileName(s.saveNameInput));
        if (SaveManager.exists(name)) s.saveToOverwrite = name;
        else write(s, name);
    }

    private static void write(GameState s, String name) {
        s.saveToOverwrite = null;
        try {
            SaveManager.saveGame(name, s);
            s.gameName = name;
            s.setStatus("SAVED GAME: " + name + ".PB");
            s.menuSubMode = null;
            s.pauseMenuOpen = false;
        } catch (Exception e) {
            s.setStatus("SAVE FAILED: " + e.getMessage());
        }
    }

    static SaveList list(GameState s) {
        return new SaveList(ROWS, position -> row(s, position));
    }

    static WindowRect panel(GameState s) {
        return centred(s, HEIGHT);
    }

    static WindowRect nameBox(GameState s) {
        WindowRect p = panel(s);
        return new WindowRect(p.x() + MARGIN, p.y() + 62f, WIDTH - MARGIN * 2f, 34f);
    }

    /** The place in the list of the row shown at this position, counted from the top. */
    static WindowRect row(GameState s, int position) {
        WindowRect p = panel(s);
        return new WindowRect(p.x() + MARGIN, p.y() + 128f + position * 36f, WIDTH - MARGIN * 2f, 32f);
    }

    static WindowRect saveButton(GameState s) {
        return leftButton(panel(s));
    }

    public static WindowRect cancelButton(GameState s) {
        return rightButton(panel(s));
    }

    static WindowRect confirmationPanel(GameState s) {
        return centred(s, CONFIRM_HEIGHT);
    }

    static WindowRect keepButton(GameState s) {
        return leftButton(confirmationPanel(s));
    }

    static WindowRect overwriteButton(GameState s) {
        return rightButton(confirmationPanel(s));
    }

    private static WindowRect centred(GameState s, float height) {
        return new WindowRect((s.winWidth - WIDTH) * 0.5f, (s.winHeight - height) * 0.5f, WIDTH, height);
    }

    private static WindowRect leftButton(WindowRect p) {
        return new WindowRect(p.x() + MARGIN, p.y() + p.height() - 48f, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private static WindowRect rightButton(WindowRect p) {
        return new WindowRect(p.x() + p.width() - MARGIN - BUTTON_WIDTH, p.y() + p.height() - 48f,
            BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private static boolean contains(WindowRect area, float x, float y) {
        return InventoryUiController.hitRect(x, y, area.x(), area.y(), area.width(), area.height());
    }
}
