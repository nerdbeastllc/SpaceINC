package spaceinc.economy;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.ui.inventory.StorageWindow;

/**
 * Oxygen, hydrogen and xenon on sale at the player's own base station, in packs, at the core list
 * price, loaded straight into the ship's hold.
 */
public final class StationSupplies {
    private StationSupplies() {}

    /** True for a finished player base station that is not a settlement. */
    public static boolean sells(PlayerStructure ps) {
        return ps.type == StructureType.PLAYER_STATION && !ps.proto && ps.settlement == null;
    }

    /** Units in one pack for this tank, or 0 if none is sold. */
    public static int packUnits(ShipTanks.Tank tank) {
        return ItemCatalog.get().economy.supplyPacks().getOrDefault(tank, 0);
    }

    /** What one pack costs. */
    public static int packPrice(ShipTanks.Tank tank) {
        return MarketCatalog.findById(itemFor(tank)).buyPrice * packUnits(tank);
    }

    private static String itemFor(ShipTanks.Tank tank) {
        return ItemCatalog.get().survival.fuelItem(tank);
    }

    /** Buys one pack for this tank into the hold; the status line says how it went. */
    public static void buy(GameState s, PlayerStructure ps, ShipTanks.Tank tank) {
        String refusal = refusal(s, ps, tank);
        if (refusal != null) {
            s.setStatus(refusal);
            return;
        }
        MarketCatalog.MarketListing listing = MarketCatalog.findById(itemFor(tank));
        int units = packUnits(tank);
        if (!s.ship.inventory.addOrStack(listing.item, units)) {
            s.setStatus("YOUR HOLD IS FULL");
            return;
        }
        int price = packPrice(tank);
        s.credits -= price;
        s.setStatus("BOUGHT " + units + "X " + listing.item.name + " FOR " + price + " CR");
    }

    private static String refusal(GameState s, PlayerStructure ps, ShipTanks.Tank tank) {
        if (!ps.isWorking()) return ps.type.displayName + " IS NOT WORKING";
        if (s.ship.position.distance(ps.position) > StorageWindow.TRANSFER_RANGE) {
            return String.format("APPROACH <= %.0f KM TO LOAD SUPPLIES", StorageWindow.TRANSFER_RANGE);
        }
        int price = packPrice(tank);
        return s.credits < price ? "INSUFFICIENT CREDITS (NEED " + price + " CR)" : null;
    }
}
