package spaceinc.config;

import spaceinc.story.StandingBand;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads the "reputation" block of config/story.yaml. */
final class ReputationConfigLoader {
    private ReputationConfigLoader() {}

    static ReputationRules read(YamlSection def) {
        Map<String, ReputationRules.Faction> factions = new LinkedHashMap<>();
        def.namedBlocks("factions").forEach((key, f) -> factions.put(key, faction(key, f)));
        if (factions.isEmpty()) throw def.error("factions", "must list at least one faction");
        List<ReputationRules.Change> changes = new ArrayList<>();
        for (YamlSection change : def.blocks("changes")) changes.add(change(change, factions.keySet()));
        return new ReputationRules(floors(def), def.positiveNumber("driftPerHour"),
            java.util.Collections.unmodifiableMap(factions), List.copyOf(changes), effects(def.block("effects"), factions.keySet()));
    }

    private static Map<StandingBand, Double> floors(YamlSection def) {
        Map<StandingBand, Double> floors = bands(def, "bands");
        double last = ReputationRules.LOWEST;
        for (StandingBand band : StandingBand.values()) {
            if (band == StandingBand.HOSTILE) continue;
            Double floor = floors.get(band);
            if (floor == null || floor <= last) throw def.error("bands", "must give rising floors for " + band + " and up");
            last = floor;
        }
        return floors;
    }

    private static ReputationRules.Faction faction(String key, YamlSection def) {
        double start = def.optionalNumber("start", 0.0);
        if (start < ReputationRules.LOWEST || start > ReputationRules.HIGHEST) throw def.error("start", "must be from -100 to 100");
        return new ReputationRules.Faction(key, def.text("name"), def.text("about"), def.flag("met"), def.flag("fixed"), start);
    }

    private static ReputationRules.Change change(YamlSection def, Set<String> factions) {
        Map<String, Double> standing = StoryConfigLoader.numbers(def, "standing");
        for (String faction : standing.keySet()) {
            if (!factions.contains(faction)) throw def.error("standing", "has " + faction + ", which is not a faction");
        }
        String subject = def.has("subject") ? def.text("subject") : null;
        return new ReputationRules.Change(StoryConfigLoader.event(def, "event", def.text("event")), subject, standing);
    }

    private static ReputationRules.Effects effects(YamlSection def, Set<String> factions) {
        Map<String, ReputationRules.LeaveAlone> leaves = new LinkedHashMap<>();
        def.namedBlocks("leavesAlone").forEach((key, l) -> {
            if (!factions.contains(key)) throw def.error("leavesAlone", "has " + key + ", which is not a faction");
            double chance = l.optionalNumber("chance", 1.0);
            if (chance < 0.0 || chance > 1.0) throw l.error("chance", "must be from 0 to 1");
            leaves.put(key, new ReputationRules.LeaveAlone(band(l, "from", l.text("from")), chance));
        });
        return new ReputationRules.Effects(def.positiveNumber("corePriceShare"), bands(def, "patrolFaster"),
            bands(def, "tributeShare"), java.util.Collections.unmodifiableMap(leaves));
    }

    /** Numbers by band, such as { FRIENDLY: 0.8, ALLIED: 0.6 }. */
    private static Map<StandingBand, Double> bands(YamlSection def, String key) {
        Map<StandingBand, Double> result = new EnumMap<>(StandingBand.class);
        StoryConfigLoader.numbers(def, key).forEach((name, value) -> result.put(band(def, key, name), value));
        return java.util.Collections.unmodifiableMap(result);
    }

    private static StandingBand band(YamlSection def, String key, String name) {
        try {
            return StandingBand.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw def.error(key, "has " + name + ", which is not one of " + java.util.Arrays.toString(StandingBand.values()));
        }
    }
}
