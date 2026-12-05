package spaceinc.config;

import java.util.List;
import java.util.Map;

/**
 * Planets and moons, as config/bodies.yaml sets them out: what a survey pays and reveals, and what
 * outposts on them produce.
 */
public record BodyRules(Survey survey, Map<String, Profile> defaults, Profile fallback, List<Body> bodies,
                        Map<String, Outpost> outposts) {
    private static final BodyRules INSTANCE = BodyConfigLoader.load("/config/bodies.yaml");

    public static BodyRules get() {
        return INSTANCE;
    }

    /** Whether people could live on a body; used from phase 7. */
    public enum Habitability {
        UNINHABITABLE, MARGINAL, HABITABLE
    }

    /**
     * @param secondsFactor how many times a signal scan a survey takes
     * @param habitablePay  what the Bureau pays for surveying a HABITABLE world instead of pay
     */
    public record Survey(double secondsFactor, int pay, int habitablePay) {
        public int payFor(Habitability habitability) {
            return habitability == Habitability.HABITABLE ? habitablePay : pay;
        }
    }

    /** What a survey says of a body. */
    public record Profile(String description, Habitability habitability) {}

    /** An ore a survey adds to a body. */
    public record Deposit(String ore, int percent, int purity) {}

    /** A listed body: its own profile, and any hidden deposit (or null). */
    public record Body(String systemId, String name, Profile profile, Deposit deposit) {}

    /**
     * An outpost's output.
     *
     * @param goods for a gas harvester: the item it yields, by the giant's category
     */
    public record Outpost(double perMinute, int store, Map<String, String> goods) {}

    /** The listed body, or null. */
    public Body body(String systemId, String name) {
        for (Body b : bodies) {
            if (b.systemId().equals(systemId) && b.name().equals(name)) return b;
        }
        return null;
    }

    /** What a survey of this body says: its own entry, else its category's, else the fallback. */
    public Profile profile(String systemId, String name, String category) {
        Body b = body(systemId, name);
        if (b != null) return b.profile();
        return defaults.getOrDefault(category, fallback);
    }

    /** The hidden deposit a survey of this body adds, or null. */
    public Deposit deposit(String systemId, String name) {
        Body b = body(systemId, name);
        return b == null ? null : b.deposit();
    }

    public Outpost outpost(String type) {
        return outposts.get(type);
    }
}
