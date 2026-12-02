package spaceinc.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the "factions" of the "hostiles" block. A config with only a "faction" name has one
 * faction flying every hull in every tier.
 */
final class FactionConfigLoader {
    private FactionConfigLoader() {}

    static Map<String, HostileRules.Faction> read(YamlSection def, Map<String, HostileRules.HullSpec> hulls) {
        if (!def.has("factions")) {
            return Map.of("HOSTILES", HostileRules.onlyFaction(def.text("faction"), hulls.keySet()));
        }
        Map<String, HostileRules.Faction> factions = new LinkedHashMap<>();
        for (Map.Entry<String, YamlSection> entry : def.namedBlocks("factions").entrySet()) {
            factions.put(entry.getKey(), readFaction(entry.getKey(), entry.getValue(), hulls));
        }
        if (factions.isEmpty()) throw def.error("factions", "must list at least one faction");
        return java.util.Collections.unmodifiableMap(factions);
    }

    private static HostileRules.Faction readFaction(String key, YamlSection def, Map<String, HostileRules.HullSpec> hulls) {
        float[] range = def.numbers("tiers", 2);
        HostileRules.TierRange tiers = new HostileRules.TierRange(Math.round(range[0]), Math.round(range[1]));
        if (tiers.min() < 1 || tiers.max() > HostileConfigLoader.TIERS || tiers.max() < tiers.min()) {
            throw def.error("tiers", "must be [lowest, highest] within 1 to " + HostileConfigLoader.TIERS);
        }
        List<String> flown = def.texts("hulls");
        for (String hull : flown) {
            if (!hulls.containsKey(hull)) throw def.error("hulls", "has " + hull + ", which is not a hostile hull");
        }
        if (flown.stream().noneMatch(h -> hulls.get(h).role().isBought())) {
            throw def.error("hulls", "must list at least one hull an encounter can buy");
        }
        String prefix = def.has("prefix") ? def.text("prefix") : "";
        return new HostileRules.Faction(key, def.text("name"), prefix, tiers, def.numbers("tint", 3),
            List.copyOf(flown), def.flag("tribute"));
    }
}
