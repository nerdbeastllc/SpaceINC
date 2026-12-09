package spaceinc.structures;

import spaceinc.config.EconomyRules;
import spaceinc.game.GameState;
import spaceinc.config.ItemCatalog;

/** How many refinery nodes a station runs at once: fewer at NPC stations than at the player's own. */
public final class RefineryLimit {
    private RefineryLimit() {}

    /** The cap for the station or structure with this id; 0 means no cap. */
    public static int maxFor(GameState s, String ownerId) {
        EconomyRules.Refining rules = ItemCatalog.get().economy.refining();
        return isPlayers(s, ownerId) ? rules.playerMaxRefineries() : rules.maxRefineries();
    }

    /** True if the graph already has as many refinery nodes as its owner may run. */
    public static boolean isFull(GameState s, String ownerId, RefineryGraph graph) {
        int max = maxFor(s, ownerId);
        return max > 0 && graph.countRefineries() >= max;
    }

    /** "2 / 3", or just the count when there is no cap. */
    public static String countText(GameState s, String ownerId, RefineryGraph graph) {
        int max = maxFor(s, ownerId);
        return max > 0 ? graph.countRefineries() + " / " + max : String.valueOf(graph.countRefineries());
    }

    private static boolean isPlayers(GameState s, String ownerId) {
        return s.playerStructures.stream().anyMatch(ps -> ps.id.equals(ownerId));
    }
}
