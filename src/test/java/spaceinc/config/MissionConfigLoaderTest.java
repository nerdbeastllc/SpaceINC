package spaceinc.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/missions.yaml, and the mistakes the loader turns away. */
class MissionConfigLoaderTest {
    private static void rejects(String file, String says) {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> MissionConfigLoader.load(file));
        assertTrue(e.getMessage().contains(says), e.getMessage());
    }

    @Test
    void theGamesMissionsLoad() {
        assertNotNull(MissionRules.get().missions());
    }

    @Test
    void aMissionReadsItsStepsOfEachKind() {
        MissionRules rules = MissionConfigLoader.load("/config/missions-test.yaml");
        MissionRules.Mission first = rules.mission("FIRST");

        assertEquals("OKAFOR", first.poster());
        assertEquals(MissionRules.StepKind.GOAL, first.steps().get(0).kind());
        assertEquals(MissionRules.StepKind.STAGE, first.steps().get(1).kind());
        assertEquals(MissionRules.StepKind.CHOICE, first.steps().get(2).kind());
        assertEquals(-2000, first.steps().get(2).choice().option("PAY").credits());
        assertEquals("severance_terms", first.reward().archive());
        assertNull(first.after());
    }

    @Test
    void aLineMayNameItsOwnSpeaker() {
        MissionRules.Mission first = MissionConfigLoader.load("/config/missions-test.yaml").mission("FIRST");

        assertEquals("LEDGER", first.steps().get(0).lines().start().speaker());
        assertEquals("OKAFOR", first.lines().offer().speaker());
        assertNull(first.steps().get(1).lines().start());
    }

    @Test
    void aMissionAfterAnotherWaitsForIt() {
        MissionRules.Mission second = MissionConfigLoader.load("/config/missions-test.yaml").mission("SECOND");

        assertEquals("FIRST", second.after());
        assertEquals(1, second.offerWhen().size());
    }

    @Test
    void aStepNeedsExactlyOneKind() {
        rejects("/config/missions-bad-step.yaml", "exactly one of goal, stage and choice");
    }

    @Test
    void aMissionCanOnlyComeAfterOneThatExists() {
        rejects("/config/missions-bad-after.yaml", "NOWHERE");
    }

    @Test
    void aLineNeedsASpeakerTheGameKnows() {
        rejects("/config/missions-bad-speaker.yaml", "NOBODY");
    }

    @Test
    void aStandingGoalNeedsABand() {
        rejects("/config/missions-bad-standing.yaml", "FACTION:BAND");
    }
}
