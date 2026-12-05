package spaceinc.config;

import spaceinc.world.GalaxyMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads config/choir.yaml, and rejects mistakes at startup. */
final class ChoirConfigLoader {
    private ChoirConfigLoader() {}

    static ChoirRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("choir"));
    }

    static ChoirRules read(YamlSection def) {
        String resin = def.text("resin");
        if (!ItemCatalog.get().items.containsKey(resin)) throw def.error("resin", "is not an item in config/items.yaml");
        return new ChoirRules(resin, def.positiveNumber("singEverySeconds"),
            drifters(def.block("drifters")), leviathans(def.block("leviathans")));
    }

    private static ChoirRules.Drifters drifters(YamlSection def) {
        ChoirRules.Motion motion = new ChoirRules.Motion(def.positiveNumber("grazeSpeed"), def.positiveNumber("scatterSpeed"),
            def.positiveNumber("scatterSeconds"), def.positiveNumber("fleeSpeed"), def.positiveNumber("fleeSeconds"),
            def.positiveNumber("fledHours"));
        return new ChoirRules.Drifters(herding(def), motion, body(def), harvest(def), cost(def.block("kill")));
    }

    private static ChoirRules.Herding herding(YamlSection def) {
        float[] size = def.numbers("herdSize", 2);
        if (size[0] < 1 || size[1] < size[0]) throw def.error("herdSize", "must be [fewest, most] with 1 <= fewest <= most");
        YamlSection chances = def.block("herdChance");
        Map<Integer, Double> byTier = new HashMap<>();
        for (String tier : chances.keys()) byTier.put(Integer.parseInt(tier), share(chances, tier));
        return new ChoirRules.Herding(Map.copyOf(byTier), (int) size[0], (int) size[1],
            def.positiveNumber("beltRadius"), def.positiveNumber("spread"));
    }

    private static double share(YamlSection def, String key) {
        double value = def.optionalNumber(key, 0);
        if (value < 0 || value > 1) throw def.error(key, "must be between 0 and 1");
        return value;
    }

    private static ChoirRules.Leviathans leviathans(YamlSection def) {
        ChoirRules.Cycle cycle = new ChoirRules.Cycle(def.positiveNumber("upSeconds"), def.positiveNumber("downSeconds"),
            def.positiveNumber("riseSeconds"), def.positiveNumber("orbit"), def.positiveNumber("turnSpeed"));
        YamlSection hurt = def.block("hurt");
        ChoirRules.Hurt hurting = new ChoirRules.Hurt(hurt.positiveNumber("damage"), cost(hurt),
            share(def, "diveBelow"), def.positiveNumber("diveHours"));
        return new ChoirRules.Leviathans(homes(def), cycle, body(def), harvest(def), hurting);
    }

    private static List<ChoirRules.Home> homes(YamlSection def) {
        GalaxyMap map = new GalaxyMap();
        List<ChoirRules.Home> homes = new ArrayList<>();
        for (YamlSection h : def.blocks("planets")) {
            String system = h.text("system");
            if (map.findById(system) == null) throw h.error("system", "names " + system + ", which is not a system");
            homes.add(new ChoirRules.Home(system, h.text("planet")));
        }
        return List.copyOf(homes);
    }

    private static ChoirRules.Body body(YamlSection def) {
        return new ChoirRules.Body(def.optionalNumber("shield", 0), def.positiveNumber("hull"),
            (float) def.positiveNumber("radius"), (float) def.positiveNumber("signature"));
    }

    private static ChoirRules.Harvest harvest(YamlSection def) {
        return new ChoirRules.Harvest(def.positiveNumber("near"), def.positiveNumber("shedSeconds"), def.wholeNumber("shedResin", 1));
    }

    private static ChoirRules.Cost cost(YamlSection def) {
        YamlSection standing = def.block("standing");
        Map<String, Double> byFaction = new LinkedHashMap<>();
        for (String faction : standing.keys()) {
            if (!ReputationRules.get().factions().containsKey(faction)) throw standing.error(faction, "is not a faction in config/story.yaml");
            byFaction.put(faction, standing.optionalNumber(faction, 0));
        }
        return new ChoirRules.Cost(def.wholeNumber("resin", 0), Map.copyOf(byFaction), def.wholeNumber("harm", 0));
    }
}
