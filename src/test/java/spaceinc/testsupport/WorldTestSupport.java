package spaceinc.testsupport;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.ship.Ship;

import org.joml.Vector3f;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Small helpers shared by the tests of space, flight and survival.
 */
public final class WorldTestSupport {
    private WorldTestSupport() {}

    public static void assertNear(Vector3f expected, Vector3f actual, float tolerance) {
        assertEquals(0f, expected.distance(actual), tolerance,
            () -> "Expected " + expected + " but was " + actual);
    }

    /** The unit vector from one point towards another. */
    public static Vector3f direction(Vector3f from, Vector3f to) {
        return new Vector3f(to).sub(from).normalize();
    }

    /** A modification as config defines it. */
    static ModSpec mod(String id) {
        ModSpec mod = ItemCatalog.get().mods.get(id);
        if (mod == null) throw new AssertionError("No modification " + id);
        return mod;
    }

    public static void fit(Ship ship, int slot, String modId) {
        ModSpec mod = mod(modId);
        ship.fitting.fit(mod.slotType(), slot, mod);
    }

    /** Takes every unit of an item out of an inventory. */
    public static void removeAll(ShipInventory inventory, String itemId) {
        inventory.items.removeIf(item -> item.id.equals(itemId));
    }

    public static ShipInventory.CargoItem stack(ShipInventory inventory, String itemId) {
        return inventory.items.stream().filter(item -> item.id.equals(itemId)).findFirst()
            .orElseThrow(() -> new AssertionError("No " + itemId + " in the cargo"));
    }
}
