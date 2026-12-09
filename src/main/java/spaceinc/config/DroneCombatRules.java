package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.drones.DroneType;

import java.util.EnumMap;
import java.util.Map;

/**
 * The "droneCombat" block of config/items.yaml: how much punishment each kind of drone
 * takes, when mining drones run from hostiles, how combat drones fight and how repair
 * drones mend, and how drones that can warp do it.
 */
public record DroneCombatRules(Durability durability, Ranges ranges, Gun gun, Repair repair, Warp warp) {

    /**
     * @param capacity          shield and hull of each kind of drone
     * @param shieldRegen       shield points a second a drone's shield recharges
     * @param destroyedFromTier from this system tier a drone with no hull left is destroyed;
     *                          below it the drone is only disabled
     */
    public record Durability(Map<DroneType.Model, Hitpoints.Capacity> capacity, double shieldRegen, int destroyedFromTier) {
        public Hitpoints.Capacity of(DroneType.Model model) {
            return capacity.getOrDefault(model, NO_HULL);
        }
    }

    /**
     * Distances in km, and how long mining drones wait before going back to work.
     *
     * @param evadeDistance   mining drones run to the ship when a raider comes this close
     * @param safeSeconds     and return to work once none has been near for this long
     * @param recoverDistance the ship takes a disabled drone in tow from this close
     * @param guardRadius     combat drones guarding something circle it this far out
     */
    public record Ranges(double evadeDistance, double safeSeconds, double recoverDistance, double guardRadius) {}

    /**
     * A combat drone's gun.
     *
     * @param weaponId    the weapon mod it carries inside
     * @param accuracy    share of shots that hit a slow, ship-sized target
     * @param damageShare share of the weapon's damage a drone's smaller gun does
     */
    public record Gun(String weaponId, double accuracy, double damageShare) {
        /** The weapon's figures, or null if config has no such weapon. */
        public WeaponSpec weapon() {
            return ItemCatalog.get().weapons.get(weaponId);
        }
    }

    /**
     * What a repair drone does.
     *
     * @param reach         km from the edge of what it mends that it works from
     * @param droneHull     hull points a second it mends on a drone
     * @param structureHull hull points a second it mends on a structure
     */
    public record Repair(double reach, double droneHull, double structureHull) {}

    /**
     * How a drone that can warp does it. It burns no fuel.
     *
     * @param speed  km a second under warp
     * @param fromKm it warps to anything farther away than this
     * @param dropKm and drops out of warp this close, once what it flies to is no longer racing away
     */
    public record Warp(double speed, double fromKm, double dropKm) {}

    private static final Hitpoints.Capacity NO_HULL = new Hitpoints.Capacity(0.0, 1.0);

    /** For a config without a "droneCombat" block. */
    static final DroneCombatRules DEFAULT = new DroneCombatRules(
        new Durability(defaultCapacity(), 20.0, 4),
        new Ranges(40.0, 3.0, 5.0, 8.0),
        new Gun("MOD_AUTOCANNON", 0.75, 0.45),
        new Repair(4.0, 20.0, 30.0),
        new Warp(600.0, 20.0, 15.0));

    public static DroneCombatRules get() {
        return ItemCatalog.get().droneCombat;
    }

    private static Map<DroneType.Model, Hitpoints.Capacity> defaultCapacity() {
        Map<DroneType.Model, Hitpoints.Capacity> capacity = new EnumMap<>(DroneType.Model.class);
        capacity.put(DroneType.Model.MINING, new Hitpoints.Capacity(0.0, 200.0));
        capacity.put(DroneType.Model.COMBAT, new Hitpoints.Capacity(200.0, 500.0));
        capacity.put(DroneType.Model.BUILDER, new Hitpoints.Capacity(0.0, 250.0));
        capacity.put(DroneType.Model.LOGISTICS, new Hitpoints.Capacity(0.0, 400.0));
        capacity.put(DroneType.Model.REPAIR, new Hitpoints.Capacity(100.0, 300.0));
        return Map.copyOf(capacity);
    }
}
