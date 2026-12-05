package spaceinc.config;

import java.util.List;
import java.util.Map;

/**
 * Discoveries, as config/discoveries.yaml and config/archive.yaml set them out: the hand-placed sites,
 * how they are found and salvaged, and the Archive entries they unlock.
 */
public record DiscoveryRules(Signal signal, Scan scan, Salvage salvage, int stripPurity, List<Site> sites,
                             Archive archive) {
    /** What an entry's "only" may name: an ending, or the eldest's decision. */
    public static final List<String> ONLY = List.of("SHUT_DOWN", "TAKE_COMMAND", "REWRITE", "STIR", "CLOSED");

    private static final DiscoveryRules INSTANCE =
        DiscoveryConfigLoader.load("/config/discoveries.yaml", "/config/archive.yaml");

    public static DiscoveryRules get() {
        return INSTANCE;
    }

    /** What a site is. Anomalies are only scanned; wrecks and dead stations also hold salvage for drones. */
    public enum Kind {
        WRECK, DEAD_STATION, DATA_CACHE, ANOMALY;

        public boolean salvageable() {
            return this != ANOMALY;
        }

        public boolean strippable() {
            return this == WRECK || this == DEAD_STATION;
        }

        /** "DEAD STATION", for the HUD. */
        public String label() {
            return name().replace('_', ' ');
        }
    }

    /**
     * How a hidden site shows before it is identified.
     *
     * @param radius the sphere drawn around it, in km
     * @param offset how far the sphere's centre sits from the true spot, at most
     */
    public record Signal(double radius, double offset) {}

    /** The survey scan: how close, in km, and how long the key is held. */
    public record Scan(double range, double seconds) {}

    /** Salvaging by the ship: how close, in km, and how long it takes by kind. */
    public record Salvage(double range, Map<Kind, Double> seconds) {
        public double secondsFor(Kind kind) {
            return seconds.getOrDefault(kind, 0.0);
        }
    }

    /**
     * Where a site lies: on a planet's orbit, at an angle, scaled outward.
     *
     * @param planet 1 for the innermost planet
     * @param angle  degrees around the system's centre
     * @param out    times the orbit's radius
     */
    public record Place(int planet, double angle, double out) {}

    /** What salvaging a site gives: credits, and items by id. */
    public record Loot(int credits, Map<String, Integer> items) {}

    /**
     * One hand-placed site.
     *
     * @param strip Halcyon salvage in it for mining drones, 0 for none
     * @param entry the Archive entry it unlocks, or null
     */
    public record Site(String id, String systemId, Kind kind, String name, String description, boolean hidden,
                       Place place, Loot loot, int strip, String entry, String body) {}

    public Site site(String id) {
        for (Site s : sites) {
            if (s.id().equals(id)) return s;
        }
        return null;
    }

    public List<Site> inSystem(String systemId) {
        return sites.stream().filter(s -> s.systemId().equals(systemId)).toList();
    }

    /** The Archive: chains of entries, each chain paying a reward when it is complete. */
    public record Archive(List<Chain> chains) {
        public Chain chain(String id) {
            for (Chain c : chains) {
                if (c.id().equals(id)) return c;
            }
            return null;
        }

        public Entry entry(String id) {
            for (Chain c : chains) {
                for (Entry e : c.entries()) {
                    if (e.id().equals(id)) return e;
                }
            }
            return null;
        }

        /** The chain an entry belongs to, or null. */
        public Chain chainOf(String entryId) {
            for (Chain c : chains) {
                if (c.entries().stream().anyMatch(e -> e.id().equals(entryId))) return c;
            }
            return null;
        }
    }

    public record Chain(String id, String name, Reward reward, List<Entry> entries) {}

    /**
     * What a finished chain pays.
     *
     * @param blueprint an item id, or null
     * @param faction   whose standing it moves, or null
     */
    public record Reward(int credits, String blueprint, String faction, double standing) {}

    /**
     * One Archive entry; hint is shown while it is still encrypted.
     *
     * @param only the ending (SHUT_DOWN, TAKE_COMMAND, REWRITE) or the eldest's decision (STIR, CLOSED)
     *             the entry is kept for, or null for every game; a chain with such entries needs only one
     */
    public record Entry(String id, String title, String date, String source, String hint, List<String> text, String only) {}
}
