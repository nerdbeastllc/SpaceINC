package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * Where the BUY terminal puts what is bought: straight into the ship's hold, when the ship is close
 * enough and the toggle on the terminal's title bar says so, or else the station's hangar.
 */
public final class MarketDelivery {
    private static final float WIDTH = 190f;
    private static final float HEIGHT = 20f;
    /** From the terminal's right edge, past the close button. */
    private static final float RIGHT = 34f;

    private MarketDelivery() {}

    /** True when a purchase goes to the hold. */
    public static boolean toHold(GameState s) {
        return s.buyToHold && SellRows.isShipInRange(s);
    }

    /** The inventory a purchase goes into. */
    public static ShipInventory destination(GameState s) {
        return toHold(s) ? s.ship.inventory : s.getHangarFor(s.activeStation);
    }

    static String label(GameState s) {
        if (!s.buyToHold) return "DELIVER: HANGAR";
        return SellRows.isShipInRange(s) ? "DELIVER: HOLD" : "DELIVER: HANGAR (FAR)";
    }

    private static WindowRect button(float marketX, float marketY, float marketW) {
        return new WindowRect(marketX + marketW - RIGHT - WIDTH, marketY + 4f, WIDTH, HEIGHT);
    }

    public static void draw(HudOverlay hud, GameState s, float marketX, float marketY, float marketW) {
        WindowRect b = button(marketX, marketY, marketW);
        boolean hold = toHold(s);
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.06f, 0.14f, 0.22f, 0.95f));
        hud.drawRect(b.x(), b.y() + b.height() - 1.5f, b.width(), 1.5f, hold ? HudOverlay.GREEN : HudOverlay.MUTED);
        hud.drawText(b.x() + 8, b.y() + 5, 1.2f, label(s), hold ? HudOverlay.GREEN : HudOverlay.WHITE);
    }

    /** Toggles hold or hangar. @return true if the click was on the toggle */
    public static boolean click(GameState s, float marketX, float marketY, float marketW, float x, float y) {
        if (!button(marketX, marketY, marketW).contains(x, y)) return false;
        s.buyToHold = !s.buyToHold;
        s.setStatus(s.buyToHold ? "PURCHASES GO TO YOUR HOLD WHEN IN RANGE" : "PURCHASES GO TO THE STATION HANGAR");
        return true;
    }
}
