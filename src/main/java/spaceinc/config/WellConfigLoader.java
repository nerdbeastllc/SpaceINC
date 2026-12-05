package spaceinc.config;

import spaceinc.world.GalaxyMap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads config/wells.yaml, and rejects mistakes at startup. */
final class WellConfigLoader {
    private WellConfigLoader() {}

    static WellRules load(String resource) {
        return read(YamlSection.fromResource(resource).block("wells"));
    }

    /** The gate's parts, unchecked. */
    static Map<String, Integer> parts(String resource) {
        return parts(YamlSection.fromResource(resource).block("wells").block("gate"));
    }

    static WellRules read(YamlSection def) {
        WellRules.Gate gate = gate(def.block("gate"));
        for (String item : gate.parts().keySet()) {
            if (!ItemCatalog.get().items.containsKey(item)) {
                throw def.block("gate").block("parts").error(item, "is not an item in config/items.yaml");
            }
        }
        return new WellRules(gate, glass(def.block("glass")), wells(def));
    }

    private static Map<String, Integer> parts(YamlSection gate) {
        YamlSection parts = gate.block("parts");
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String item : parts.keys()) result.put(item, parts.wholeNumber(item, 1));
        if (result.isEmpty()) throw gate.error("parts", "must list at least one part");
        return java.util.Collections.unmodifiableMap(result);
    }

    private static WellRules.Gate gate(YamlSection def) {
        YamlSection living = def.block("living");
        WellRules.Living cost = new WellRules.Living(standing(living), living.wholeNumber("harm", 0));
        return new WellRules.Gate(def.wholeNumber("rank", 1), def.wholeNumber("fee", 0), parts(def),
            def.wholeNumber("coreGates", 0), cost);
    }

    private static Map<String, Double> standing(YamlSection def) {
        YamlSection standing = def.block("standing");
        Map<String, Double> result = new LinkedHashMap<>();
        for (String faction : standing.keys()) {
            if (!ReputationRules.get().factions().containsKey(faction)) throw standing.error(faction, "is not a faction in config/story.yaml");
            result.put(faction, standing.optionalNumber(faction, 0));
        }
        return Map.copyOf(result);
    }

    private static WellRules.Glass glass(YamlSection def) {
        YamlSection units = def.block("units");
        Map<WellRules.Kind, Integer> byKind = new EnumMap<>(WellRules.Kind.class);
        for (WellRules.Kind kind : WellRules.Kind.values()) byKind.put(kind, units.wholeNumber(kind.name(), 1));
        int purity = def.wholeNumber("purity", 1);
        if (purity > 100) throw def.error("purity", "must be no more than 100");
        return new WellRules.Glass(Map.copyOf(byKind), def.positiveNumber("regrowSeconds"), purity, def.positiveNumber("offset"));
    }

    private static List<WellRules.Well> wells(YamlSection def) {
        Set<String> systems = new HashSet<>();
        new GalaxyMap().systems.forEach(n -> systems.add(n.id));
        Set<String> seen = new HashSet<>();
        List<WellRules.Well> wells = new ArrayList<>();
        for (YamlSection w : def.blocks("list")) {
            String system = w.text("system");
            if (!systems.contains(system)) throw w.error("system", "names " + system + ", which is not a system");
            if (!seen.add(system)) throw w.error("system", "has a second well in " + system);
            wells.add(new WellRules.Well(system, kind(w), w.optionalNumber("angle", 0), w.positiveNumber("distance")));
        }
        if (wells.stream().filter(w -> w.kind() == WellRules.Kind.CORE).count() > 1) {
            throw def.error("list", "has more than one CORE well; the core counts as one");
        }
        return List.copyOf(wells);
    }

    private static WellRules.Kind kind(YamlSection w) {
        String name = w.text("kind");
        try {
            return WellRules.Kind.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw w.error("kind", "is " + name + ", which is not CORE, EMPTY or LIVING");
        }
    }
}
