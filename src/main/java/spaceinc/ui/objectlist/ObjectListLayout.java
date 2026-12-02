package spaceinc.ui.objectlist;

import spaceinc.game.GameState;
import spaceinc.ui.inventory.InventoryUiController;

/**
 * Where the object list panel and its parts are on screen right now.
 */
public record ObjectListLayout(float x, float y, float width, float height) {
    static final float DEFAULT_WIDTH = 360f;
    public static final float MIN_WIDTH = 300f;
    static final float TITLE_HEIGHT = 24f;
    static final float TAB_HEIGHT = 30f;
    static final float ROW_HEIGHT = 24f;
    /** Size of the resize handle in each bottom corner. */
    static final float HANDLE = 18f;
    private static final float LIST_OFFSET = TITLE_HEIGHT + TAB_HEIGHT + 6f;
    private static final float BOTTOM_PADDING = HANDLE + 2f;
    public static final float MIN_HEIGHT = LIST_OFFSET + ROW_HEIGHT * 3 + BOTTOM_PADDING;

    private static final float RIGHT_MARGIN = 18f;
    /** Starting position: below the tallest info panel. */
    private static final float DEFAULT_TOP = 276f;
    /** Starting height leaves room for the controls help in the bottom right corner. */
    private static final float BOTTOM_MARGIN = 124f;

    /** The panel as it should appear, kept inside the window even if the window shrank. */
    public static ObjectListLayout of(GameState s) {
        ObjectListState state = s.objectList;
        float width = within(state.width, MIN_WIDTH, s.winWidth);
        float wanted = state.height >= 0f ? state.height : s.winHeight - BOTTOM_MARGIN - DEFAULT_TOP;
        float height = within(wanted, MIN_HEIGHT, s.winHeight);
        float x = state.x >= 0f ? state.x : s.winWidth - RIGHT_MARGIN - width;
        float y = state.y >= 0f ? state.y : DEFAULT_TOP;
        return new ObjectListLayout(
            within(x, 0f, s.winWidth - width), within(y, 0f, s.winHeight - height), width, height);
    }

    /** Clamps, preferring the minimum when the window is too small for both limits. */
    static float within(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    float right() {
        return x + width;
    }

    float bottom() {
        return y + height;
    }

    float tabTop() {
        return y + TITLE_HEIGHT;
    }

    float tabWidth() {
        return width / ObjectListTab.values().length;
    }

    public float listTop() {
        return y + LIST_OFFSET;
    }

    int visibleRows() {
        return (int) ((height - LIST_OFFSET - BOTTOM_PADDING) / ROW_HEIGHT);
    }

    float scrollbarX() {
        return right() - 14f;
    }

    float trackHeight() {
        return visibleRows() * ROW_HEIGHT;
    }

    float thumbHeight(int rowCount) {
        return Math.max(24f, trackHeight() * visibleRows() / rowCount);
    }

    boolean contains(float mouseX, float mouseY) {
        return InventoryUiController.hitRect(mouseX, mouseY, x, y, width, height);
    }
}
