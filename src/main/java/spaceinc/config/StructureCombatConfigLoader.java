package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.structures.StructureType;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "structureCombat" block of config/items.yaml and rejects mistakes at startup.
 */
final class StructureCombatConfigLoader {
    /** The most weapon slots a battery may have, which is all its panel has room for. */
    static final int MAX_WEAPON_SLOTS = 6;

    private StructureCombatConfigLoader() {}

    /** @param itemIds the items there are, one of which is the repair kit */
    static StructureCombatRules read(YamlSection def, Set<String> itemIds) {
        return new StructureCombatRules(readCapacity(def), readBattery(def), readArray(def), readLosses(def),
            readRepairKit(def.block("repairKit"), itemIds));
    }

    private static Map<StructureType, Hitpoints.Capacity> readCapacity(YamlSection def) {
        Map<StructureType, Hitpoints.Capacity> capacity = new EnumMap<>(StructureType.class);
        YamlSection hulls = def.block("hulls");
        for (StructureType type : StructureType.values()) {
            float[] pair = hulls.numbers(type.name(), 2);
            if (pair[0] < 0f || pair[1] <= 0f) {
                throw hulls.error(type.name(), "must be [shield, hull] with no negative shield and some hull");
            }
            capacity.put(type, new Hitpoints.Capacity(pair[0], pair[1]));
        }
        return Map.copyOf(capacity);
    }

    private static StructureCombatRules.Battery readBattery(YamlSection def) {
        int slots = def.wholeNumber("weaponSlots", 1);
        if (slots > MAX_WEAPON_SLOTS) throw def.error("weaponSlots", "must be at most " + MAX_WEAPON_SLOTS);
        return new StructureCombatRules.Battery(slots, share(def, "accuracy"));
    }

    private static StructureCombatRules.ShieldArray readArray(YamlSection def) {
        return new StructureCombatRules.ShieldArray(def.positiveNumber("shieldRegen"), def.positiveNumber("shieldRadius"));
    }

    private static StructureCombatRules.Losses readLosses(YamlSection def) {
        return new StructureCombatRules.Losses(share(def, "repairShare"), share(def, "stolenShare"));
    }

    private static StructureCombatRules.RepairKit readRepairKit(YamlSection def, Set<String> itemIds) {
        String item = def.text("item").toUpperCase(Locale.ROOT);
        if (!itemIds.contains(item)) throw def.error("item", "is " + item + ", which is not an item");
        return new StructureCombatRules.RepairKit(item, def.positiveNumber("hull"), def.positiveNumber("seconds"));
    }

    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be above 0 and at most 1");
        return value;
    }
}
