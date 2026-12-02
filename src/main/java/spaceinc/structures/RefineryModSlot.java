package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.RefineryModSpec;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.List;

/**
 * The one slot of a Modifier node. A refinery modification is taken from the station's
 * hangar or the ship's cargo to fill it, and goes back to one of them when it is emptied.
 */
public final class RefineryModSlot {
    private RefineryModSlot() {}

    /** The modifications on hand to fit, those in the station hangar first. */
    public static List<RefineryModSpec> available(GameState s) {
        List<RefineryModSpec> found = new ArrayList<>();
        for (ShipInventory inventory : List.of(s.getHangarFor(s.activeStation), s.ship.inventory)) {
            for (ShipInventory.CargoItem item : inventory.items) {
                RefineryModSpec mod = ItemCatalog.get().refineryMods.get(item.id);
                if (mod != null && item.count > 0 && !found.contains(mod)) found.add(mod);
            }
        }
        return found;
    }

    /** Fits a modification, first putting back the one that was in the slot. */
    public static void fit(GameState s, RefineryNode modifier, RefineryModSpec mod) {
        Found stack = find(s, mod);
        if (stack == null) return;
        if (modifier.modItemId != null && !empty(s, modifier)) return;
        stack.owner().removeUnits(stack.item(), 1);
        modifier.modItemId = mod.item().id;
        s.setStatus("FITTED " + mod.item().name + ": " + mod.summary());
    }

    /**
     * Puts the modification in a slot back in the hangar, or else the ship's cargo.
     *
     * @return false if neither has room, and the slot is left as it was
     */
    public static boolean empty(GameState s, RefineryNode modifier) {
        RefineryModSpec mod = ItemCatalog.get().refineryMods.get(modifier.modItemId);
        if (mod == null) {
            modifier.modItemId = null;
            return true;
        }
        boolean stored = s.getHangarFor(s.activeStation).addOrStack(mod.item(), 1)
            || s.ship.inventory.addOrStack(mod.item(), 1);
        if (!stored) {
            s.setStatus("NO ROOM TO TAKE OUT " + mod.item().name);
            return false;
        }
        modifier.modItemId = null;
        s.setStatus("REMOVED " + mod.item().name);
        return true;
    }

    /** What a modifier node shows for its slot. */
    public static String label(RefineryNode modifier) {
        RefineryModSpec mod = ItemCatalog.get().refineryMods.get(modifier.modItemId);
        return mod == null ? "EMPTY SLOT" : mod.item().name;
    }

    /** The one-line effect of the fitted modification, or a prompt if there is none. */
    public static String summary(RefineryNode modifier) {
        RefineryModSpec mod = ItemCatalog.get().refineryMods.get(modifier.modItemId);
        return mod == null ? "CLICK SLOT TO FIT A MOD" : mod.summary();
    }

    /** A stack of a modification, and the inventory holding it. */
    private record Found(ShipInventory owner, ShipInventory.CargoItem item) {}

    private static Found find(GameState s, RefineryModSpec mod) {
        for (ShipInventory inventory : List.of(s.getHangarFor(s.activeStation), s.ship.inventory)) {
            for (ShipInventory.CargoItem item : inventory.items) {
                if (item.id.equals(mod.item().id) && item.count > 0) return new Found(inventory, item);
            }
        }
        return null;
    }
}
