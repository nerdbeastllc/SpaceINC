package spaceinc.config;

import spaceinc.items.ElementRarity;
import spaceinc.ship.ShipTanks;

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
            readRefining(economy.block("refinery")),
            readSupplyPacks(economy));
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
        double playerEfficiency = def.has("playerEfficiency") ? share(def, "playerEfficiency") : EconomyRules.STATION_EFFICIENCY;
        int playerMax = def.has("playerMaxRefineries") ? def.wholeNumber("playerMaxRefineries", 0) : npcMax;
        return new EconomyRules.Refining(npcMax, def.wholeNumber("feePerOre", 0), yieldShare, playerMax, playerEfficiency);
    }

    /** Units a player station sells in one pack, for each tank; none when the block is missing. */
    private static Map<ShipTanks.Tank, Integer> readSupplyPacks(YamlSection economy) {
        Map<ShipTanks.Tank, Integer> packs = new EnumMap<>(ShipTanks.Tank.class);
        if (!economy.has("playerStation")) return packs;
        YamlSection def = economy.block("playerStation").block("supplyPacks");
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) packs.put(tank, def.wholeNumber(tank.name(), 1));
        return packs;
    }

    /** A part of a whole: above 0 and at most 1. */
    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be at most 1");
        return value;
    }
}
