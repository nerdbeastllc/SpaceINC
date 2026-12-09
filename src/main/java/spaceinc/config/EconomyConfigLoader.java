package spaceinc.config;

import spaceinc.items.ElementRarity;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reads the "economy" block of config/items.yaml and rejects mistakes at startup.
 */
final class EconomyConfigLoader {
    private EconomyConfigLoader() {}

    static EconomyRules read(YamlSection economy) {
        return new EconomyRules(
            economy.wholeNumber("startingCredits", 0),
            readDemand(economy.block("demand")),
            readRefining(economy.block("refinery")));
    }

    private static EconomyRules.Demand readDemand(YamlSection def) {
        return new EconomyRules.Demand(
            share(def, "floor"),
            def.positiveNumber("depthCredits"),
            def.positiveNumber("recoveryMinutes") * 60.0);
    }

    private static EconomyRules.Refining readRefining(YamlSection def) {
        YamlSection yields = def.block("rarityYield");
        Map<ElementRarity, Double> yieldShare = new EnumMap<>(ElementRarity.class);
        for (ElementRarity rarity : ElementRarity.values()) {
            yieldShare.put(rarity, share(yields, rarity.name()));
        }
        int npcMax = def.wholeNumber("maxRefineries", 0);
        return new EconomyRules.Refining(npcMax, def.wholeNumber("feePerOre", 0), yieldShare,
            def.wholeNumber("playerMaxRefineries", npcMax));
    }

    /** A part of a whole: above 0 and at most 1. */
    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be at most 1");
        return value;
    }
}
