package spaceinc.directive;

import spaceinc.config.CommsRules;
import spaceinc.config.MissionRules;
import spaceinc.game.GameState;
import spaceinc.story.Missions;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the threads after the Directive leave behind, read from the choices made in them. */
class AftermathTest {
    /** A game with these choices made, keyed MISSION.step. */
    private static GameState chosen(Map<String, String> choices) {
        GameState s = TestGames.sol();
        s.story.missions.restore(new Missions.Saved(Map.of(), choices));
        return s;
    }

    @Test
    void theSalvageRightsAreWhoClaimsGaveThemTo() {
        assertNull(Aftermath.salvageRights(chosen(Map.of())));
        assertEquals(Aftermath.HOLDOUTS, Aftermath.salvageRights(chosen(Map.of("CLAIMS.rights", "HOLDOUTS"))));
    }

    @Test
    void highQuotasRunTheWorksFaster() {
        assertEquals(1.0, Aftermath.worksRate(chosen(Map.of())));
        assertEquals(1.0, Aftermath.worksRate(chosen(Map.of("WORKS_ORDER.quotas", "KEPT"))));
        assertEquals(Aftermath.HIGH_QUOTAS, Aftermath.worksRate(chosen(Map.of("WORKS_ORDER.quotas", "HIGH"))));
    }

    @Test
    void handingOverTheRigelWorksRaisesWhatTheHoldoutsMayReach() {
        GameState handed = chosen(Map.of("HOLDOUT_QUESTION.blockade", "HAND_OVER"));
        GameState broken = chosen(Map.of("HOLDOUT_QUESTION.blockade", "BREAK"));

        assertTrue(Aftermath.handedOver(handed, "RIGEL"));
        assertFalse(Aftermath.handedOver(handed, "BETELGEUSE"));
        assertFalse(Aftermath.handedOver(broken, "RIGEL"));
        assertEquals(Aftermath.HANDED_HOLDOUTS_AT_MOST, Aftermath.holdoutsAtMost(handed, 20.0));
        assertEquals(80.0, Aftermath.holdoutsAtMost(handed, 80.0));
        assertEquals(20.0, Aftermath.holdoutsAtMost(broken, 20.0));
    }

    @Test
    void theWorksHandedOverMakeNothingForTheCompany() {
        GameState s = chosen(Map.of("HOLDOUT_QUESTION.blockade", "HAND_OVER"));
        s.currentSystemId = "RIGEL";
        s.directive.restore(new Directive.Saved("TAKE_COMMAND", 0.0));
        s.playClock.restore(100 * 3600.0);

        assertNull(new VoidWorks().collect(s, 0.0));
    }

    @Test
    void breakingTheBlockadeSilencesMotherSorensen() {
        GameState s = chosen(Map.of("HOLDOUT_QUESTION.blockade", "BREAK"));
        CommsRules.Line hers = MissionRules.get().mission("HOLDOUT_QUESTION").allLines().stream()
            .filter(l -> Aftermath.SORENSEN.equals(l.speaker())).findFirst().orElseThrow();

        Aftermath.update(s);
        s.story.comms.insist(hers, 0.0);
        s.story.comms.update(0.1, 0.1);

        assertNull(s.story.comms.showing());
        assertTrue(Aftermath.sorensenGone(s));
    }

    @Test
    void untilThenSheStillAnswers() {
        GameState s = chosen(Map.of("HOLDOUT_QUESTION.blockade", "HAND_OVER"));
        CommsRules.Line hers = MissionRules.get().mission("HOLDOUT_QUESTION").allLines().stream()
            .filter(l -> Aftermath.SORENSEN.equals(l.speaker())).findFirst().orElseThrow();

        Aftermath.update(s);
        s.story.comms.insist(hers, 0.0);
        s.story.comms.update(0.1, 0.1);

        assertNotNull(s.story.comms.showing());
    }
}
