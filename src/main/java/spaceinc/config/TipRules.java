package spaceinc.config;

import java.util.List;

/**
 * LEDGER's tips, as config/tips.yaml sets them out: advice said once a game, when the player
 * could do something useful they may not know about.
 *
 * @param gapMinutes the least play time between one tip and the next
 * @param tips       every tip, first in line first when two are due at once
 */
public record TipRules(double gapMinutes, List<Tip> tips) {
    private static final TipRules INSTANCE = TipConfigLoader.load("/config/tips.yaml");

    public static TipRules get() {
        return INSTANCE;
    }

    /** The tip with this id, or null. */
    public Tip tip(String id) {
        return tips.stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }

    /**
     * One tip.
     *
     * @param id     its key, kept in the save once it has been said
     * @param when   every goal that must be met for the tip to be due
     * @param unless a goal that, once met, means the tip is not needed; null for none
     * @param line   what LEDGER says
     */
    public record Tip(String id, List<InductionRules.Goal> when, InductionRules.Goal unless, CommsRules.Line line) {}
}
