package spaceinc.config;

import spaceinc.combat.threat.SystemHeat;
import spaceinc.combat.threat.ThreatEvent;
import spaceinc.structures.StructureType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "threat" block of config/items.yaml and rejects mistakes at startup.
 */
final class ThreatConfigLoader {
    private ThreatConfigLoader() {}

    /**
     * @param hullKeys  the hostile hulls there are, each of which needs a cost
     * @param weaponIds the weapon mods there are, one of which patrols carry
     */
    static ThreatRules read(YamlSection def, Set<String> hullKeys, Set<String> weaponIds) {
        return new ThreatRules(readPacing(def), readHeat(def.block("heat")), readHulls(def, hullKeys),
            readTiers(def), readPatrol(def.block("patrol"), weaponIds));
    }

    private static ThreatRules.Pacing readPacing(YamlSection def) {
        double jitter = def.optionalNumber("jitter", 0.0);
        if (jitter < 0.0 || jitter >= 1.0) throw def.error("jitter", "must be from 0 up to 1");
        YamlSection w = def.block("wealth");
        ThreatRules.Wealth wealth = new ThreatRules.Wealth(w.positiveNumber("weight"), w.positiveNumber("per"),
            w.positiveNumber("max"));
        if (wealth.max() < 1.0) throw w.error("max", "must be at least 1");
        return new ThreatRules.Pacing(def.positiveNumber("rampHours"), def.positiveNumber("raidWarningSeconds"),
            jitter, wealth);
    }

    private static ThreatRules.HeatRules readHeat(YamlSection def) {
        ThreatRules.Gains gains = new ThreatRules.Gains(def.optionalNumber("perOreUnit", 0.0),
            def.optionalNumber("factoryPerMinute", 0.0), def.optionalNumber("perDelivery", 0.0));
        Map<StructureType, Double> floor = new EnumMap<>(StructureType.class);
        YamlSection floors = def.block("floor");
        for (String key : floors.keys()) {
            floor.put(option(floors, key), floors.optionalNumber(key, 0.0));
        }
        return new ThreatRules.HeatRules(gains, def.positiveNumber("decayPerHour"), Map.copyOf(floor),
            def.optionalNumber("floorCap", SystemHeat.MAX));
    }

    private static StructureType option(YamlSection def, String key) {
        try {
            return StructureType.valueOf(key.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw def.error(key, "is not a structure");
        }
    }

    private static Map<String, ThreatRules.HullThreat> readHulls(YamlSection def, Set<String> hullKeys) {
        Map<String, ThreatRules.HullThreat> hulls = new LinkedHashMap<>();
        for (Map.Entry<String, YamlSection> entry : def.namedBlocks("hulls").entrySet()) {
            YamlSection hull = entry.getValue();
            hulls.put(entry.getKey(), new ThreatRules.HullThreat(hull.wholeNumber("cost", 1), hull.optionalNumber("heat", 0.0)));
        }
        for (String key : hullKeys) {
            if (!hulls.containsKey(key)) throw def.error("hulls", "has no cost for the hostile hull " + key);
        }
        return Map.copyOf(hulls);
    }

    private static List<ThreatRules.TierThreat> readTiers(YamlSection def) {
        List<ThreatRules.TierThreat> tiers = new ArrayList<>();
        for (YamlSection tier : def.blocks("tiers")) tiers.add(readTier(tier));
        if (tiers.size() != HostileConfigLoader.TIERS) {
            throw def.error("tiers", "must list one entry for each of the " + HostileConfigLoader.TIERS + " tiers");
        }
        return List.copyOf(tiers);
    }

    private static ThreatRules.TierThreat readTier(YamlSection def) {
        Map<ThreatEvent, Double> events = new EnumMap<>(ThreatEvent.class);
        YamlSection weights = def.block("events");
        for (String key : weights.keys()) {
            events.put(event(weights, key), weights.positiveNumber(key));
        }
        if (events.isEmpty()) throw def.error("events", "must list at least one event");
        ThreatRules.TierThreat tier = new ThreatRules.TierThreat(def.positiveNumber("base"), def.positiveNumber("cap"),
            def.positiveNumber("gapMinutes"), Map.copyOf(events));
        if (tier.cap() < tier.base()) throw def.error("cap", "must not be below base");
        return tier;
    }

    private static ThreatEvent event(YamlSection def, String key) {
        try {
            return ThreatEvent.valueOf(key.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw def.error(key, "is not one of " + java.util.Arrays.toString(ThreatEvent.values()));
        }
    }

    private static ThreatRules.Patrol readPatrol(YamlSection def, Set<String> weaponIds) {
        ThreatRules.Response response = new ThreatRules.Response(def.positiveNumber("responseSeconds"),
            def.wholeNumber("ships", 1), (float) def.positiveNumber("speed"));
        String weapon = def.text("weapon").toUpperCase(Locale.ROOT);
        if (!weaponIds.contains(weapon)) throw def.error("weapon", "is " + weapon + ", which is not a weapon mod");
        DroneCombatRules.Gun gun = new DroneCombatRules.Gun(weapon, share(def, "accuracy"), share(def, "damageShare"));
        ThreatRules.Contract contract = new ThreatRules.Contract(def.wholeNumber("contractCredits", 0),
            def.positiveNumber("contractHours"));
        return new ThreatRules.Patrol(response, gun, contract);
    }

    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be above 0 and at most 1");
        return value;
    }
}
