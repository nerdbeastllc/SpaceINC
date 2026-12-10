package spaceinc.story;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A good standing with a steady faction holds while other standings drift back toward neutral. */
class HoldoutDriftTest {
    private static final String HOLDOUTS = "HOLDOUTS";
    private static final String FEDERATION = "FEDERATION";

    private final GameState s = TestGames.sol();
    private final Reputation reputation = s.story.reputation;

    private void set(String faction, double value) {
        reputation.adjust(faction, value - reputation.of(faction));
    }

    @Test
    void aSteadyFactionKeepsItsGoodStanding() {
        set(HOLDOUTS, 30.0);
        set(FEDERATION, 30.0);

        reputation.drift(3600.0, Set.of(HOLDOUTS));

        assertEquals(30.0, reputation.of(HOLDOUTS), 1e-9);
        assertEquals(24.0, reputation.of(FEDERATION), 1e-9);
    }

    @Test
    void aSteadyFactionsBadStandingStillEasesBack() {
        set(HOLDOUTS, -30.0);

        reputation.drift(3600.0, Set.of(HOLDOUTS));

        assertEquals(-24.0, reputation.of(HOLDOUTS), 1e-9);
    }

    @Test
    void withNoSteadyFactionEveryoneDrifts() {
        set(HOLDOUTS, 30.0);

        reputation.drift(3600.0);

        assertEquals(24.0, reputation.of(HOLDOUTS), 1e-9);
    }
}
