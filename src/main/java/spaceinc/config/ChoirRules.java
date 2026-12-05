package spaceinc.config;

import spaceinc.combat.Hitpoints;

import java.util.List;
import java.util.Map;

/** Drifters and leviathans, as config/choir.yaml sets them out. */
public record ChoirRules(String resin, double singEverySeconds, Drifters drifters, Leviathans leviathans) {
    private static final ChoirRules INSTANCE = ChoirConfigLoader.load("/config/choir.yaml");

    public static ChoirRules get() {
        return INSTANCE;
    }

    /** How large a creature is and how much it takes. */
    public record Body(double shield, double hull, float radius, float signature) {
        public Hitpoints.Capacity capacity() {
            return new Hitpoints.Capacity(shield, hull);
        }
    }

    /** Staying within near km for shedSeconds leaves shedResin in the hold. */
    public record Harvest(double near, double shedSeconds, int shedResin) {}

    /** What harming one pays in resin and costs in standing and choir harm. */
    public record Cost(int resin, Map<String, Double> standing, int harm) {}

    /** Where herds graze and how many drifters they hold. herdChance is by tier. */
    public record Herding(Map<Integer, Double> herdChance, int fewest, int most, double beltRadius, double spread) {
        public double chance(int tier) {
            return herdChance.getOrDefault(tier, 0.0);
        }
    }

    /** How drifters move: grazing, scattering from gunfire, and fleeing after a kill. */
    public record Motion(double grazeSpeed, double scatterSpeed, double scatterSeconds,
                         double fleeSpeed, double fleeSeconds, double fledHours) {}

    public record Drifters(Herding herding, Motion motion, Body body, Harvest harvest, Cost kill) {}

    /** The gas giant a leviathan lives in. */
    public record Home(String system, String planet) {}

    /** A leviathan's rise and fall: seconds up, down and rising, and how it circles its world. */
    public record Cycle(double upSeconds, double downSeconds, double riseSeconds, double orbit, double turnSpeed) {}

    /** Weapons make it shed: one shed for each damage dealt; below diveBelow of its hull it dives for diveHours. */
    public record Hurt(double damage, Cost cost, double diveBelow, double diveHours) {}

    public record Leviathans(List<Home> homes, Cycle cycle, Body body, Harvest harvest, Hurt hurt) {
        /** The leviathan's home in a system, or null if none lives there. */
        public Home in(String systemId) {
            for (Home h : homes) {
                if (h.system().equals(systemId)) return h;
            }
            return null;
        }
    }
}
