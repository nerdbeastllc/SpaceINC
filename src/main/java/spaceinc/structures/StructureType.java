package spaceinc.structures;

import spaceinc.config.GateParts;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Player-built static structures from the [B] Build Menu: placed in space, or (outposts) built on a
 * surveyed planet or moon. A settlement is founded,
 * not built: Holdout colonists bring it. A jump gate is built on a well, and its far end appears
 * at the other well once it is finished.
 */
public enum StructureType {
    PLAYER_STATION("PLAYER BASE STATION", 3.6f, "FREE REFINING, AIR & FUEL, TOW POINT",
        entries("SUB_STRUCTURAL_BEAM", 80, "SUB_HULL_PLATE", 80, "SUB_DECK_PLATING", 60,
            "SUB_WIRE_HARNESS", 40, "SUB_LIFE_SUPPORT", 24, "SUB_COMPUTER_CORE", 16, "SUB_POWER_CONDUIT", 24,
            "SUB_ARMORED_WINDOW", 16)),
    STORAGE_DEPOT("ORBITAL STORAGE DEPOT", 2.8f, "BULK CARGO & ORE STORAGE",
        entries("SUB_STRUCTURAL_BEAM", 60, "SUB_HULL_PLATE", 60, "SUB_DECK_PLATING", 40,
            "SUB_WIRE_HARNESS", 20)),
    ORBITAL_FACTORY("ORBITAL FACTORY", 3.2f, "AUTOMATED SUB-COMPONENT FABRICATION",
        entries("SUB_STRUCTURAL_BEAM", 64, "SUB_HULL_PLATE", 56, "SUB_AUTOMATION_EQUIP", 32,
            "SUB_COMPUTER_CORE", 24, "SUB_POWER_CONDUIT", 36, "SUB_THERMAL_RADIATOR", 28)),
    WEAPON_BATTERY("ORBITAL WEAPON BATTERY", 2.4f, "STATIC PERIMETER DEFENSE TURRET",
        entries("SUB_STRUCTURAL_BEAM", 48, "SUB_HULL_PLATE", 48, "SUB_CAPACITOR_ARRAY", 36,
            "SUB_SENSOR_MATRIX", 24, "SUB_POWER_CONDUIT", 32, "SUB_THERMAL_RADIATOR", 20)),
    SHIELD_ARRAY("AREA SHIELD GENERATOR", 2.6f, "PROJECTS PROTECTIVE BUBBLE FIELD",
        entries("SUB_STRUCTURAL_BEAM", 48, "SUB_HULL_PLATE", 40, "SUB_SHIELD_COIL", 48,
            "SUB_CAPACITOR_ARRAY", 40, "SUB_POWER_CONDUIT", 36, "SUB_THERMAL_RADIATOR", 24)),
    SURFACE_MINE("SURFACE MINE", 2.0f, "MINES A SURVEYED PLANET OR MOON'S ORES",
        entries("SUB_STRUCTURAL_BEAM", 40, "SUB_HULL_PLATE", 24, "SUB_AUTOMATION_EQUIP", 16,
            "SUB_POWER_CONDUIT", 16, "SUB_THERMAL_RADIATOR", 12)),
    GAS_HARVESTER("GAS HARVESTER", 2.2f, "SKIMS GOODS FROM A SURVEYED GAS OR ICE GIANT",
        entries("SUB_STRUCTURAL_BEAM", 36, "SUB_HULL_PLATE", 32, "SUB_AUTOMATION_EQUIP", 12,
            "SUB_POWER_CONDUIT", 20, "SUB_THERMAL_RADIATOR", 16)),
    SETTLEMENT("SETTLEMENT", 2.6f, "HOLDOUT COLONISTS ON A SECURED FRONTIER WORLD", Map.of()),
    JUMP_GATE("JUMP GATE", 5.0f, "LINKS TWO WELLS FOR GOOD · TARGET A WELL · RANK 5", GateParts.read());

    public final String displayName;
    public final float radius;
    public final String description;
    public final Map<String, Integer> cost;

    StructureType(String displayName, float radius, String description, Map<String, Integer> cost) {
        this.displayName = displayName;
        this.radius = radius;
        this.description = description;
        this.cost = cost;
    }

    /** True for an outpost: built on a planet or moon rather than placed in space. */
    public boolean onSurface() {
        return this == SURFACE_MINE || this == GAS_HARVESTER || this == SETTLEMENT;
    }

    /** True for a surface mine or gas harvester: an outpost that produces from its body. */
    public boolean isOutpost() {
        return this == SURFACE_MINE || this == GAS_HARVESTER;
    }

    /** True for a jump gate: built on a well, not placed with the cursor. */
    public boolean isGate() {
        return this == JUMP_GATE;
    }

    private static Map<String, Integer> entries(Object... kv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], (Integer) kv[i + 1]);
        }
        return java.util.Collections.unmodifiableMap(m);
    }
}
