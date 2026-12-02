package spaceinc.ship;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;

import java.util.EnumMap;
import java.util.Map;

/**
 * The ship's three tanks. Each holds from 0 (empty) to 1 (full), and an empty one is
 * filled again by using up one unit of its element from the cargo hold.
 */
public final class ShipTanks {
    public enum Tank { OXYGEN, HYDROGEN, XENON }

    /** Rounding in the many small drains must not leave a trace that counts as fuel. */
    private static final double EMPTY = 1e-9;

    private final Map<Tank, Double> levels = new EnumMap<>(Tank.class);

    public ShipTanks() {
        for (Tank tank : Tank.values()) levels.put(tank, 1.0);
    }

    public double level(Tank tank) {
        return levels.get(tank);
    }

    public void setLevel(Tank tank, double level) {
        levels.put(tank, level < EMPTY ? 0.0 : Math.min(1.0, level));
    }

    public boolean isEmpty(Tank tank) {
        return level(tank) <= 0.0;
    }

    public boolean isFull(Tank tank) {
        return level(tank) >= 1.0;
    }

    /** Uses up part of a tank; the share is a fraction of a full one. */
    void drain(Tank tank, double share) {
        setLevel(tank, level(tank) - share);
    }

    public void copyFrom(ShipTanks other) {
        levels.putAll(other.levels);
    }

    /** Fills an empty tank from one unit of its element, if the cargo hold has any. */
    void refillIfEmpty(Tank tank, ShipInventory cargo) {
        if (!isEmpty(tank)) return;
        String itemId = ItemCatalog.get().survival.fuelItem(tank);
        for (ShipInventory.CargoItem item : cargo.items) {
            if (item.id.equals(itemId) && item.count > 0) {
                cargo.removeUnits(item, 1);
                setLevel(tank, 1.0);
                return;
            }
        }
    }

    /** Units in the cargo hold that can still refill a tank. */
    public static int spareUnits(Tank tank, ShipInventory cargo) {
        String itemId = ItemCatalog.get().survival.fuelItem(tank);
        return cargo.items.stream().filter(i -> i.id.equals(itemId)).mapToInt(i -> i.count).sum();
    }
}
