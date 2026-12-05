package spaceinc.config;

import spaceinc.items.MineralRegistry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Reads config/bodies.yaml, and rejects mistakes at startup. */
final class BodyConfigLoader {
    static final List<String> OUTPOSTS = List.of("SURFACE_MINE", "GAS_HARVESTER");

    private BodyConfigLoader() {}

    static BodyRules load(String resource) {
        YamlSection root = YamlSection.fromResource(resource);
        YamlSection survey = root.block("survey");
        return new BodyRules(
            new BodyRules.Survey(survey.positiveNumber("secondsFactor"), survey.wholeNumber("pay", 0),
                survey.wholeNumber("habitablePay", 0)),
            defaults(root.block("defaults")), profile(root.block("fallback")), bodies(root), outposts(root.block("outposts")));
    }

    private static Map<String, BodyRules.Profile> defaults(YamlSection def) {
        Map<String, BodyRules.Profile> result = new LinkedHashMap<>();
        for (String category : def.keys()) result.put(category, profile(def.block(category)));
        return Map.copyOf(result);
    }

    static BodyRules.Profile profile(YamlSection def) {
        return new BodyRules.Profile(def.text("description"), habitability(def));
    }

    private static BodyRules.Habitability habitability(YamlSection def) {
        String name = def.text("habitability");
        try {
            return BodyRules.Habitability.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw def.error("habitability", "is " + name + ", which is not UNINHABITABLE, MARGINAL or HABITABLE");
        }
    }

    private static List<BodyRules.Body> bodies(YamlSection root) {
        List<BodyRules.Body> bodies = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (YamlSection def : root.blocks("bodies")) {
            String key = def.text("system") + "/" + def.text("body");
            if (!seen.add(key)) throw def.error("body", "is listed twice in " + def.text("system"));
            bodies.add(new BodyRules.Body(def.text("system"), def.text("body"), profile(def), deposit(def)));
        }
        return List.copyOf(bodies);
    }

    private static BodyRules.Deposit deposit(YamlSection def) {
        if (!def.has("deposit")) return null;
        YamlSection d = def.block("deposit");
        String ore = d.text("ore");
        if (MineralRegistry.findOre(ore) == null) throw d.error("ore", "is " + ore + ", which is not an ore");
        int percent = d.wholeNumber("percent", 1);
        int purity = d.wholeNumber("purity", 1);
        if (percent > 100 || purity > 100) throw d.error("purity", "and percent must be at most 100");
        return new BodyRules.Deposit(ore, percent, purity);
    }

    private static Map<String, BodyRules.Outpost> outposts(YamlSection def) {
        Map<String, BodyRules.Outpost> result = new LinkedHashMap<>();
        for (String type : OUTPOSTS) {
            YamlSection o = def.block(type);
            result.put(type, new BodyRules.Outpost(o.positiveNumber("perMinute"), o.wholeNumber("store", 1), goods(o)));
        }
        return Map.copyOf(result);
    }

    private static Map<String, String> goods(YamlSection def) {
        if (!def.has("goods")) return Map.of();
        YamlSection by = def.block("goods");
        Map<String, String> goods = new LinkedHashMap<>();
        for (String category : by.keys()) {
            String item = by.text(category);
            if (!ItemCatalog.get().items.containsKey(item)) throw by.error(category, "is " + item + ", which is not an item");
            goods.put(category.toUpperCase(Locale.ROOT), item);
        }
        return Map.copyOf(goods);
    }
}
