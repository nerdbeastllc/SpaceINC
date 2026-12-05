package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.structures.StructureType;

import java.util.EnumMap;
import java.util.Map;

/**
 * The "structureCombat" block of config/items.yaml: how much punishment each finished
 * structure takes, how weapon batteries and shield arrays defend, what a repair costs,
 * and what a repair kit mends.
 */
public record StructureCombatRules(Map<StructureType, Hitpoints.Capacity> capacity, Battery battery, ShieldArray array,
                            Losses losses, RepairKit repairKit) {

    /**
     * @param weaponSlots weapon mods a weapon battery carries
     * @param accuracy    share of shots that hit a slow, ship-sized target
     */
    public record Battery(int weaponSlots, double accuracy) {}

    /**
     * @param regen    shield points a second the array's shield recharges, once unhit for a while
     * @param radiusKm the array shields every structure this close to it
     */
    public record ShieldArray(double regen, double radiusKm) {}

    /**
     * @param repairShare share of its build materials a structure with no hull takes to repair
     * @param stolenShare share of a structure's storage the raider that knocks it out takes
     */
    public record Losses(double repairShare, double stolenShare) {}

    /**
     * @param itemId  the item used up
     * @param hull    hull it mends in all
     * @param seconds over this many seconds
     */
    public record RepairKit(String itemId, double hull, double seconds) {
        public double perSecond() {
            return hull / seconds;
        }
    }

    /** For a config without a "structureCombat" block. */
    static final StructureCombatRules DEFAULT = new StructureCombatRules(defaultCapacity(),
        new Battery(4, 0.75), new ShieldArray(40.0, 60.0), new Losses(0.25, 0.2),
        new RepairKit("SUB_REPAIR_KIT", 150.0, 10.0));

    public static StructureCombatRules get() {
        return ItemCatalog.get().structureCombat;
    }

    public Hitpoints.Capacity of(StructureType type) {
        return capacity.getOrDefault(type, new Hitpoints.Capacity(0.0, 1.0));
    }

    private static Map<StructureType, Hitpoints.Capacity> defaultCapacity() {
        Map<StructureType, Hitpoints.Capacity> capacity = new EnumMap<>(StructureType.class);
        capacity.put(StructureType.PLAYER_STATION, new Hitpoints.Capacity(0.0, 8000.0));
        capacity.put(StructureType.STORAGE_DEPOT, new Hitpoints.Capacity(0.0, 5000.0));
        capacity.put(StructureType.ORBITAL_FACTORY, new Hitpoints.Capacity(0.0, 5000.0));
        capacity.put(StructureType.WEAPON_BATTERY, new Hitpoints.Capacity(0.0, 3000.0));
        capacity.put(StructureType.SHIELD_ARRAY, new Hitpoints.Capacity(6000.0, 2000.0));
        capacity.put(StructureType.SURFACE_MINE, new Hitpoints.Capacity(0.0, 3000.0));
        capacity.put(StructureType.GAS_HARVESTER, new Hitpoints.Capacity(0.0, 3000.0));
        capacity.put(StructureType.SETTLEMENT, new Hitpoints.Capacity(0.0, 6000.0));
        capacity.put(StructureType.JUMP_GATE, new Hitpoints.Capacity(0.0, 12000.0));
        return Map.copyOf(capacity);
    }
}
