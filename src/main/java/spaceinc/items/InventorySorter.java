package spaceinc.items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tidies a cargo grid: joins stacks of the same item, then lines the stacks up from
 * the top left by kind of item and, within a kind, by name.
 */
public final class InventorySorter {
    /** Kinds in the order they are shown; any other kind goes last. */
    private static final List<String> KIND_ORDER = List.of(
        "DRONE", "ELEMENT", "ORE", "SUBCOMPONENT", "GOODS",
        "MOD_WEAPON", "MOD_SHIELD", "MOD_PROPULSION", "MOD_UTILITY", "REFINERY_MOD", "BLUEPRINT");

    private static final Comparator<ShipInventory.CargoItem> ORDER = Comparator
        .<ShipInventory.CargoItem>comparingInt(item -> rank(item.kind))
        .thenComparing(item -> item.name);

    private InventorySorter() {}

    /** @return the stacks that were joined into another and are no longer in the inventory */
    public static List<ShipInventory.CargoItem> sort(ShipInventory inventory) {
        List<ShipInventory.CargoItem> joined = joinStacks(inventory);
        List<ShipInventory.CargoItem> kept = new ArrayList<>(inventory.items);
        kept.removeAll(joined);
        kept.sort(ORDER);
        arrange(kept);
        inventory.items.clear();
        inventory.items.addAll(kept);
        inventory.scrollRow = 0;
        return joined;
    }

    /** Moves each item's units into the first stack of that item and returns the others. */
    private static List<ShipInventory.CargoItem> joinStacks(ShipInventory inventory) {
        List<ShipInventory.CargoItem> joined = new ArrayList<>();
        Map<String, ShipInventory.CargoItem> stacks = new HashMap<>();
        for (ShipInventory.CargoItem item : inventory.items) {
            ShipInventory.CargoItem stack = item.stackable ? stacks.putIfAbsent(item.id, item) : null;
            if (stack == null) continue;
            stack.count += item.count;
            joined.add(item);
            if (inventory.selectedItem == item) inventory.selectedItem = stack;
        }
        return joined;
    }

    private static void arrange(List<ShipInventory.CargoItem> items) {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).gridCol = i % ShipInventory.COLS;
            items.get(i).gridRow = i / ShipInventory.COLS;
        }
    }

    private static int rank(String kind) {
        int rank = KIND_ORDER.indexOf(kind);
        return (rank >= 0) ? rank : KIND_ORDER.size();
    }
}
