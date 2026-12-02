package spaceinc.ui.fleet;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the fleet command window and its parts are on screen right now.
 */
public record FleetLayout(float x, float y, float width, float height) {
    static final float DEFAULT_WIDTH = 780f;
    static final float DEFAULT_HEIGHT = 456f;
    public static final float MIN_WIDTH = 680f;
    static final float TITLE_HEIGHT = 28f;
    static final float ROW_HEIGHT = 26f;
    private static final float TOOLBAR_OFFSET = 36f;
    private static final float HEADING_OFFSET = 72f;
    private static final float LIST_OFFSET = 90f;
    private static final float FOOTER_HEIGHT = 118f;
    public static final float MIN_HEIGHT = LIST_OFFSET + ROW_HEIGHT * 3 + FOOTER_HEIGHT;
    /** Size of the resize handle in the bottom right corner. */
    private static final float HANDLE = 18f;
    private static final float SIDE = 12f;
    /** Room at the left of a row for its tick box. */
    private static final float TICK_WIDTH = 34f;
    private static final float VIEW_WIDTH = 52f;
    private static final float SCROLLBAR_ROOM = 24f;

    /** A column of the drone list: where its text starts and how wide it may be. */
    record Column(float x, float width) {}

    /** The window as it should appear, kept inside the game window even if that shrank. */
    public static FleetLayout of(GameState s) {
        FleetState state = s.fleet;
        float width = within(state.width, MIN_WIDTH, s.winWidth);
        float height = within(state.height, MIN_HEIGHT, s.winHeight);
        float x = state.x >= 0f ? state.x : (s.winWidth - width) * 0.5f;
        float y = state.y >= 0f ? state.y : (s.winHeight - height) * 0.5f;
        return new FleetLayout(
            within(x, 0f, s.winWidth - width), within(y, 0f, s.winHeight - height), width, height);
    }

    /** Clamps, preferring the minimum when the screen is too small for both limits. */
    static float within(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    float right() {
        return x + width;
    }

    float bottom() {
        return y + height;
    }

    public WindowRect bounds() {
        return new WindowRect(x, y, width, height);
    }

    WindowRect titleBar() {
        return new WindowRect(x, y, width, TITLE_HEIGHT);
    }

    WindowRect closeButton() {
        return new WindowRect(right() - 26f, y + 4f, 20f, 20f);
    }

    WindowRect resizeHandle() {
        return new WindowRect(right() - HANDLE, bottom() - HANDLE, HANDLE, HANDLE);
    }

    float toolbarY() {
        return y + TOOLBAR_OFFSET;
    }

    /** The buttons above the drone list that select drones, counted from the left. */
    WindowRect selectButton(int index) {
        return new WindowRect(x + 84f + index * 94f, toolbarY(), 88f, 24f);
    }

    float headingY() {
        return y + HEADING_OFFSET;
    }

    public float listTop() {
        return y + LIST_OFFSET;
    }

    int visibleRows() {
        return (int) ((height - LIST_OFFSET - FOOTER_HEIGHT) / ROW_HEIGHT);
    }

    /** The row shown this far down the list. */
    WindowRect row(int position) {
        return new WindowRect(x + SIDE, listTop() + position * ROW_HEIGHT,
            width - SIDE - SCROLLBAR_ROOM, ROW_HEIGHT - 2f);
    }

    /** The button at the end of a drone's row that points the camera at it. */
    WindowRect viewButton(int position) {
        WindowRect row = row(position);
        return new WindowRect(row.x() + row.width() - VIEW_WIDTH - 2f, row.y() + 2f,
            VIEW_WIDTH, row.height() - 4f);
    }

    /** One for each heading of the drone list; target and dropoff share the spare width. */
    List<Column> columns() {
        float drone = 100f, status = 108f, cargo = 48f, hull = 48f;
        float rowWidth = width - SIDE - SCROLLBAR_ROOM;
        float shared = (rowWidth - TICK_WIDTH - drone - status - cargo - hull - VIEW_WIDTH - 8f) * 0.5f;
        List<Column> columns = new ArrayList<>();
        float left = x + SIDE + TICK_WIDTH;
        for (float w : new float[] { drone, status, shared, shared, cargo, hull }) {
            columns.add(new Column(left, w));
            left += w;
        }
        return columns;
    }

    float footerTextY() {
        return bottom() - 104f;
    }

    /** The combat drones' order buttons, in a row above the other orders. */
    WindowRect fightButton(int index) {
        return new WindowRect(x + SIDE + index * 140f, bottom() - 84f, 132f, 30f);
    }

    /** The order buttons along the bottom, counted from the left. */
    WindowRect orderButton(int index) {
        return new WindowRect(x + SIDE + index * 140f, bottom() - 46f, 132f, 30f);
    }

    float scrollbarX() {
        return right() - 16f;
    }

    WindowRect scrollTrack() {
        return new WindowRect(scrollbarX() - 4f, listTop(), 16f, visibleRows() * ROW_HEIGHT);
    }

    float thumbHeight(int rowCount) {
        float track = scrollTrack().height();
        return Math.max(24f, track * visibleRows() / rowCount);
    }
}
