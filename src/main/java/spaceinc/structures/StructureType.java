package spaceinc.structures;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Player-built static orbital structures placeable via the [B] Build Menu.
 */
public enum StructureType {
    PLAYER_STATION("PLAYER BASE STATION", 3.6f, "HUB WITH HANGAR & DOCKING",
        entries("SUB_STRUCTURAL_BEAM", 80, "SUB_HULL_PLATE", 80, "SUB_DECK_PLATING", 60,
            "SUB_WIRE_HARNESS", 40, "SUB_LIFE_SUPPORT", 24, "SUB_COMPUTER_CORE", 16, "SUB_POWER_CONDUIT", 24)),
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
            "SUB_CAPACITOR_ARRAY", 40, "SUB_POWER_CONDUIT", 36, "SUB_THERMAL_RADIATOR", 24));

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

    private static Map<String, Integer> entries(Object... kv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], (Integer) kv[i + 1]);
        }
        return java.util.Collections.unmodifiableMap(m);
    }
}
