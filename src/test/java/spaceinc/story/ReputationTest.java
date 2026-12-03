package spaceinc.story;

import spaceinc.config.ReputationRules;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReputationTest {
    static final Map<StandingBand, Double> FLOORS = new EnumMap<>(Map.of(
        StandingBand.UNFRIENDLY, -60.0, StandingBand.NEUTRAL, -20.0, StandingBand.FRIENDLY, 20.0, StandingBand.ALLIED, 60.0));

    static ReputationRules rules() {
        Map<String, ReputationRules.Faction> factions = new LinkedHashMap<>();
        factions.put("FEDERATION", new ReputationRules.Faction("FEDERATION", "FED", "", true, false, 0));
        factions.put("SCAVENGERS", new ReputationRules.Faction("SCAVENGERS", "SCAV", "", false, false, 0));
        factions.put("VOID", new ReputationRules.Faction("VOID", "VOID", "", false, true, -100));
        List<ReputationRules.Change> changes = List.of(
            new ReputationRules.Change(StoryEvent.HOSTILE_KILLED, "SCAVENGERS", Map.of("FEDERATION", 5.0, "SCAVENGERS", -30.0)),
            new ReputationRules.Change(StoryEvent.DISTRESS_HELD, null, Map.of("FEDERATION", 25.0)));
        ReputationRules.Effects effects = new ReputationRules.Effects(0.05,
            Map.of(StandingBand.FRIENDLY, 0.8, StandingBand.ALLIED, 0.6), Map.of(StandingBand.FRIENDLY, 0.75),
            Map.of("SCAVENGERS", new ReputationRules.LeaveAlone(StandingBand.FRIENDLY, 1.0)));
        return new ReputationRules(FLOORS, 6.0, factions, changes, effects);
    }

    private final Reputation reputation = new Reputation(rules());

    @Test
    void factionsStartWhereTheConfigPutsThem() {
        assertEquals(0.0, reputation.of("FEDERATION"));
        assertEquals(StandingBand.HOSTILE, reputation.band("VOID"));
        assertTrue(reputation.hasMet("FEDERATION"));
        assertFalse(reputation.hasMet("SCAVENGERS"));
    }

    @Test
    void bandsFollowTheFloors() {
        ReputationRules rules = rules();
        assertEquals(StandingBand.HOSTILE, rules.band(-61));
        assertEquals(StandingBand.UNFRIENDLY, rules.band(-60));
        assertEquals(StandingBand.NEUTRAL, rules.band(0));
        assertEquals(StandingBand.FRIENDLY, rules.band(20));
        assertEquals(StandingBand.ALLIED, rules.band(100));
    }

    @Test
    void anEventMovesStandingAndReportsChangedBands() {
        List<String> changed = reputation.apply(StoryEvent.HOSTILE_KILLED, "SCAVENGERS");

        assertEquals(5.0, reputation.of("FEDERATION"));
        assertEquals(-30.0, reputation.of("SCAVENGERS"));
        assertEquals(List.of("SCAVENGERS_UNFRIENDLY"), changed);
        assertTrue(reputation.hasMet("SCAVENGERS"));
    }

    @Test
    void aRuleForAnotherSubjectDoesNothing() {
        assertEquals(List.of(), reputation.apply(StoryEvent.HOSTILE_KILLED, "SYNDICATE"));
        assertEquals(0.0, reputation.of("FEDERATION"));
    }

    @Test
    void standingStaysWithinItsRange() {
        for (int i = 0; i < 10; i++) reputation.adjust("FEDERATION", 25.0);
        assertEquals(ReputationRules.HIGHEST, reputation.of("FEDERATION"));
    }

    @Test
    void aFixedFactionNeverMoves() {
        assertNull(reputation.adjust("VOID", 50.0));
        assertEquals(-100.0, reputation.of("VOID"));
    }

    @Test
    void standingDriftsBackTowardNeutral() {
        reputation.adjust("FEDERATION", 10.0);
        reputation.adjust("SCAVENGERS", -2.0);

        reputation.drift(3600.0);

        assertEquals(4.0, reputation.of("FEDERATION"), 1e-9);
        assertEquals(0.0, reputation.of("SCAVENGERS"), 1e-9);
        assertEquals(-100.0, reputation.of("VOID"));
    }

    @Test
    void aSavedReputationComesBack() {
        reputation.adjust("SCAVENGERS", 40.0);
        Reputation loaded = new Reputation(rules());

        loaded.restore(Map.of("SCAVENGERS", 40.0, "GONE", 10.0, "VOID", 50.0), Set.of("SCAVENGERS", "GONE"));

        assertEquals(40.0, loaded.of("SCAVENGERS"));
        assertEquals(-100.0, loaded.of("VOID"));
        assertEquals(reputation.met(), loaded.met());
    }
}
