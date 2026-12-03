package spaceinc.config;

import spaceinc.combat.Hitpoints;

import java.util.List;
import java.util.Map;

/**
 * The "hostiles" block of config/items.yaml: the hulls hostile ships fly, how they fight in
 * each tier of system, and when they come.
 *
 * @param profiles how hostiles fight, by tier from 1 (index 0)
 */
public record HostileRules(Map<String, Faction> factions, Timing timing, Disabled disabled, Map<String, HullSpec> hulls,
                    List<AiProfile> profiles) {

    /**
     * Who flies hostile ships.
     *
     * @param prefix   put before a hull's name, as in "SCAVENGER SKIFF"
     * @param tiers    the tiers of system it is found in
     * @param tint     its colour laid over the hull, red, green and blue
     * @param hulls    the hulls its squads are bought from
     * @param tribute  true if it demands tribute rather than always raiding
     */
    public record Faction(String key, String name, String prefix, TierRange tiers, float[] tint, List<String> hulls,
                   boolean tribute) {
        public boolean flies(int tier) {
            return tier >= tiers.min() && tier <= tiers.max();
        }

        /** The name of a ship of this faction. */
        public String shipName(HullSpec hull) {
            return prefix.isEmpty() ? hull.name() : prefix + " " + hull.name();
        }
    }

    record TierRange(int min, int max) {}

    /** What a hull does in a fight, beyond shooting. */
    public enum Role {
        /** Fights as its tier's profile says. */
        SKIRMISHER,
        /** Stays at its longest weapon's reach. */
        KITER,
        /** Goes for structures first. */
        BOMBER,
        /** Goes for the ship and scrambles its warp and jump drives. */
        TACKLER,
        /** Launches its drones once it is in the fight. */
        CARRIER,
        /** Guards an outpost; never bought for an encounter. */
        WARLORD,
        /** Only launched by a carrier; never bought for an encounter. */
        DRONE;

        /** True for hulls an encounter's budget may buy. */
        public boolean isBought() {
            return this != WARLORD && this != DRONE;
        }
    }

    /** How a tier's hostiles decide what to do. */
    public enum Brain {
        /** A simple state machine: hunt the nearest thing, flee when hurt. */
        FSM,
        /** Scores targets and pulls back to recharge shields. */
        UTILITY,
        /** As UTILITY, and squads pick one target and fire on it together. */
        SQUAD
    }

    /** The faction a config with only a "faction" name has: every hull, in every tier. */
    static Faction onlyFaction(String name, java.util.Collection<String> hulls) {
        return new Faction("HOSTILES", name, "", new TierRange(1, HostileConfigLoader.TIERS),
            new float[]{1.0f, 0.42f, 0.16f}, List.copyOf(hulls), false);
    }

    /** The name of the first faction, which the calm start's sightings and first contact belong to. */
    public String faction() {
        return firstFaction().name();
    }

    public Faction firstFaction() {
        return factions.values().iterator().next();
    }

    /** A faction by key, or the first if there is no such faction. */
    public Faction faction(String key) {
        Faction f = key == null ? null : factions.get(key);
        return f != null ? f : firstFaction();
    }

    /** The factions found in a tier, in config order. */
    public List<Faction> factionsIn(int tier) {
        return factions.values().stream().filter(f -> f.flies(tier)).toList();
    }

    /** When hostiles come. Every time is in minutes of unpaused play. */
    /**
     * @param systemWaits waits that systems keep instead of their tier's, by system id
     */
    public record Timing(Calm calm, double frontierFirstMinutes, double graceMinutes, List<Double> encounterMinutes,
                         List<Double> encounterLeastMinutes, Map<String, Wait> systemWaits) {
        /** The wait between hostile visits in a system: its own, or else its tier's. */
        public Wait waitIn(String systemId, int tier) {
            Wait own = systemWaits.get(systemId);
            return own != null ? own : new Wait(encounterLeastMinutes(tier), encounterMinutes(tier));
        }

        /** The longest wait between encounters in a system of this tier, in minutes. */
        public double encounterMinutes(int tier) {
            return encounterMinutes.get(byTier(encounterMinutes, tier));
        }

        /** The shortest wait between encounters in a system of this tier, in minutes. */
        public double encounterLeastMinutes(int tier) {
            return encounterLeastMinutes.get(byTier(encounterLeastMinutes, tier));
        }

        private static int byTier(List<Double> minutes, int tier) {
            return Math.max(0, Math.min(minutes.size() - 1, tier - 1));
        }
    }

    /**
     * How long a system is left alone between hostile visits, in minutes: never less than the
     * least, and a random time beyond it up to the most.
     */
    public record Wait(double leastMinutes, double mostMinutes) {}

    /** The quiet start in the core: calm, then sightings, then first contact. */
    public record Calm(double calmMinutes, double sightingMinutes, double sightingEvery, double firstContactMinutes) {
        public double sightingsEnd() {
            return calmMinutes + sightingMinutes;
        }
    }

    /** What being towed away with no hull costs. */
    public record Disabled(double creditsShare, double hullAfterTow, double wreckMinutes) {}

    /**
     * A hostile hull: how it is built, what it carries and what it leaves.
     *
     * @param launches drones a carrier launches; 0 for other hulls
     */
    public record HullSpec(String key, String name, Build build, List<String> weapons, Loot loot, Role role, int launches) {}

    public record Build(float signature, Hitpoints.Capacity capacity, float speed) {}

    /** The salvage its wreck holds and the Federation's bounty for it in the core. */
    public record Loot(int salvage, int bounty) {}

    /** When a hostile turns on the player's ship rather than only the drones. */
    public enum ShipRule { WHEN_SHOT, WHEN_CARRYING, ALWAYS }

    public record AiProfile(double reactionSeconds, Aim aim, Temper temper, Squad squad, Brain brain) {}

    /** How well its guns are pointed, and the share of their damage it does. */
    public record Aim(double accuracy, double damageShare) {}

    /**
     * @param fleeAt     the share of its hull below which it runs
     * @param holdRange  the share of weapon range it circles at; 0 flies straight in
     */
    public record Temper(double fleeAt, double holdRange, ShipRule shipRule) {}

    /** How many ships come at once, and how many of them at most are raiders. */
    public record Squad(int min, int max, int raiders) {}

    /** The rules a config without a "hostiles" block plays by: one skiff hull, the same in every tier. */
    static final HostileRules DEFAULT = new HostileRules(
        Map.of("HOSTILES", onlyFaction("BELT SCAVENGERS", List.of("SKIFF"))),
        new Timing(new Calm(40.0, 20.0, 6.0, 90.0), 1.5, 10.0, List.of(10.0, 9.0, 8.0, 7.0, 6.0),
            List.of(3.0, 3.0, 2.5, 2.0, 2.0), Map.of("SOL", new Wait(20.0, 60.0))),
        new Disabled(0.25, 0.25, 60.0),
        Map.of("SKIFF", new HullSpec("SKIFF", "SCAVENGER SKIFF",
            new Build(2.0f, new Hitpoints.Capacity(0.0, 300.0), 26f), List.of("MOD_AUTOCANNON"), new Loot(15, 400),
            Role.SKIRMISHER, 0)),
        List.of(new AiProfile(1.5, new Aim(0.55, 0.5), new Temper(0.5, 0.0, ShipRule.WHEN_SHOT), new Squad(1, 2, 0),
            Brain.FSM)));

    public static HostileRules get() {
        return ItemCatalog.get().hostiles;
    }

    /** The profile for a tier, clamped to those configured. */
    public AiProfile profile(int tier) {
        return profiles.get(Math.max(0, Math.min(profiles.size() - 1, tier - 1)));
    }

    public HullSpec hull(String key) {
        HullSpec hull = hulls.get(key);
        if (hull == null) throw new IllegalArgumentException("No hostile hull " + key);
        return hull;
    }
}
