package spaceinc.config;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads config/settlements.yaml, and rejects mistakes at startup. */
final class SettlementConfigLoader {
    private SettlementConfigLoader() {}

    static SettlementRules load(String resource) {
        YamlSection root = YamlSection.fromResource(resource);
        String faction = root.text("faction");
        if (!ReputationRules.get().factions().containsKey(faction)) throw root.error("faction", "is not a faction in config/story.yaml");
        List<String> names = root.texts("names");
        if (names.isEmpty()) throw root.error("names", "must list at least one name");
        return new SettlementRules(faction, root.wholeNumber("foundRank", 1), habitability(root), excluded(root),
            List.copyOf(names), found(root.block("found")), colony(root.block("colony")), mood(root.block("mood")),
            levels(root.block("levels")), root.positiveNumber("habitableShare"));
    }

    private static Set<BodyRules.Habitability> habitability(YamlSection root) {
        Set<BodyRules.Habitability> all = EnumSet.noneOf(BodyRules.Habitability.class);
        for (String name : root.texts("habitability")) {
            try {
                all.add(BodyRules.Habitability.valueOf(name));
            } catch (IllegalArgumentException e) {
                throw root.error("habitability", "names " + name + ", which is not a habitability");
            }
        }
        return Set.copyOf(all);
    }

    private static Set<String> excluded(YamlSection root) {
        Set<String> keys = new HashSet<>();
        for (YamlSection body : root.blocks("excluded")) keys.add(SettlementRules.key(body.text("system"), body.text("body")));
        return Set.copyOf(keys);
    }

    private static SettlementRules.Found found(YamlSection def) {
        return new SettlementRules.Found(def.wholeNumber("credits", 0), goods(def, "goods"), def.positiveNumber("waitSeconds"),
            def.wholeNumber("ships", 1), def.positiveNumber("startKm"), def.positiveNumber("lostStanding"));
    }

    private static SettlementRules.Colony colony(YamlSection def) {
        return new SettlementRules.Colony(def.wholeNumber("rank", 1), def.wholeNumber("credits", 0), goods(def, "goods"),
            def.positiveNumber("mood"), def.positiveNumber("minutes"));
    }

    private static SettlementRules.Mood mood(YamlSection def) {
        return new SettlementRules.Mood(def.positiveNumber("start"), def.positiveNumber("militia"), def.positiveNumber("complain"),
            def.positiveNumber("needMet"), def.positiveNumber("needMissed"), def.positiveNumber("raid"),
            def.positiveNumber("defended"), def.positiveNumber("hit"), def.positiveNumber("knockedOut"),
            def.positiveNumber("good"), def.positiveNumber("standingPerHour"), def.positiveNumber("leftStanding"));
    }

    private static Map<SettlementRules.Level, SettlementRules.LevelRules> levels(YamlSection def) {
        Map<SettlementRules.Level, SettlementRules.LevelRules> levels = new EnumMap<>(SettlementRules.Level.class);
        for (SettlementRules.Level level : SettlementRules.Level.values()) levels.put(level, level(def.block(level.name())));
        return Map.copyOf(levels);
    }

    private static SettlementRules.LevelRules level(YamlSection def) {
        List<SettlementRules.Need> needs = new ArrayList<>();
        for (YamlSection need : def.blocks("needs")) {
            needs.add(new SettlementRules.Need(item(need, "item"), need.wholeNumber("count", 1), need.positiveNumber("everyHours")));
        }
        Map<String, Integer> goods = goods(def, "goods");
        if (goods.isEmpty()) throw def.error("goods", "must list what it makes");
        return new SettlementRules.LevelRules(def.positiveNumber("perMinute"), def.wholeNumber("store", 1),
            def.wholeNumber("militia", 0), def.wholeNumber("income", 0), goods, List.copyOf(needs));
    }

    /** Items and counts, every one a known item. */
    private static Map<String, Integer> goods(YamlSection def, String key) {
        YamlSection by = def.block(key);
        Map<String, Integer> goods = new LinkedHashMap<>();
        for (String item : by.keys()) {
            if (!ItemCatalog.get().items.containsKey(item)) throw by.error(item, "is not an item in config/items.yaml");
            goods.put(item, by.wholeNumber(item, 1));
        }
        return goods;
    }

    private static String item(YamlSection def, String key) {
        String item = def.text(key);
        if (!ItemCatalog.get().items.containsKey(item)) throw def.error(key, "is " + item + ", which is not an item in config/items.yaml");
        return item;
    }
}
