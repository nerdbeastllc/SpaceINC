package spaceinc.drones;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;

import java.util.Set;

/**
 * A kind of player drone, defined under "drones" in config/items.yaml.
 * A new drone needs only config: its abilities and one of the built-in models.
 */
public final class DroneType {
    public enum Ability { MINE, COMBAT, BUILD, HAUL, REPAIR, WARP }

    /** Built-in 3D mesh and cargo tile icon. */
    public enum Model { MINING, COMBAT, BUILDER, LOGISTICS, REPAIR }

    public static final class Look {
        final Model model;
        final float[] color;

        public Look(Model model, float[] color) {
            this.model = model;
            this.color = color;
        }
    }

    /** What a hauling drone's hold carries; zero for drones that haul nothing. */
    public record Hold(double massKg, double volumeM3) {
        public static final Hold NONE = new Hold(0.0, 0.0);
    }

    private static final String ID_PREFIX = "DRONE_";

    /** Config key, also the type name stored in saved games. */
    public final String key;
    public final String displayName;
    public final boolean canMine;
    public final boolean canCombat;
    public final boolean canBuild;
    public final boolean canHaul;
    /** Looks after itself: mends damaged drones and structures with no orders. */
    public final boolean canRepair;
    /** Warps, fuel free, to anything far off; see {@link DroneWarp}. */
    public final boolean canWarp;
    public final Hold hold;
    public final float accentR;
    public final float accentG;
    public final float accentB;
    public final Model model;
    private final ShipInventory.ItemSpec item;

    public DroneType(ShipInventory.ItemSpec item, Set<Ability> abilities, Look look) {
        this(item, abilities, look, Hold.NONE);
    }

    public DroneType(ShipInventory.ItemSpec item, Set<Ability> abilities, Look look, Hold hold) {
        this.item = item;
        this.key = item.id.substring(ID_PREFIX.length());
        this.displayName = item.name;
        this.canMine = abilities.contains(Ability.MINE);
        this.canCombat = abilities.contains(Ability.COMBAT);
        this.canBuild = abilities.contains(Ability.BUILD);
        this.canHaul = abilities.contains(Ability.HAUL);
        this.canRepair = abilities.contains(Ability.REPAIR);
        this.canWarp = abilities.contains(Ability.WARP);
        this.hold = hold;
        this.accentR = look.color[0];
        this.accentG = look.color[1];
        this.accentB = look.color[2];
        this.model = look.model;
    }

    public ShipInventory.ItemSpec toItemSpec() {
        return item;
    }

    /** Returns null when config has no drone with this key. */
    public static DroneType find(String key) {
        return ItemCatalog.get().drones.get(key);
    }

    public static DroneType fromItemId(String id) {
        for (DroneType t : ItemCatalog.get().drones.values()) {
            if (t.item.id.equals(id)) return t;
        }
        return null;
    }
}
