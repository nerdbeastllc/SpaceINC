package spaceinc.structures;

import spaceinc.game.GameState;
import spaceinc.story.StandingBand;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The road to a settlement as SECOND LANDING and the rank card read it, and Holdout standing held once there is one. */
class SettlementPathTest {
    @Test
    void anUnsurveyedSystemHasNoWorldToSettle() {
        GameState s = TestGames.in("TAU_CETI");

        assertFalse(SettlementSites.settleableHere(s, false));
    }

    @Test
    void aSurveyedWorldWithAWorkingOutpostCounts() {
        GameState s = SettlementFixture.ready();

        assertTrue(SettlementSites.settleableHere(s, false));
        assertTrue(SettlementSites.settleableHere(s, true));
    }

    @Test
    void anOfflineOutpostDoesNotCount() {
        GameState s = SettlementFixture.ready();
        Outposts.on(s, "TAU_CETI", SettlementFixture.WORLD, StructureType.SURFACE_MINE).offline = true;

        assertTrue(SettlementSites.settleableHere(s, false));
        assertFalse(SettlementSites.settleableHere(s, true));
    }

    @Test
    void theStandingStillNeededIsCounted() {
        GameState s = SettlementFixture.ready();
        SettlementFixture.standing(s, 14.0);
        int friendly = (int) Math.ceil(s.story.reputation.floor(StandingBand.FRIENDLY));

        assertEquals("FRIENDLY WITH THE HOLDOUTS (14 / " + friendly + ")", Settlements.standingNeeded(s));
    }

    @Test
    void noStandingIsNeededOnceFriendly() {
        assertNull(Settlements.standingNeeded(SettlementFixture.ready()));
    }

    @Test
    void holdoutStandingIsSteadyOnlyWithASettlement() {
        GameState s = SettlementFixture.ready();
        Set<String> before = Settlements.steadyFactions(s);
        SettlementFixture.settled(s);

        assertEquals(Set.of(), before);
        assertEquals(Set.of(SettlementFixture.HOLDOUTS), Settlements.steadyFactions(s));
    }
}
