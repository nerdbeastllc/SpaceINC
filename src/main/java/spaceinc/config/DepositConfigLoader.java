package spaceinc.config;

import spaceinc.items.MineralRegistry;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Reads config/deposits.yaml, and rejects mistakes at startup. */
final class DepositConfigLoader {
    private DepositConfigLoader() {}

    static DepositRules load(String resource) {
        YamlSection root = YamlSection.fromResource(resource);
        Map<String, List<String>> pools = pools(root.block("pools"));
        YamlSection moons = root.block("moons");
        return new DepositRules(purity(root.block("purity")), root.block("yield").positiveNumber("base"),
            rare(root.block("rare")), pools, star(root.block("stars")), named(root.block("named")),
            giants(root.block("giants")), draw(root.block("planets"), pools), draw(moons.block("default"), pools),
            moonTypes(moons, pools), asteroids(root.block("asteroids"), pools));
    }

    private static DepositRules.Purity purity(YamlSection def) {
        return new DepositRules.Purity(range(def.block("core")), range(def.block("frontier")));
    }

    private static DepositRules.Range range(YamlSection def) {
        int min = percent(def, "min");
        int max = percent(def, "max");
        if (max < min) throw def.error("max", "must be at least min");
        return new DepositRules.Range(min, max);
    }

    private static DepositRules.Rare rare(YamlSection def) {
        YamlSection weight = def.block("weight");
        double common = weight.positiveNumber("common");
        double core = weight.positiveNumber("core");
        double frontier = weight.positiveNumber("frontier");
        if (core > common || frontier > common) throw weight.error("common", "must be at least core and frontier");
        return new DepositRules.Rare(Set.copyOf(oreList(def, "ores")), core / common, frontier / common, percent(def, "coreMaxPercent"));
    }

    private static Map<String, List<String>> pools(YamlSection def) {
        Map<String, List<String>> pools = new LinkedHashMap<>();
        for (String name : def.keys()) {
            List<String> ores = oreList(def, name);
            if (Set.copyOf(ores).size() != ores.size()) throw def.error(name, "lists an ore twice");
            pools.put(name, ores);
        }
        return Map.copyOf(pools);
    }

    private static DepositRules.Star star(YamlSection def) {
        YamlSection purity = def.block("purity");
        List<DepositRules.Share> ores = shares(def, "ores", d -> new DepositRules.Share(ore(d), d.wholeNumber("percent", 1)));
        return new DepositRules.Star(percent(purity, "core"), percent(purity, "frontier"), ores);
    }

    private static Map<String, List<DepositRules.Fixed>> named(YamlSection def) {
        Map<String, List<DepositRules.Fixed>> named = new HashMap<>();
        for (String name : def.keys()) {
            named.put(name, shares(def, name,
                d -> new DepositRules.Fixed(ore(d), d.wholeNumber("percent", 1), percent(d, "purity"))));
        }
        return Map.copyOf(named);
    }

    private static DepositRules.Giants giants(YamlSection def) {
        YamlSection purity = def.block("purity");
        Set<Integer> types = Set.copyOf(def.wholeNumbers("types"));
        List<DepositRules.Bonus> ores = shares(def, "ores",
            d -> new DepositRules.Bonus(ore(d), d.wholeNumber("percent", 1), d.wholeNumber("bonus", 0)));
        return new DepositRules.Giants(types, percent(purity, "core"), percent(purity, "frontier"), ores);
    }

    private static Map<Integer, DepositRules.Draw> moonTypes(YamlSection moons, Map<String, List<String>> pools) {
        Map<Integer, DepositRules.Draw> byType = new HashMap<>();
        for (YamlSection d : moons.blocks("byType")) {
            if (byType.put(d.wholeNumber("type", 0), draw(d, pools)) != null) throw d.error("type", "is listed twice");
        }
        return Map.copyOf(byType);
    }

    private static Map<String, DepositRules.Draw> asteroids(YamlSection def, Map<String, List<String>> pools) {
        Map<String, DepositRules.Draw> asteroids = new HashMap<>();
        for (String type : def.keys()) asteroids.put(type, draw(def.block(type), pools));
        return Map.copyOf(asteroids);
    }

    private static DepositRules.Draw draw(YamlSection def, Map<String, List<String>> pools) {
        String pool = def.text("pool");
        if (!pools.containsKey(pool)) throw def.error("pool", "is " + pool + ", which is not in pools");
        int ores = def.wholeNumber("ores", 1);
        if (ores > pools.get(pool).size()) throw def.error("ores", "is more than pool " + pool + " holds");
        return new DepositRules.Draw(pool, ores);
    }

    /** The ores listed under a key, whose shares must add up to 100. */
    private static <T> List<T> shares(YamlSection def, String key, Function<YamlSection, T> read) {
        List<YamlSection> listed = def.blocks(key);
        int total = 0;
        for (YamlSection d : listed) total += d.wholeNumber("percent", 1);
        if (total != 100) throw def.error(key, "shares add up to " + total + ", not 100");
        return listed.stream().map(read).toList();
    }

    private static List<String> oreList(YamlSection def, String key) {
        List<String> ores = def.texts(key);
        for (String ore : ores) {
            if (MineralRegistry.findOre(ore) == null) throw def.error(key, "lists " + ore + ", which is not an ore");
        }
        return List.copyOf(ores);
    }

    private static String ore(YamlSection d) {
        String ore = d.text("ore");
        if (MineralRegistry.findOre(ore) == null) throw d.error("ore", "is " + ore + ", which is not an ore");
        return ore;
    }

    private static int percent(YamlSection def, String key) {
        int value = def.wholeNumber(key, 0);
        if (value > 100) throw def.error(key, "must be at most 100");
        return value;
    }
}
