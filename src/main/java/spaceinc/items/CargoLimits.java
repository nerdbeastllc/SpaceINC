package spaceinc.items;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.DroneType;

import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * How many units of an item fit in what room is left, by mass and by volume.
 */
public final class CargoLimits {
    private CargoLimits() {}

    /** Units of the item, up to the wanted number, that fit in this much free mass and volume. */
    public static int unitsThatFit(ShipInventory.ItemSpec spec, double freeMassKg, double freeVolumeM3, int wanted) {
        int fit = Math.min(wanted, byMeasure(freeMassKg, spec.unitMassKg));
        return Math.max(0, Math.min(fit, byMeasure(freeVolumeM3, spec.unitVolumeM3)));
    }

    /** Units of the item, up to the wanted number, that an inventory would take now. */
    public static int unitsThatFit(ShipInventory inv, ShipInventory.ItemSpec spec, int wanted) {
        int fit = unitsThatFit(spec, inv.maxMassKg - inv.getUsedMassKg(), inv.maxVolumeM3 - inv.getUsedVolumeM3(), wanted);
        return (fit > 0 && inv.canAccept(spec, fit)) ? fit : 0;
    }

    /** Units of the item, up to the wanted number, that still fit in a drone's hold. */
    public static int unitsThatFit(DroneType.Hold hold, Map<String, Integer> aboard, ShipInventory.ItemSpec spec, int wanted) {
        return unitsThatFit(spec, hold.massKg() - massOf(aboard), hold.volumeM3() - volumeOf(aboard), wanted);
    }

    private static int byMeasure(double free, double perUnit) {
        if (perUnit <= 0.0) return Integer.MAX_VALUE;
        return (int) Math.floor(Math.max(0.0, free) / perUnit + 1e-9);
    }

    public static double massOf(Map<String, Integer> items) {
        return total(items, spec -> spec.unitMassKg);
    }

    public static double volumeOf(Map<String, Integer> items) {
        return total(items, spec -> spec.unitVolumeM3);
    }

    /** Items that config no longer defines weigh and take up nothing. */
    private static double total(Map<String, Integer> items, ToDoubleFunction<ShipInventory.ItemSpec> perUnit) {
        double total = 0.0;
        for (Map.Entry<String, Integer> e : items.entrySet()) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(e.getKey());
            if (spec != null) total += perUnit.applyAsDouble(spec) * e.getValue();
        }
        return total;
    }

    /** What a hold carries, for the player: "16X IRON (+1 MORE) - 120/400 KG", or "EMPTY (0/400 KG)". */
    public static String describeHold(Map<String, Integer> aboard, DroneType.Hold hold) {
        String load = String.format("%.0f/%.0f KG", massOf(aboard), hold.massKg());
        if (aboard.isEmpty()) return "EMPTY (" + load + ")";
        Map.Entry<String, Integer> first = aboard.entrySet().iterator().next();
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(first.getKey());
        String name = (spec != null) ? spec.name : first.getKey();
        String more = aboard.size() > 1 ? " (+" + (aboard.size() - 1) + " MORE)" : "";
        return first.getValue() + "X " + name + more + " - " + load;
    }
}
