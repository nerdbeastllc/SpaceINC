package spaceinc;

import java.util.Set;

/**
 * A kind of player drone, defined under "drones" in config/items.yaml.
 * A new drone needs only config: its abilities and one of the built-in models.
 */
public final class DroneType {
    public enum Ability { MINE, COMBAT, BUILD }

    /** Built-in 3D mesh and cargo tile icon. */
    public enum Model { MINING, COMBAT, BUILDER }

    static final class Look {
        final Model model;
        final float[] color;

        Look(Model model, float[] color) {
            this.model = model;
            this.color = color;
        }
    }

    private static final String ID_PREFIX = "DRONE_";

    /** Config key, also the type name stored in saved games. */
    public final String key;
    public final String displayName;
    public final boolean canMine;
    public final boolean canCombat;
    public final boolean canBuild;
    public final float accentR;
    public final float accentG;
    public final float accentB;
    public final Model model;
    private final ShipInventory.ItemSpec item;

    DroneType(ShipInventory.ItemSpec item, Set<Ability> abilities, Look look) {
        this.item = item;
        this.key = item.id.substring(ID_PREFIX.length());
        this.displayName = item.name;
        this.canMine = abilities.contains(Ability.MINE);
        this.canCombat = abilities.contains(Ability.COMBAT);
        this.canBuild = abilities.contains(Ability.BUILD);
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
