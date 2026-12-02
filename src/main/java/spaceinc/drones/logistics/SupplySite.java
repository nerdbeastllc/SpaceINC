package spaceinc.drones.logistics;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryGraph;

import org.joml.Vector3f;

/**
 * A storage logistics drones can fetch from or deliver to: a station hangar or the storage
 * of one of the player's finished structures, in the system the player is in.
 *
 * @param position live position; a station's moves along its orbit
 * @param factory  true for a factory station or an orbital factory, which a drone can supply
 */
public record SupplySite(String id, String name, ShipInventory inventory, Vector3f position, float radius, boolean factory) {

    /** The factory's production graph, or null if it has none yet or is not a factory. */
    FactoryGraph graph(GameState s) {
        return factory ? s.stationFactories.get(id) : null;
    }

    boolean allowsPickup(GameState s) {
        return !s.logisticsPickupBlocked.contains(id);
    }

    /** Units of the item stored here. */
    int count(String itemId) {
        int n = 0;
        for (ShipInventory.CargoItem item : inventory.items) {
            if (item.id.equals(itemId)) n += item.count;
        }
        return n;
    }
}
