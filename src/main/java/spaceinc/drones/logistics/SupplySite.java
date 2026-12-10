package spaceinc.drones.logistics;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryGraph;

import org.joml.Vector3f;

/**
 * A storage logistics drones can fetch from or deliver to: a station hangar or the storage
 * of one of the player's finished structures, in the player's system (or, for the player's own
 * structures, in a system a drone is working in off-screen).
 *
 * @param position live position; a station's moves along its orbit
 * @param role     what the site is to logistics: whether a drone can serve it, and what it wants
 */
public record SupplySite(String id, String name, ShipInventory inventory, Vector3f position, float radius, Role role) {

    /** What a site is to logistics drones. */
    public enum Role {
        /** A factory station or an orbital factory: a drone keeps its production lines supplied. */
        FACTORY,
        /** A settlement or colony: a drone keeps its upkeep in store. */
        SETTLEMENT,
        /** A storage depot or the player's base station: a drone empties the outposts here into it. */
        DEPOT,
        /** A surface mine or gas harvester: a store drones fetch from. */
        OUTPOST,
        /** Any other storage: drones fetch from it, but cannot be given it. */
        STORE;

        /** True if a logistics drone can be given a site of this role to serve. */
        public boolean served() {
            return this == FACTORY || this == SETTLEMENT || this == DEPOT;
        }
    }

    /** True for a factory station or an orbital factory, which a drone can supply. */
    public boolean factory() {
        return role == Role.FACTORY;
    }

    /** The factory's production graph, or null if it has none yet or is not a factory. */
    FactoryGraph graph(GameState s) {
        return factory() ? s.stationFactories.get(id) : null;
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
