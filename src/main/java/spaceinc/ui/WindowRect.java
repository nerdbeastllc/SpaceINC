package spaceinc.ui;

import spaceinc.ui.inventory.InventoryUiController;

/**
 * Position and size of a window the player can move or resize.
 */
public record WindowRect(float x, float y, float width, float height) {
    public boolean contains(float px, float py) {
        return InventoryUiController.hitRect(px, py, x, y, width, height);
    }

    /** The part this shares with another; its width or height is 0 or less if none. */
    public WindowRect overlap(WindowRect other) {
        float left = Math.max(x, other.x), top = Math.max(y, other.y);
        return new WindowRect(left, top, Math.min(x + width, other.x + other.width) - left,
            Math.min(y + height, other.y + other.height) - top);
    }

    /** The same window, at least its minimum size and kept inside a screen of the given size. */
    WindowRect fittedInto(UiWindow window, float screenWidth, float screenHeight) {
        float w = within(width, window.minWidth, screenWidth);
        float h = within(height, window.minHeight, screenHeight);
        return new WindowRect(within(x, 0f, screenWidth - w), within(y, 0f, screenHeight - h), w, h);
    }

    /** Clamps, preferring the minimum when the screen is too small for both limits. */
    private static float within(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
