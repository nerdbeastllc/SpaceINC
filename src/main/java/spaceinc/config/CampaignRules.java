package spaceinc.config;

import java.util.List;
import java.util.Map;

/** Campaigns, as config/campaigns.yaml sets them out. */
public record CampaignRules(int rank, double abandonStanding, double allySeconds, double holdGapSeconds,
                            double holdWarningSeconds, Map<String, Drop> drops, List<Campaign> campaigns) {
    private static final CampaignRules INSTANCE = CampaignConfigLoader.load("/config/campaigns.yaml");

    public static CampaignRules get() {
        return INSTANCE;
    }

    /** What a stage asks for; see the comments in campaigns.yaml. */
    public enum Kind {
        KILL, OUTPOST, SURVEY, DELIVER, HOLD
    }

    /** An item a faction's ships drop now and then while campaigns run. */
    public record Drop(String item, double chance) {}

    /**
     * One objective in one system.
     *
     * @param system  where it is done; for DELIVER, the station's system
     * @param faction for KILL and HOLD, whose ships
     * @param item    for DELIVER, what to hand in
     * @param station for DELIVER, where
     * @param message shown when the stage starts, or empty
     */
    public record Stage(Kind kind, String system, String faction, int count, String item, String station, int pay,
                        String text, String message) {}

    /** How the map changes when a campaign ends: raids and tribute stopped for good, and standing moved. */
    public record Outcome(Map<String, List<String>> withdraw, Map<String, Double> standing) {
        public static final Outcome NONE = new Outcome(Map.of(), Map.of());
    }

    /** One way a campaign can end, chosen after its stages: a cost, more stages and an outcome. */
    public record Ending(String id, String label, String text, int cost, List<Stage> stages, Outcome outcome) {}

    /**
     * A campaign.
     *
     * @param poster   the faction that asks for it, whose standing it loses if abandoned
     * @param against  the faction it is fought against
     * @param allies   allied hulls that fly with the ship in a stage's system, and how many of each
     * @param pay      credits paid when it ends
     * @param standing standing moved when it ends, besides the ending's own
     * @param endings  ways it can end, chosen after the stages; empty if it has one ending, "outcome"
     */
    public record Campaign(String id, String name, String poster, String against, String brief, Map<String, Integer> allies,
                           int pay, Map<String, Double> standing, String blueprint, List<Stage> stages, Outcome outcome,
                           List<Ending> endings, List<String> requires) {
        public Ending ending(String endingId) {
            return endings.stream().filter(e -> e.id().equals(endingId)).findFirst().orElse(null);
        }
    }

    /** A campaign by id, or null. */
    public Campaign campaign(String id) {
        return campaigns.stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
    }
}
