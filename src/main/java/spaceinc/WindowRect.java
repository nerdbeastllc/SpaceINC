package spaceinc;

/**
 * Position and size of a window the player can move or resize.
 */
record WindowRect(float x, float y, float width, float height) {
    boolean contains(float px, float py) {
        return InventoryUiController.hitRect(px, py, x, y, width, height);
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
