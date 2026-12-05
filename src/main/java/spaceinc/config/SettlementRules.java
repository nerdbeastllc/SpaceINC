package spaceinc.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Settlements and colonies, as config/settlements.yaml sets them out. */
public record SettlementRules(String faction, int foundRank, Set<BodyRules.Habitability> habitability, Set<String> excluded,
                             List<String> names, Found found, Colony colony, Mood mood, Map<Level, LevelRules> levels,
                             double habitableShare) {
    private static final SettlementRules INSTANCE = SettlementConfigLoader.load("/config/settlements.yaml");

    public static SettlementRules get() {
        return INSTANCE;
    }

    /** A settlement grows into a colony, and a colony can fall back to a settlement. */
    public enum Level {
        SETTLEMENT, COLONY
    }

    /** What founding takes, and how the colony convoy comes in. */
    public record Found(int credits, Map<String, Integer> goods, double waitSeconds, int ships, double startKm,
                        double lostStanding) {}

    /** What raising a settlement to a colony takes. */
    public record Colony(int rank, int credits, Map<String, Integer> goods, double mood, double minutes) {}

    /** How a settlement's mood moves; see the comments in settlements.yaml. */
    public record Mood(double start, double militia, double complain, double needMet, double needMissed, double raid,
                       double defended, double hit, double knockedOut, double good, double standingPerHour,
                       double leftStanding) {}

    /** A delivery a settlement wants: count of an item every so many hours of play. */
    public record Need(String item, int count, double everyHours) {}

    /** What a settlement or colony makes, holds, launches, pays and wants. */
    public record LevelRules(double perMinute, int store, int militia, int income, Map<String, Integer> goods, List<Need> needs) {}

    /** The key of a body that may never be settled. */
    public static String key(String systemId, String body) {
        return systemId + "/" + body;
    }

    public LevelRules level(Level level) {
        return levels.get(level);
    }
}
