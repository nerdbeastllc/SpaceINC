package spaceinc.structures;

import spaceinc.config.SettlementRules;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The people of a settlement or colony: its name, level and mood (0 to 100), when each of its
 * needs next falls due, and what it last noticed of raids and hits.
 */
public final class Settlement {
    public final String name;
    public final boolean habitable;
    public SettlementRules.Level level = SettlementRules.Level.SETTLEMENT;
    public double mood;
    /** Play time at which each need next falls due, by item id. */
    public final Map<String, Double> dueAt = new LinkedHashMap<>();
    /** Play time since which mood has been high enough to raise a colony, or negative. */
    public double contentSince = -1.0;
    /** Play time of the next hourly tick: income and Holdout standing. */
    public double nextHourAt;
    /** Hits taken so far, as last counted. */
    public int hitsSeen;
    /** Raiders were in its system when last looked at. Never saved. */
    boolean underRaid;
    /** Knocked out when last looked at. */
    boolean wasOffline;
    /** It has complained of low mood, and not yet cheered up. */
    boolean complained;

    public Settlement(String name, boolean habitable) {
        this.name = name;
        this.habitable = habitable;
    }

    public SettlementRules.LevelRules rules() {
        return SettlementRules.get().level(level);
    }

    /** Sets the needs of its level falling due from now, keeping those already timed. */
    public void timeNeeds(double now) {
        Map<String, Double> was = new LinkedHashMap<>(dueAt);
        dueAt.clear();
        for (SettlementRules.Need need : rules().needs()) {
            dueAt.put(need.item(), was.getOrDefault(need.item(), now + need.everyHours() * 3600.0));
        }
    }

    /** The need of its level for this item, or null. */
    SettlementRules.Need need(String item) {
        return rules().needs().stream().filter(n -> n.item().equals(item)).findFirst().orElse(null);
    }

    void moveMood(double by) {
        mood = Math.max(0.0, Math.min(100.0, mood + by));
    }

    /** Restores what a save kept. */
    public void restore(SettlementRules.Level savedLevel, double savedMood, double savedContent, double savedHour, int hits) {
        level = savedLevel;
        mood = Math.max(0.0, Math.min(100.0, savedMood));
        contentSince = savedContent;
        nextHourAt = savedHour;
        hitsSeen = hits;
    }
}
