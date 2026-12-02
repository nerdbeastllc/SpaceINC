package spaceinc.config;

import spaceinc.combat.weapons.DamageType;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the "combat" block of config/items.yaml and rejects mistakes at startup.
 */
final class CombatConfigLoader {
    private CombatConfigLoader() {}

    static CombatRules read(YamlSection def) {
        List<String> labels = def.texts("tierLabels");
        if (labels.isEmpty()) throw def.error("tierLabels", "must name at least one tier");
        return new CombatRules(def.positiveNumber("shieldRegenDelay"), def.positiveNumber("repairCreditsPerHp"),
            readDamage(def.block("damage")), List.copyOf(labels), readTiers(def.block("systemTiers"), labels.size()),
            readEngagement(def));
    }

    private static CombatRules.Engagement readEngagement(YamlSection def) {
        CombatRules.Engagement fallback = CombatRules.Engagement.DEFAULT;
        double accuracy = def.optionalNumber("accuracy", fallback.accuracy());
        if (accuracy <= 0.0 || accuracy > 1.0) throw def.error("accuracy", "must be above 0 and at most 1");
        return new CombatRules.Engagement(positive(def, "lockSeconds", fallback.lockSeconds()), accuracy,
            positive(def, "wreckMinutes", fallback.wreckMinutes()));
    }

    private static double positive(YamlSection def, String key, double fallback) {
        double value = def.optionalNumber(key, fallback);
        if (value <= 0.0) throw def.error(key, "must be a number above 0");
        return value;
    }

    private static Map<DamageType, CombatRules.Multipliers> readDamage(YamlSection def) {
        Map<DamageType, CombatRules.Multipliers> damage = new EnumMap<>(DamageType.class);
        for (DamageType type : DamageType.values()) {
            float[] pair = def.numbers(type.name(), 2);
            if (pair[0] <= 0f || pair[1] <= 0f) throw def.error(type.name(), "must list two numbers above 0");
            damage.put(type, new CombatRules.Multipliers(pair[0], pair[1]));
        }
        return Map.copyOf(damage);
    }

    private static Map<String, Integer> readTiers(YamlSection def, int tierCount) {
        Map<String, Integer> tiers = new LinkedHashMap<>();
        for (String systemId : def.keys()) {
            int tier = def.wholeNumber(systemId, 1);
            if (tier > tierCount) throw def.error(systemId, "must be at most " + tierCount + ", the number of tierLabels");
            tiers.put(systemId, tier);
        }
        return Map.copyOf(tiers);
    }
}
