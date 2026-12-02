package spaceinc.config;

import spaceinc.combat.weapons.PointDefence;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "defence" block of config/items.yaml and rejects mistakes at startup.
 */
final class DefenceConfigLoader {
    private DefenceConfigLoader() {}

    /** What the block's names are checked against. */
    record Known(Set<String> hulls, Set<String> weapons, Set<String> items, Set<String> factions) {}

    static DefenceRules read(YamlSection def, Known known) {
        return new DefenceRules(readPointDefence(def.block("pointDefence"), known),
            readAmmunition(def.block("ammunition"), known), readDistress(def.block("distress")),
            readAdaptive(def.block("adaptive"), known));
    }

    private static DefenceRules.PointDefence readPointDefence(YamlSection def, Known known) {
        Map<String, Double> hulls = new LinkedHashMap<>();
        if (def.has("hulls")) {
            YamlSection list = def.block("hulls");
            for (String hull : list.keys()) {
                if (!known.hulls().contains(hull)) throw list.error(hull, "is not a hostile hull");
                hulls.put(hull, share(list, hull));
            }
        }
        return new DefenceRules.PointDefence(share(def, "most"), Map.copyOf(hulls));
    }

    private static DefenceRules.Ammunition readAmmunition(YamlSection def, Known known) {
        Map<String, String> rounds = new LinkedHashMap<>();
        YamlSection list = def.has("rounds") ? def.block("rounds") : null;
        for (String weapon : list == null ? java.util.List.<String>of() : list.keys()) {
            if (!known.weapons().contains(weapon)) throw list.error(weapon, "is not a weapon mod");
            String round = list.text(weapon);
            if (!known.items().contains(round)) throw list.error(weapon, "spends " + round + ", which is not an item");
            rounds.put(weapon, round);
        }
        return new DefenceRules.Ammunition(def.flag("enabled"), Map.copyOf(rounds));
    }

    private static DefenceRules.Distress readDistress(YamlSection def) {
        double every = def.optionalNumber("everyMinutes", 0.0);
        if (every < 0.0) throw def.error("everyMinutes", "must be 0 (never) or more");
        return new DefenceRules.Distress(every, def.positiveNumber("answerMinutes"), def.positiveNumber("warningSeconds"),
            def.positiveNumber("fightSeconds"));
    }

    private static DefenceRules.Adaptive readAdaptive(YamlSection def, Known known) {
        String faction = def.text("faction");
        if (!known.factions().contains(faction)) throw def.error("faction", "is " + faction + ", which is not a faction");
        return new DefenceRules.Adaptive(faction, def.positiveNumber("escapesPerInterceptor"), def.wholeNumber("most", 0),
            def.positiveNumber("decayPerHour"));
    }

    private static double share(YamlSection def, String key) {
        double value = def.optionalNumber(key, -1.0);
        if (value < 0.0 || value > 1.0) throw def.error(key, "must be from 0 to 1");
        return value;
    }
}
