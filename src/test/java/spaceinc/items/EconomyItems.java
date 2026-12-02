package spaceinc.items;

import spaceinc.config.ItemCatalog;

import java.util.List;

/**
 * Configured and made-up items, and shorthand for putting them in a cargo grid.
 */
public final class EconomyItems {
    private EconomyItems() {}

    static ShipInventory.ItemSpec spec(String id) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(id);
        if (spec == null) throw new AssertionError("No configured item " + id);
        return spec;
    }

    /** An item config does not have, such as one that does not stack. */
    public static ShipInventory.ItemSpec custom(String id, String kind, boolean stackable) {
        return new ShipInventory.ItemSpec(id, id, id, kind, stackable, 1.0, 1.0);
    }

    public static ShipInventory emptyHold() {
        return new ShipInventory(500.0, 250.0, false);
    }

    /** A hold with room for any amount, as a station hangar has. */
    static ShipInventory bigHold() {
        return new ShipInventory(500_000.0, 250_000.0, false);
    }

    public static ShipInventory.CargoItem put(ShipInventory hold, String id, int count, int col, int row) {
        return put(hold, spec(id), count, col, row);
    }

    public static ShipInventory.CargoItem put(ShipInventory hold, ShipInventory.ItemSpec spec, int count,
                                       int col, int row) {
        ShipInventory.CargoItem item = new ShipInventory.CargoItem(spec, count, col, row);
        hold.items.add(item);
        return item;
    }

    /** Fills every free slot with a different stack that nothing else can join. */
    public static void fillSlots(ShipInventory hold) {
        for (int[] slot = hold.findFirstEmptySlot(); slot != null; slot = hold.findFirstEmptySlot()) {
            put(hold, custom("FILLER_" + hold.items.size(), "JUNK", false), 1, slot[0], slot[1]);
        }
    }

    /** One stack as "id xN @col,row". */
    public static String describe(ShipInventory.CargoItem item) {
        return item.id + " x" + item.count + " @" + item.gridCol + "," + item.gridRow;
    }

    public static List<String> layout(ShipInventory hold) {
        return hold.items.stream().map(EconomyItems::describe).toList();
    }
}
