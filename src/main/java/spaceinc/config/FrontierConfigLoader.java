package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.hostiles.Outpost;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "frontier" block of config/items.yaml and rejects mistakes at startup.
 */
final class FrontierConfigLoader {
    private FrontierConfigLoader() {}

    /** What the block's names are checked against. */
    record Known(Set<String> hulls, Set<String> weapons, Set<String> items, Set<String> factions) {}

    static FrontierRules read(YamlSection def, Known known) {
        return new FrontierRules(readTactics(def.block("tactics"), known), readAmbush(def.block("ambush")),
            readTribute(def.block("tribute")), readOutpost(def.block("outpost"), known), readDrops(def.block("drops"), known));
    }

    private static FrontierRules.Tactics readTactics(YamlSection def, Known known) {
        String drone = def.text("droneHull");
        if (!known.hulls().contains(drone)) throw def.error("droneHull", "is " + drone + ", which is not a hostile hull");
        FrontierRules.Tactics tactics = new FrontierRules.Tactics(def.positiveNumber("scrambleKm"),
            share(def, "shieldRegen"), share(def, "regroupShield"), share(def, "rejoinShield"),
            share(def, "reinforceAt"), drone);
        if (tactics.rejoinShield() <= tactics.regroupShield()) throw def.error("rejoinShield", "must be above regroupShield");
        return tactics;
    }

    private static FrontierRules.Ambush readAmbush(YamlSection def) {
        float[] km = def.numbers("km", 2);
        if (km[0] <= 0f || km[1] < km[0]) throw def.error("km", "must be [nearest, furthest] above 0");
        return new FrontierRules.Ambush(km[0], km[1], chance(def, "arrivalChance"), tier(def, "fromTier"));
    }

    private static FrontierRules.Tribute readTribute(YamlSection def) {
        return new FrontierRules.Tribute(share(def, "share"), def.wholeNumber("least", 0),
            def.positiveNumber("answerSeconds"), def.positiveNumber("quietMinutes"));
    }

    private static FrontierRules.Outpost readOutpost(YamlSection def, Known known) {
        List<String> guns = def.texts("guns");
        for (String gun : guns) {
            if (!known.weapons().contains(gun)) throw def.error("guns", "has " + gun + ", which is not a weapon mod");
        }
        float[] respawn = def.numbers("respawnHours", 2);
        if (respawn[0] <= 0f || respawn[1] < respawn[0]) throw def.error("respawnHours", "must be [least, most] above 0");
        Hitpoints.Capacity capacity = new Hitpoints.Capacity(def.wholeNumber("shield", 0), def.wholeNumber("hull", 1));
        FrontierRules.OutpostLoot loot = new FrontierRules.OutpostLoot(def.wholeNumber("bounty", 0), def.wholeNumber("salvage", 0));
        return new FrontierRules.Outpost(tier(def, "fromTier"), capacity, List.copyOf(guns), share(def, "accuracy"),
            def.positiveNumber("distanceKm"), def.positiveNumber("guardKm"), loot, def.positiveNumber("quietHours"),
            List.of((double) respawn[0], (double) respawn[1]), owners(def, known));
    }

    /** The optional "owners" block: system id to the hostile faction that holds its outpost. */
    private static Map<String, String> owners(YamlSection def, Known known) {
        if (!def.has("owners")) return Map.of();
        YamlSection owners = def.block("owners");
        Map<String, String> result = new LinkedHashMap<>();
        for (String systemId : owners.keys()) {
            String faction = owners.text(systemId);
            if (!known.factions().contains(faction)) throw owners.error(systemId, "is " + faction + ", which is not a hostile faction");
            result.put(systemId, faction);
        }
        return Map.copyOf(result);
    }

    private static FrontierRules.Drops readDrops(YamlSection def, Known known) {
        List<String> blueprints = def.texts("blueprints");
        for (String bp : blueprints) {
            if (!known.items().contains(bp)) throw def.error("blueprints", "has " + bp + ", which is not an item");
        }
        return new FrontierRules.Drops(chances(def, "modChance"), chances(def, "blueprintChance"), List.copyOf(blueprints));
    }

    private static List<Double> chances(YamlSection def, String key) {
        List<Double> chances = new ArrayList<>();
        for (float chance : def.numbers(key, HostileConfigLoader.TIERS)) {
            if (chance < 0f || chance > 1f) throw def.error(key, "must list " + HostileConfigLoader.TIERS + " chances from 0 to 1");
            chances.add((double) chance);
        }
        return List.copyOf(chances);
    }

    private static int tier(YamlSection def, String key) {
        int tier = def.wholeNumber(key, 1);
        if (tier > HostileConfigLoader.TIERS + 1) throw def.error(key, "must be at most " + (HostileConfigLoader.TIERS + 1));
        return tier;
    }

    private static double chance(YamlSection def, String key) {
        double value = def.optionalNumber(key, 0.0);
        if (value < 0.0 || value > 1.0) throw def.error(key, "must be from 0 to 1");
        return value;
    }

    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be above 0 and at most 1");
        return value;
    }
}
