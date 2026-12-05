package spaceinc.config;

import spaceinc.combat.Hitpoints;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads config/allies.yaml, and rejects mistakes at startup. */
final class AllyConfigLoader {
    private AllyConfigLoader() {}

    static AllyRules load(String resource) {
        YamlSection root = YamlSection.fromResource(resource);
        Map<String, AllyRules.Hull> hulls = hulls(root.block("hulls"));
        AllyRules.Escorts escorts = escorts(root.block("escorts"), hulls);
        return new AllyRules(hulls, escorts, militia(root.block("militia"), hulls), convoys(root.block("convoys")));
    }

    private static Map<String, AllyRules.Hull> hulls(YamlSection def) {
        Map<String, AllyRules.Hull> hulls = new LinkedHashMap<>();
        for (String key : def.keys()) hulls.put(key, hull(key, def.block(key)));
        if (!hulls.containsKey(AllyRules.FREIGHTER)) throw def.error(AllyRules.FREIGHTER, "is missing");
        return Map.copyOf(hulls);
    }

    private static AllyRules.Hull hull(String key, YamlSection def) {
        if (!key.equals(AllyRules.FREIGHTER)) faction(def, key);
        Hitpoints.Capacity capacity = new Hitpoints.Capacity(def.optionalNumber("shield", 0.0), def.positiveNumber("hull"));
        return new AllyRules.Hull(key, def.text("name"), capacity, (float) def.positiveNumber("speed"), gun(def),
            def.numbers("tint", 3));
    }

    private static DroneCombatRules.Gun gun(YamlSection def) {
        if (!def.has("gun")) return null;
        String weapon = def.text("gun");
        if (!ItemCatalog.get().weapons.containsKey(weapon)) throw def.error("gun", "is " + weapon + ", which is not a weapon");
        return new DroneCombatRules.Gun(weapon, def.positiveNumber("accuracy"), def.positiveNumber("damageShare"));
    }

    /** A faction key, which must be a story faction. */
    private static String faction(YamlSection def, String key) {
        if (!ReputationRules.get().factions().containsKey(key)) throw def.error(key, "is not a faction in config/story.yaml");
        return key;
    }

    private static AllyRules.Escorts escorts(YamlSection def, Map<String, AllyRules.Hull> hulls) {
        YamlSection by = def.block("fees");
        Map<String, Integer> fees = new LinkedHashMap<>();
        for (String faction : by.keys()) {
            if (!hulls.containsKey(faction)) throw by.error(faction, "has no hull under hulls");
            fees.put(faction, by.wholeNumber(faction, 0));
        }
        return new AllyRules.Escorts(def.wholeNumber("ships", 1), def.positiveNumber("hours"), def.positiveNumber("alliedShare"),
            def.positiveNumber("guardRange"), def.positiveNumber("standing"), def.positiveNumber("lostStanding"), Map.copyOf(fees));
    }

    private static AllyRules.Militia militia(YamlSection def, Map<String, AllyRules.Hull> hulls) {
        String faction = def.text("faction");
        if (!hulls.containsKey(faction)) throw def.error("faction", "is " + faction + ", which has no hull under hulls");
        return new AllyRules.Militia(def.text("system"), def.text("station"), faction, def.wholeNumber("ships", 1),
            def.positiveNumber("seconds"), def.positiveNumber("alliedSeconds"));
    }

    private static AllyRules.Convoys convoys(YamlSection def) {
        float[] every = def.numbers("everyMinutes", 2);
        float[] ships = def.numbers("ships", 2);
        float[] after = def.numbers("raidAfter", 2);
        List<String> raid = def.texts("raid");
        for (String hull : raid) {
            if (!HostileRules.get().hulls().containsKey(hull)) throw def.error("raid", "names " + hull + ", which is not a hostile hull");
        }
        return new AllyRules.Convoys(new double[] {every[0], every[1]}, new int[] {(int) ships[0], (int) ships[1]},
            def.positiveNumber("raidChance"), new double[] {after[0], after[1]}, List.copyOf(raid),
            def.positiveNumber("startRange"), def.positiveNumber("savedStanding"));
    }
}
