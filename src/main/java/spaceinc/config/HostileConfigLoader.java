package spaceinc.config;

import spaceinc.combat.Hitpoints;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "hostiles" block of config/items.yaml and rejects mistakes at startup.
 */
final class HostileConfigLoader {
    static final int TIERS = 5;

    private HostileConfigLoader() {}

    /** @param weaponIds the weapon mods there are, which hulls may fit */
    static HostileRules read(YamlSection def, Set<String> weaponIds) {
        Map<String, HostileRules.HullSpec> hulls = readHulls(def, weaponIds);
        return new HostileRules(FactionConfigLoader.read(def, hulls), readTiming(def),
            readDisabled(def.block("disabled")), hulls, readProfiles(def));
    }

    private static HostileRules.Timing readTiming(YamlSection def) {
        HostileRules.Calm calm = new HostileRules.Calm(def.positiveNumber("calmMinutes"),
            def.positiveNumber("sightingMinutes"), def.positiveNumber("sightingEvery"),
            def.positiveNumber("firstContactMinutes"));
        if (calm.firstContactMinutes() < calm.calmMinutes()) {
            throw def.error("firstContactMinutes", "must not come before calmMinutes ends");
        }
        List<Double> longest = minutesByTier(def, "encounterMinutes");
        List<Double> shortest = def.has("encounterLeastMinutes") ? minutesByTier(def, "encounterLeastMinutes") : longest;
        for (int i = 0; i < TIERS; i++) {
            if (shortest.get(i) > longest.get(i)) {
                throw def.error("encounterLeastMinutes", "must not be longer than encounterMinutes in any tier");
            }
        }
        return new HostileRules.Timing(calm, def.positiveNumber("frontierFirstMinutes"),
            def.positiveNumber("graceMinutes"), longest, shortest, systemWaits(def));
    }

    /** The waits systems keep instead of their tier's; none if the block is left out. */
    private static Map<String, HostileRules.Wait> systemWaits(YamlSection def) {
        if (!def.has("systemWaits")) return Map.of();
        Map<String, HostileRules.Wait> waits = new LinkedHashMap<>();
        for (Map.Entry<String, YamlSection> entry : def.namedBlocks("systemWaits").entrySet()) {
            YamlSection wait = entry.getValue();
            double least = wait.positiveNumber("leastMinutes");
            double most = wait.positiveNumber("mostMinutes");
            if (least > most) throw wait.error("leastMinutes", "must not be longer than mostMinutes");
            waits.put(entry.getKey(), new HostileRules.Wait(least, most));
        }
        return Map.copyOf(waits);
    }

    /** One number above 0 for each tier. */
    private static List<Double> minutesByTier(YamlSection def, String key) {
        List<Double> minutes = new ArrayList<>();
        for (float value : def.numbers(key, TIERS)) {
            if (value <= 0f) throw def.error(key, "must list " + TIERS + " numbers above 0");
            minutes.add((double) value);
        }
        return List.copyOf(minutes);
    }

    private static HostileRules.Disabled readDisabled(YamlSection def) {
        return new HostileRules.Disabled(share(def, "creditsShare"), share(def, "hullAfterTow"),
            def.positiveNumber("wreckMinutes"));
    }

    private static Map<String, HostileRules.HullSpec> readHulls(YamlSection def, Set<String> weaponIds) {
        Map<String, HostileRules.HullSpec> hulls = new LinkedHashMap<>();
        for (Map.Entry<String, YamlSection> entry : def.namedBlocks("hulls").entrySet()) {
            hulls.put(entry.getKey(), readHull(entry.getKey(), entry.getValue(), weaponIds));
        }
        if (hulls.isEmpty()) throw def.error("hulls", "must list at least one hull");
        return Map.copyOf(hulls);
    }

    private static HostileRules.HullSpec readHull(String key, YamlSection def, Set<String> weaponIds) {
        Hitpoints.Capacity capacity = new Hitpoints.Capacity(def.wholeNumber("shield", 0), def.wholeNumber("hull", 1));
        HostileRules.Build build = new HostileRules.Build((float) def.positiveNumber("signature"), capacity,
            (float) def.positiveNumber("speed"));
        List<String> weapons = def.texts("weapons");
        for (String weapon : weapons) {
            if (!weaponIds.contains(weapon)) throw def.error("weapons", "has " + weapon + ", which is not a weapon mod");
        }
        HostileRules.Loot loot = new HostileRules.Loot(def.wholeNumber("salvage", 0), def.wholeNumber("bounty", 0));
        HostileRules.Role role = def.has("role") ? choice(def, "role", HostileRules.Role.values()) : HostileRules.Role.SKIRMISHER;
        int launches = role == HostileRules.Role.CARRIER ? def.wholeNumber("launches", 1) : 0;
        return new HostileRules.HullSpec(key, def.text("name"), build, List.copyOf(weapons), loot, role, launches);
    }

    /** One of an enum's values, named in config in any case. */
    static <E extends Enum<E>> E choice(YamlSection def, String key, E[] values) {
        String word = def.text(key).toUpperCase(Locale.ROOT);
        for (E value : values) {
            if (value.name().equals(word)) return value;
        }
        throw def.error(key, "must be one of " + java.util.Arrays.toString(values));
    }

    private static List<HostileRules.AiProfile> readProfiles(YamlSection def) {
        List<HostileRules.AiProfile> profiles = new ArrayList<>();
        for (YamlSection p : def.blocks("profiles")) profiles.add(readProfile(p));
        if (profiles.size() != TIERS) throw def.error("profiles", "must list one profile for each of the " + TIERS + " tiers");
        return List.copyOf(profiles);
    }

    private static HostileRules.AiProfile readProfile(YamlSection def) {
        HostileRules.Aim aim = new HostileRules.Aim(share(def, "accuracy"), share(def, "damageShare"));
        HostileRules.Temper temper = new HostileRules.Temper(def.optionalNumber("fleeAt", 0.0),
            def.optionalNumber("holdRange", 0.0), shipRule(def));
        if (temper.fleeAt() < 0.0 || temper.fleeAt() >= 1.0) throw def.error("fleeAt", "must be from 0 up to 1");
        if (temper.holdRange() < 0.0 || temper.holdRange() > 1.0) throw def.error("holdRange", "must be from 0 to 1");
        HostileRules.Brain brain = def.has("brain") ? choice(def, "brain", HostileRules.Brain.values()) : HostileRules.Brain.FSM;
        return new HostileRules.AiProfile(def.positiveNumber("reaction"), aim, temper, readSquad(def), brain);
    }

    private static HostileRules.Squad readSquad(YamlSection def) {
        float[] size = def.numbers("squad", 2);
        int min = Math.round(size[0]);
        int max = Math.round(size[1]);
        if (min < 1 || max < min) throw def.error("squad", "must be [smallest, largest], with the smallest at least 1");
        return new HostileRules.Squad(min, max, def.wholeNumber("raiders", 0));
    }

    private static HostileRules.ShipRule shipRule(YamlSection def) {
        return choice(def, "attacksShip", HostileRules.ShipRule.values());
    }

    /** A number above 0 and at most 1. */
    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be at most 1");
        return value;
    }
}
