package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * The PICKUP button in the title bar of the hangar / storage window: whether logistics drones
 * may take goods from this storage (ALLOW LOGISTICS PICKUP). Every storage allows it until
 * the player turns it off.
 */
public final class LogisticsPickupButton {
    private static final float WIDTH = 92f;
    private static final float HEIGHT = 20f;
    /** From the window's right edge, left of the SORT button. */
    private static final float FROM_RIGHT = 194f;
    private static final HudOverlay.Rgba ON_FILL = new HudOverlay.Rgba(0.10f, 0.30f, 0.20f, 0.95f);
    private static final HudOverlay.Rgba OFF_FILL = new HudOverlay.Rgba(0.30f, 0.12f, 0.10f, 0.95f);

    private LogisticsPickupButton() {}

    static WindowRect at(GameState s) {
        return new WindowRect(s.stationInvX + s.stationInvW - FROM_RIGHT, s.stationInvY + 4f, WIDTH, HEIGHT);
    }

    static boolean isAllowed(GameState s) {
        return !s.logisticsPickupBlocked.contains(StorageWindow.siteId(s));
    }

    public static void draw(HudOverlay hud, GameState s) {
        WindowRect at = at(s);
        boolean on = isAllowed(s);
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), on ? ON_FILL : OFF_FILL);
        hud.drawText(at.x() + 8, at.y() + 5, 1.2f, on ? "PICKUP: ON" : "PICKUP: OFF", on ? HudOverlay.GREEN : HudOverlay.GOLD);
    }

    /** Returns true if the click was on the button, which then switches pickup on or off. */
    static boolean tryClick(GameState s, float x, float y) {
        WindowRect at = at(s);
        if (!InventoryUiController.hitRect(x, y, at.x(), at.y(), at.width(), at.height())) return false;
        toggle(s);
        return true;
    }

    static void toggle(GameState s) {
        String id = StorageWindow.siteId(s);
        // Removing it means it was blocked and is now allowed; otherwise block it.
        boolean nowAllowed = s.logisticsPickupBlocked.remove(id);
        if (!nowAllowed) s.logisticsPickupBlocked.add(id);
        s.setStatus("ALLOW LOGISTICS PICKUP: " + (nowAllowed ? "ON" : "OFF") + " - " + StorageWindow.title(s));
    }
}
