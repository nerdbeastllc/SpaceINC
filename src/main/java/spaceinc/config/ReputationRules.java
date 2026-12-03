package spaceinc.config;

import spaceinc.story.StandingBand;
import spaceinc.story.StoryEvent;

import java.util.List;
import java.util.Map;

/**
 * The "reputation" block of config/story.yaml: the factions, the bands of their standing, what
 * moves it and what it does.
 *
 * @param floors       the lowest standing of each band above HOSTILE
 * @param driftPerHour how fast standing eases back toward neutral
 */
public record ReputationRules(Map<StandingBand, Double> floors, double driftPerHour, Map<String, Faction> factions,
                              List<Change> changes, Effects effects) {
    public static final double LOWEST = -100.0;
    public static final double HIGHEST = 100.0;

    /**
     * @param met   known from the start
     * @param fixed standing never moves
     * @param start standing at the start of a game
     */
    public record Faction(String key, String name, String about, boolean met, boolean fixed, double start) {}

    /** Standing changes, by faction key, for an event (about one subject, if it names one). */
    public record Change(StoryEvent event, String subject, Map<String, Double> standing) {
        public boolean fits(StoryEvent happened, String about) {
            return event == happened && (subject == null || subject.equals(about));
        }
    }

    /** A faction that leaves the company alone at a band or better, at this chance. */
    public record LeaveAlone(StandingBand from, double chance) {}

    /**
     * @param corePriceShare most a core sale price moves with Federation standing
     * @param patrolFaster   share of the usual patrol response time, from each band up
     * @param tributeShare   share of the usual tribute, from each band up
     */
    public record Effects(double corePriceShare, Map<StandingBand, Double> patrolFaster,
                          Map<StandingBand, Double> tributeShare, Map<String, LeaveAlone> leavesAlone) {
        /** The share set for the best band at or below this one; 1 if none is. */
        public static double shareAt(Map<StandingBand, Double> shares, StandingBand band) {
            double share = 1.0;
            for (StandingBand b : StandingBand.values()) {
                if (band.atLeast(b) && shares.containsKey(b)) share = shares.get(b);
            }
            return share;
        }
    }

    /** The band a standing falls in. */
    public StandingBand band(double standing) {
        StandingBand band = StandingBand.HOSTILE;
        for (Map.Entry<StandingBand, Double> floor : floors.entrySet()) {
            if (standing >= floor.getValue() && floor.getKey().atLeast(band)) band = floor.getKey();
        }
        return band;
    }

    public static ReputationRules get() {
        return StoryRules.get().reputation();
    }
}
