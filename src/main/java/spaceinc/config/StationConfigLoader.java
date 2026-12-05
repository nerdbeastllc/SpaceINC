package spaceinc.config;

import spaceinc.items.ShipInventory;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads config/stations.yaml, and rejects mistakes at startup. */
final class StationConfigLoader {
    private StationConfigLoader() {}

    static StationRules load(String resource) {
        YamlSection root = YamlSection.fromResource(resource);
        YamlSection leaning = root.block("leaning");
        Set<String> kinds = kinds();
        Map<String, StationRules.Station> stations = new LinkedHashMap<>();
        YamlSection all = root.block("stations");
        for (String id : all.keys()) stations.put(id, station(id, all.block(id), kinds));
        return new StationRules(new StationRules.Leaning(leaning.positiveNumber("wants"), leaning.positiveNumber("has")),
            java.util.Collections.unmodifiableMap(stations));
    }

    private static Set<String> kinds() {
        Set<String> kinds = new HashSet<>();
        for (ShipInventory.ItemSpec item : ItemCatalog.get().items.values()) kinds.add(item.kind);
        return kinds;
    }

    private static StationRules.Station station(String id, YamlSection def, Set<String> kinds) {
        String owner = def.text("owner");
        if (!ReputationRules.get().factions().containsKey(owner)) throw def.error("owner", "is " + owner + ", which is not a faction");
        StationRules.Place place = place(def);
        return new StationRules.Station(id, def.text("name"), owner, place == null ? null : def.text("system"), place,
            entries(def, "wants", kinds), entries(def, "has", kinds), sells(def), def.flag("sellsOnly"));
    }

    private static StationRules.Place place(YamlSection def) {
        if (!def.has("place")) return null;
        YamlSection p = def.block("place");
        return new StationRules.Place(p.wholeNumber("planet", 1), p.optionalNumber("angle", 0.0));
    }

    private static List<String> entries(YamlSection def, String key, Set<String> kinds) {
        if (!def.has(key)) return List.of();
        List<String> entries = def.texts(key);
        for (String e : entries) {
            if (!kinds.contains(e) && !ItemCatalog.get().items.containsKey(e)) {
                throw def.error(key, "lists " + e + ", which is neither an item nor a category");
            }
        }
        return List.copyOf(entries);
    }

    private static Map<String, Integer> sells(YamlSection def) {
        if (!def.has("sells")) return Map.of();
        YamlSection by = def.block("sells");
        Map<String, Integer> sells = new LinkedHashMap<>();
        for (String item : by.keys()) {
            if (!ItemCatalog.get().items.containsKey(item)) throw by.error(item, "is not an item");
            sells.put(item, by.wholeNumber(item, 1));
        }
        return java.util.Collections.unmodifiableMap(sells);
    }
}
