package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Counting and taking items from a hold or a store. */
public final class Goods {
    private Goods() {}

    public static int count(ShipInventory inv, String itemId) {
        int n = 0;
        for (ShipInventory.CargoItem item : inv.items) {
            if (item.id.equals(itemId)) n += item.count;
        }
        return n;
    }

    /** Takes up to this many units of an item. @return how many were taken */
    public static int take(ShipInventory inv, String itemId, int most) {
        int moved = 0;
        for (ShipInventory.CargoItem stack : List.copyOf(inv.items)) {
            if (moved >= most || !stack.id.equals(itemId)) continue;
            int units = Math.min(stack.count, most - moved);
            inv.removeUnits(stack, units);
            moved += units;
        }
        return moved;
    }

    /** True if the inventory holds every item at its count. */
    public static boolean hasAll(ShipInventory inv, Map<String, Integer> goods) {
        return goods.entrySet().stream().allMatch(e -> count(inv, e.getKey()) >= e.getValue());
    }

    public static void takeAll(ShipInventory inv, Map<String, Integer> goods) {
        goods.forEach((id, n) -> take(inv, id, n));
    }

    /** "20 HL-PLT AND 10 PRSV", by short code. */
    public static String list(Map<String, Integer> goods) {
        List<String> parts = goods.entrySet().stream().map(e -> e.getValue() + " " + code(e.getKey())).collect(Collectors.toList());
        if (parts.size() < 2) return String.join("", parts);
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " AND " + parts.get(parts.size() - 1);
    }

    public static String code(String itemId) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(itemId);
        return spec == null ? itemId : spec.shortCode;
    }
}
