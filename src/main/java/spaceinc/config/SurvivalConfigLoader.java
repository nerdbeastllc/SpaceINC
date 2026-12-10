package spaceinc.config;

import spaceinc.ship.ShipTanks;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "survival" block of config/items.yaml and rejects mistakes at startup.
 */
final class SurvivalConfigLoader {
    private SurvivalConfigLoader() {}

    /** @param items every item the config defines */
    static SurvivalRules read(YamlSection def, Set<String> items) {
        Map<ShipTanks.Tank, String> fuelItems = new EnumMap<>(ShipTanks.Tank.class);
        YamlSection fuel = def.block("fuel");
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) {
            String item = fuel.text(tank.name());
            if (!items.contains(item)) throw fuel.error(tank.name(), "names unknown item " + item);
            fuelItems.put(tank, item);
        }
        return new SurvivalRules(fuelItems, readBurn(def), readWarnings(def),
            (float) def.positiveNumber("gateRange"), readRescue(def.block("rescue")), readWarp(def.block("warp")),
            (int) def.optionalNumber("confirmJumpTier", Integer.MAX_VALUE), readNewcomer(def));
    }

    /** Left out, nobody counts as a newcomer. */
    private static SurvivalRules.Newcomer readNewcomer(YamlSection def) {
        if (!def.has("newcomer")) return SurvivalRules.Newcomer.NONE;
        YamlSection n = def.block("newcomer");
        return new SurvivalRules.Newcomer(n.wholeNumber("belowRank", 1), n.wholeNumber("towMaxCredits", 0),
            n.positiveNumber("repairCreditsPerHp"));
    }

    private static SurvivalRules.Warp readWarp(YamlSection def) {
        return new SurvivalRules.Warp((float) def.positiveNumber("speed"),
            (float) def.positiveNumber("acceleration"), def.positiveNumber("xenonTankSeconds"));
    }

    private static SurvivalRules.Warnings readWarnings(YamlSection def) {
        return new SurvivalRules.Warnings(def.wholeNumber("lowOxygenUnits", 0),
            def.wholeNumber("criticalOxygenUnits", 0), def.wholeNumber("lowHydrogenUnits", 0),
            (int) def.optionalNumber("lowXenonUnits", 0), def.optionalNumber("lowHullShare", 0.0));
    }

    private static SurvivalRules.Burn readBurn(YamlSection def) {
        return new SurvivalRules.Burn(
            def.positiveNumber("oxygenTankSeconds"),
            def.positiveNumber("hydrogenTankSeconds"),
            def.positiveNumber("afterburnerRate"));
    }

    private static SurvivalRules.Rescue readRescue(YamlSection def) {
        double share = def.optionalNumber("creditsShare", 0.0);
        if (share < 0.0 || share > 1.0) throw def.error("creditsShare", "must be from 0 to 1");
        return new SurvivalRules.Rescue(share, Set.copyOf(def.texts("forfeits")));
    }
}
