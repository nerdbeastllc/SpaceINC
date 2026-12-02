package spaceinc.config;

import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.threat.ThreatEvent;
import spaceinc.structures.StructureType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The "threat" block of config/items.yaml: how hostile pressure builds from time, activity
 * and wealth, what each tier's encounters may cost, and how the Federation answers in the core.
 *
 * @param tiers the encounters of each tier, tier 1 first
 */
public record ThreatRules(Pacing pacing, HeatRules heat, Map<String, HullThreat> hulls, List<TierThreat> tiers,
                   Patrol patrol) {

    /**
     * @param rampHours          hours of play after the calm over which pressure grows to its full size
     * @param raidWarningSeconds how long a raid is announced before it comes
     * @param jitter             share by which the time between events is varied at random
     */
    public record Pacing(double rampHours, double raidWarningSeconds, double jitter, Wealth wealth) {}

    /** wealthFactor = 1 + weight * log10(1 + netWorth / per), at most max. */
    public record Wealth(double weight, double per, double max) {}

    /** What raises a system's heat. */
    public record Gains(double perOreUnit, double factoryPerMinute, double perDelivery) {}

    /**
     * @param floor    heat each kind of finished structure holds a system at, at least
     * @param floorCap the most heat structures can hold a system at
     */
    public record HeatRules(Gains gains, double decayPerHour, Map<StructureType, Double> floor, double floorCap) {
        public double floorOf(StructureType type) {
            return floor.getOrDefault(type, 0.0);
        }
    }

    /** A hostile hull's cost out of an encounter's budget, and the heat its destruction takes off. */
    public record HullThreat(int cost, double heatDrop) {}

    /**
     * @param base       an encounter's budget early on in a quiet system
     * @param cap        the most an encounter's budget can be
     * @param gapMinutes the least time between the end of a fight and the next event
     * @param events     how likely each kind of event is
     */
    public record TierThreat(double base, double cap, double gapMinutes, Map<ThreatEvent, Double> events) {}

    /** How fast and with how many ships the Federation answers raiders in its core. */
    public record Response(double seconds, int ships, float speed) {}

    /** What a patrol contract costs and how long it lasts; while it runs, patrols answer twice as fast. */
    public record Contract(int credits, double hours) {}

    public record Patrol(Response response, DroneCombatRules.Gun gun, Contract contract) {}

    /** For a config without a "threat" block. */
    static final ThreatRules DEFAULT = new ThreatRules(
        new Pacing(6.0, 90.0, 0.3, new Wealth(0.25, 1_000_000.0, 1.5)),
        new HeatRules(new Gains(0.02, 0.5, 0.1), 10.0, defaultFloors(), 40.0),
        defaultHulls(),
        List.of(
            new TierThreat(20, 40, 6, events(30, 70)),
            new TierThreat(45, 90, 4, events(15, 40, 35, 0, 10)),
            new TierThreat(90, 180, 3, events(0, 25, 45, 10, 10, 10)),
            new TierThreat(160, 320, 2.5, events(0, 0, 55, 20, 10, 15)),
            new TierThreat(260, 520, 2, events(0, 0, 60, 25, 0, 15))),
        new Patrol(new Response(90.0, 2, 34f), new DroneCombatRules.Gun("MOD_AUTOCANNON", 0.8, 0.6),
            new Contract(20_000, 2.0)));

    public static ThreatRules get() {
        return ItemCatalog.get().threat;
    }

    /** The encounters of a tier, clamped to those configured. */
    public TierThreat tier(int tier) {
        return tiers.get(Math.max(0, Math.min(tiers.size() - 1, tier - 1)));
    }

    /** A hull's cost and heat; a hull the block does not list costs 10 and takes 3 heat off. */
    public HullThreat hull(String key) {
        return hulls.getOrDefault(key, new HullThreat(10, 3.0));
    }

    private static Map<StructureType, Double> defaultFloors() {
        Map<StructureType, Double> floors = new EnumMap<>(StructureType.class);
        floors.put(StructureType.PLAYER_STATION, 10.0);
        floors.put(StructureType.ORBITAL_FACTORY, 8.0);
        floors.put(StructureType.STORAGE_DEPOT, 5.0);
        return Map.copyOf(floors);
    }

    private static Map<String, HullThreat> defaultHulls() {
        return Map.of(HostileSpawner.SKIFF, new HullThreat(10, 3.0), HostileSpawner.RAIDER, new HullThreat(30, 6.0),
            "GUNBOAT", new HullThreat(40, 8.0), "BOMBER", new HullThreat(50, 8.0),
            "INTERCEPTOR", new HullThreat(35, 6.0), "CARRIER", new HullThreat(120, 15.0),
            "WARLORD", new HullThreat(300, 25.0), "DRONE", new HullThreat(5, 1.0));
    }

    /** Event weights in the order the events are declared; those left out or 0 never come. */
    private static Map<ThreatEvent, Double> events(double... byEvent) {
        Map<ThreatEvent, Double> weights = new EnumMap<>(ThreatEvent.class);
        ThreatEvent[] all = ThreatEvent.values();
        for (int i = 0; i < byEvent.length; i++) {
            if (byEvent[i] > 0) weights.put(all[i], byEvent[i]);
        }
        return Map.copyOf(weights);
    }
}
