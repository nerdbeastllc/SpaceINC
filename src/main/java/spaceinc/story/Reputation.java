package spaceinc.story;

import spaceinc.config.ReputationRules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** How each faction sees the company, and which factions it has met. */
public final class Reputation {
    private final ReputationRules rules;
    private final Map<String, Double> standing = new LinkedHashMap<>();
    private final Set<String> met = new LinkedHashSet<>();

    public Reputation(ReputationRules rules) {
        this.rules = rules;
        reset();
    }

    /** Every faction back to where a new game starts it. */
    public void reset() {
        standing.clear();
        met.clear();
        for (ReputationRules.Faction faction : rules.factions().values()) {
            standing.put(faction.key(), faction.start());
            if (faction.met()) met.add(faction.key());
        }
    }

    public double of(String faction) {
        return standing.getOrDefault(faction, 0.0);
    }

    public StandingBand band(String faction) {
        return rules.band(of(faction));
    }

    /** The lowest standing that counts as this band. */
    public double floor(StandingBand band) {
        return rules.floors().getOrDefault(band, 0.0);
    }

    public boolean hasMet(String faction) {
        return met.contains(faction);
    }

    /** Notes first contact with a faction; anything that is not a faction is ignored. */
    public void meet(String faction) {
        if (rules.factions().containsKey(faction)) met.add(faction);
    }

    /**
     * Moves standing as the rules say for an event.
     *
     * @return the factions whose band changed, as FACTION_BAND
     */
    public List<String> apply(StoryEvent event, String subject) {
        List<String> changed = new ArrayList<>();
        for (ReputationRules.Change change : rules.changes()) {
            if (!change.fits(event, subject)) continue;
            change.standing().forEach((faction, by) -> {
                String band = adjust(faction, by);
                if (band != null) changed.add(band);
            });
        }
        return changed;
    }

    /** Moves a faction's standing, which also meets it. @return FACTION_BAND if its band changed, else null */
    public String adjust(String faction, double by) {
        ReputationRules.Faction def = rules.factions().get(faction);
        if (def == null || def.fixed()) return null;
        met.add(faction);
        StandingBand before = band(faction);
        standing.put(faction, clamp(of(faction) + by));
        StandingBand after = band(faction);
        return after == before ? null : faction + "_" + after;
    }

    /** Standing eases back toward neutral over this much play time. */
    public void drift(double seconds) {
        drift(seconds, Set.of());
    }

    /**
     * Standing eases back toward neutral over this much play time, except that a good standing with
     * a steady faction holds: the Holdouts', while the company holds a settlement.
     */
    public void drift(double seconds, Set<String> steady) {
        double ease = rules.driftPerHour() * seconds / 3600.0;
        for (ReputationRules.Faction faction : rules.factions().values()) {
            if (faction.fixed()) continue;
            double value = of(faction.key());
            if (value > 0.0 && steady.contains(faction.key())) continue;
            standing.put(faction.key(), value > 0.0 ? Math.max(0.0, value - ease) : Math.min(0.0, value + ease));
        }
    }

    /** Standings by faction, for saving. */
    public Map<String, Double> standings() {
        return Map.copyOf(standing);
    }

    public Set<String> met() {
        return Set.copyOf(met);
    }

    /** Puts back saved standings and contacts; factions the save does not know keep their start. */
    public void restore(Map<String, Double> saved, Set<String> savedMet) {
        reset();
        saved.forEach((faction, value) -> {
            ReputationRules.Faction def = rules.factions().get(faction);
            if (def != null && !def.fixed()) standing.put(faction, clamp(value));
        });
        savedMet.forEach(this::meet);
    }

    private static double clamp(double value) {
        return Math.max(ReputationRules.LOWEST, Math.min(ReputationRules.HIGHEST, value));
    }
}
