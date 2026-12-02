package spaceinc;

import java.util.List;
import java.util.Map;

/**
 * The "hostiles" block of config/items.yaml: the hulls hostile ships fly, how they fight in
 * each tier of system, and when they come.
 *
 * @param profiles how hostiles fight, by tier from 1 (index 0)
 */
record HostileRules(String faction, Timing timing, Disabled disabled, Map<String, HullSpec> hulls,
                    List<AiProfile> profiles) {

    /** When hostiles come. Every time is in minutes of unpaused play. */
    record Timing(Calm calm, double frontierFirstMinutes, double graceMinutes, List<Double> encounterMinutes) {
        /** Minutes between encounters in a system of this tier. */
        double encounterMinutes(int tier) {
            return encounterMinutes.get(Math.max(0, Math.min(encounterMinutes.size() - 1, tier - 1)));
        }
    }

    /** The quiet start in the core: calm, then sightings, then first contact. */
    record Calm(double calmMinutes, double sightingMinutes, double sightingEvery, double firstContactMinutes) {
        double sightingsEnd() {
            return calmMinutes + sightingMinutes;
        }
    }

    /** What being towed away with no hull costs. */
    record Disabled(double creditsShare, double hullAfterTow, double wreckMinutes) {}

    /** A hostile hull: how it is built, what it carries and what it leaves. */
    record HullSpec(String key, String name, Build build, List<String> weapons, Loot loot) {}

    record Build(float signature, Hitpoints.Capacity capacity, float speed) {}

    /** The salvage its wreck holds and the Federation's bounty for it in the core. */
    record Loot(int salvage, int bounty) {}

    /** When a hostile turns on the player's ship rather than only the drones. */
    enum ShipRule { WHEN_SHOT, WHEN_CARRYING, ALWAYS }

    record AiProfile(double reactionSeconds, Aim aim, Temper temper, Squad squad) {}

    /** How well its guns are pointed, and the share of their damage it does. */
    record Aim(double accuracy, double damageShare) {}

    /**
     * @param fleeAt     the share of its hull below which it runs
     * @param holdRange  the share of weapon range it circles at; 0 flies straight in
     */
    record Temper(double fleeAt, double holdRange, ShipRule shipRule) {}

    /** How many ships come at once, and how many of them at most are raiders. */
    record Squad(int min, int max, int raiders) {}

    /** The rules a config without a "hostiles" block plays by: one skiff hull, the same in every tier. */
    static final HostileRules DEFAULT = new HostileRules("BELT SCAVENGERS",
        new Timing(new Calm(40.0, 20.0, 6.0, 90.0), 1.5, 10.0, List.of(14.0, 11.0, 9.0, 7.0, 6.0)),
        new Disabled(0.25, 0.25, 60.0),
        Map.of("SKIFF", new HullSpec("SKIFF", "SCAVENGER SKIFF",
            new Build(2.0f, new Hitpoints.Capacity(0.0, 300.0), 26f), List.of("MOD_AUTOCANNON"), new Loot(15, 400))),
        List.of(new AiProfile(1.5, new Aim(0.55, 0.5), new Temper(0.5, 0.0, ShipRule.WHEN_SHOT), new Squad(1, 2, 0))));

    static HostileRules get() {
        return ItemCatalog.get().hostiles;
    }

    /** The profile for a tier, clamped to those configured. */
    AiProfile profile(int tier) {
        return profiles.get(Math.max(0, Math.min(profiles.size() - 1, tier - 1)));
    }

    HullSpec hull(String key) {
        HullSpec hull = hulls.get(key);
        if (hull == null) throw new IllegalArgumentException("No hostile hull " + key);
        return hull;
    }
}
