package spaceinc;

/**
 * Extensible classification of player drones (mining, combat, builder).
 * Adding a new drone role later requires only adding an enum constant here.
 */
public enum DroneType {
    MINING(
        "DRONE_MINING", "MINING DRONE", "M-DRN",
        12.0, 4.0, true, false, false,
        1.00f, 0.76f, 0.24f
    ),
    COMBAT(
        "DRONE_COMBAT", "COMBAT DRONE", "C-DRN",
        14.0, 4.5, false, true, false,
        0.96f, 0.30f, 0.34f
    ),
    BUILDER(
        "DRONE_BUILDER", "BUILDER DRONE", "B-DRN",
        16.0, 5.5, false, false, true,
        0.28f, 0.88f, 0.56f
    );

    public final String itemId;
    public final String displayName;
    public final String shortCode;
    public final double unitMassKg;
    public final double unitVolumeM3;
    public final boolean canMine;
    public final boolean canCombat;
    public final boolean canBuild;
    public final float accentR;
    public final float accentG;
    public final float accentB;

    DroneType(String itemId, String displayName, String shortCode,
              double unitMassKg, double unitVolumeM3,
              boolean canMine, boolean canCombat, boolean canBuild,
              float accentR, float accentG, float accentB) {
        this.itemId = itemId;
        this.displayName = displayName;
        this.shortCode = shortCode;
        this.unitMassKg = unitMassKg;
        this.unitVolumeM3 = unitVolumeM3;
        this.canMine = canMine;
        this.canCombat = canCombat;
        this.canBuild = canBuild;
        this.accentR = accentR;
        this.accentG = accentG;
        this.accentB = accentB;
    }

    public ShipInventory.ItemSpec toItemSpec() {
        return new ShipInventory.ItemSpec(
            itemId, displayName, shortCode, "DRONE", true, unitMassKg, unitVolumeM3
        );
    }

    public static DroneType fromItemId(String id) {
        for (DroneType t : values()) {
            if (t.itemId.equals(id)) return t;
        }
        return null;
    }
}
