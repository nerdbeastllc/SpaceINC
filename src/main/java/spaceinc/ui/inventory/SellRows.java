package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.List;

/**
 * What a station's SELL terminal lists: the station hangar first, then, when the ship is close enough
 * to trade, the ship's own hold, so cargo can be sold without moving it to the hangar first.
 */
public final class SellRows {
    /** One row: an item and the inventory it is sold from. */
    public record Row(ShipInventory from, ShipInventory.CargoItem item, boolean inHold) {}

    private SellRows() {}

    public static List<Row> of(GameState s) {
        List<Row> rows = new ArrayList<>();
        ShipInventory hangar = s.getHangarFor(s.activeStation);
        for (ShipInventory.CargoItem item : hangar.items) rows.add(new Row(hangar, item, false));
        if (!isShipInRange(s)) return rows;
        for (ShipInventory.CargoItem item : s.ship.inventory.items) rows.add(new Row(s.ship.inventory, item, true));
        return rows;
    }

    /** The ship is close enough to the station to trade from its hold. */
    public static boolean isShipInRange(GameState s) {
        return s.activeStation != null
            && s.ship.position.distance(s.activeStation.position) <= StorageWindow.TRANSFER_RANGE;
    }
}
