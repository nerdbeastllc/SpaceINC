package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.items.InventorySorter;
import spaceinc.items.ShipInventory;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * The SORT button in the title bar of the ship cargo and station hangar windows.
 */
public final class InventorySortButton {
    private static final float WIDTH = 60f;
    private static final float HEIGHT = 20f;
    /** From the window's right edge; the ship's window leaves room for RECALL ALL. */
    private static final float SHIP_FROM_RIGHT = 202f;
    private static final float HANGAR_FROM_RIGHT = 94f;

    private InventorySortButton() {}

    public static WindowRect onShipWindow(GameState s) {
        return new WindowRect(s.invX + s.invW - SHIP_FROM_RIGHT, s.invY + 4f, WIDTH, HEIGHT);
    }

    public static WindowRect onHangarWindow(GameState s) {
        return new WindowRect(s.stationInvX + s.stationInvW - HANGAR_FROM_RIGHT, s.stationInvY + 4f, WIDTH, HEIGHT);
    }

    public static void draw(HudOverlay hud, WindowRect at) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), new HudOverlay.Rgba(0.10f, 0.24f, 0.34f, 0.95f));
        hud.drawText(at.x() + 13, at.y() + 5, 1.25f, "SORT", HudOverlay.WHITE);
    }

    static boolean isHit(WindowRect at, float x, float y) {
        return InventoryUiController.hitRect(x, y, at.x(), at.y(), at.width(), at.height());
    }

    static void sort(GameState s, ShipInventory inventory) {
        var joined = InventorySorter.sort(inventory);
        // The info panel must not go on describing a stack that is now part of another.
        if (s.selectedTarget != null && joined.contains(s.selectedTarget.cargoItem)) s.selectedTarget = null;
        s.setStatus("SORTED CARGO");
    }
}
