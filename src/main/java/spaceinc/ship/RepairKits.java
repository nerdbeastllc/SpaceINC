package spaceinc.ship;

import spaceinc.combat.allies.DroneDamage;
import spaceinc.config.ItemCatalog;
import spaceinc.config.StructureCombatRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

/**
 * Hull repair kits carried in the ship's cargo. [R] uses one: over a few seconds it mends
 * the ship's hull and then any drone in tow. Only one kit works at a time, and what is
 * left of it is lost once there is nothing more to mend.
 */
public final class RepairKits {
    private RepairKits() {}

    /** Uses a kit from the cargo, if one is there and something needs mending. */
    public static void use(GameState s) {
        StructureCombatRules.RepairKit kit = StructureCombatRules.get().repairKit();
        ShipInventory.CargoItem carried = carried(s, kit.itemId());
        if (s.combat.kitHullLeft > 0.0) s.setStatus("A REPAIR KIT IS ALREADY AT WORK");
        else if (!needsMending(s)) s.setStatus("NOTHING TO REPAIR: HULL INTACT, NO DRONES IN TOW");
        else if (carried == null) s.setStatus("NO REPAIR KITS IN CARGO - BUY OR BUILD " + kitName(kit));
        else start(s, kit, carried);
    }

    private static void start(GameState s, StructureCombatRules.RepairKit kit, ShipInventory.CargoItem carried) {
        s.ship.inventory.removeUnits(carried, 1);
        s.combat.kitHullLeft = kit.hull();
        s.setStatus(String.format("REPAIR KIT IN USE: %.0f HULL OVER %.0f S", kit.hull(), kit.seconds()));
    }

    /** Mends a little each frame while a kit is at work. */
    public static void update(GameState s, double dt) {
        if (s.combat.kitHullLeft <= 0.0) return;
        if (!needsMending(s)) {
            s.combat.kitHullLeft = 0.0;
            return;
        }
        double amount = Math.min(s.combat.kitHullLeft, StructureCombatRules.get().repairKit().perSecond() * dt);
        s.combat.kitHullLeft -= amount;
        double left = amount - s.ship.hitpoints.repairHull(amount);
        Drone towed = towedDrone(s);
        if (left > 0.0 && towed != null) DroneDamage.repair(towed, left);
    }

    static boolean needsMending(GameState s) {
        return s.ship.hitpoints.hullDamage() > 0.0 || towedDrone(s) != null;
    }

    /** A drone in tow, waiting for repair, or null. */
    static Drone towedDrone(GameState s) {
        for (Drone d : s.deployedDrones) {
            if (d.state == Drone.State.IN_TOW) return d;
        }
        return null;
    }

    private static ShipInventory.CargoItem carried(GameState s, String itemId) {
        for (ShipInventory.CargoItem item : s.ship.inventory.items) {
            if (item.id.equals(itemId) && item.count > 0) return item;
        }
        return null;
    }

    private static String kitName(StructureCombatRules.RepairKit kit) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(kit.itemId());
        return spec == null ? kit.itemId() : spec.name;
    }
}
