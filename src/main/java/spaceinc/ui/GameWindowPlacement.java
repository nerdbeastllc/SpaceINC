package spaceinc.ui;

import java.util.List;

/**
 * Where the game's own window sits on the desktop.
 *
 * @param bounds    position and size of the window's contents when it is not maximized
 * @param maximized whether the window fills its screen
 */
public record GameWindowPlacement(WindowRect bounds, boolean maximized) {
    static final float MIN_WIDTH = 640f;
    static final float MIN_HEIGHT = 400f;
    /** How much of the title bar must be on a screen for the player to be able to grab it. */
    private static final float GRABBABLE_WIDTH = 100f;

    /**
     * The saved window as it can be shown on today's screens. It stays where it was if its
     * title bar can still be reached; otherwise, for instance after a monitor is unplugged,
     * it is centred on the first screen.
     *
     * @param screens     usable area of each screen, the main one first
     * @param titleHeight height of the title bar above the window's contents
     */
    GameWindowPlacement fittedTo(List<WindowRect> screens, float titleHeight) {
        if (screens.isEmpty()) return this;
        float width = Math.max(MIN_WIDTH, bounds.width());
        float height = Math.max(MIN_HEIGHT, bounds.height());
        boolean reachable = screens.stream().anyMatch(screen -> titleBarOn(screen, width, titleHeight));
        if (reachable) {
            return new GameWindowPlacement(new WindowRect(bounds.x(), bounds.y(), width, height), maximized);
        }
        WindowRect main = screens.get(0);
        float w = Math.min(width, main.width());
        float h = Math.min(height, main.height() - titleHeight);
        float x = main.x() + (main.width() - w) * 0.5f;
        float y = main.y() + titleHeight + (main.height() - titleHeight - h) * 0.5f;
        return new GameWindowPlacement(new WindowRect(x, y, w, h), maximized);
    }

    private boolean titleBarOn(WindowRect screen, float width, float titleHeight) {
        float across = Math.min(bounds.x() + width, screen.x() + screen.width()) - Math.max(bounds.x(), screen.x());
        float middle = bounds.y() - titleHeight * 0.5f;
        return across >= GRABBABLE_WIDTH && middle >= screen.y() && middle < screen.y() + screen.height();
    }
}
