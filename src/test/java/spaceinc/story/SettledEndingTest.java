package spaceinc.story;

import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.directive.Directive;
import spaceinc.directive.Relay;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Directive waits for THE CODES, the ending gives the top rank, and older saves are put right. */
class SettledEndingTest {
    private static final String CODES = "THE_CODES";
    private static final int TOP_RANK = 6;

    /** A rank 5 company at the relay with the Foundry won. */
    private static GameState atRelay() {
        GameState s = TestGames.in("CRAB");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("RIGEL_LINE", "FOUNDRY"), List.of(), -1.0));
        s.ship.position.set(Relay.position());
        return s;
    }

    private static void pressTwice(GameState s) {
        s.directive.hail(s);
        s.directive.press(s, Ending.SHUT_DOWN);
        s.directive.press(s, Ending.SHUT_DOWN);
    }

    @Test
    void noEndingCanBeChosenBeforeTheCodesIsDone() {
        GameState s = atRelay();
        s.directive.hail(s);

        String said = s.directive.press(s, Ending.SHUT_DOWN);

        assertTrue(said.contains("THE CODES"), said);
        assertFalse(s.directive.isSettled());
    }

    @Test
    void choosingAnEndingGivesTheTopRank() {
        GameState s = atRelay();
        s.story.missions.settle(CODES);

        pressTwice(s);

        assertTrue(s.directive.isSettled());
        assertEquals(TOP_RANK, s.company.rank());
    }

    @Test
    void anOlderSaveWithTheEndingChosenSettlesTheMissionsBeforeIt() {
        GameState s = atRelay();
        s.story.missions.restore(new Missions.Saved(Map.of(CODES, new Mission.Saved(Mission.Status.RUNNING, 2, 0, -1.0)), Map.of()));
        s.directive.restore(new Directive.Saved("SHUT_DOWN", 0.0));

        s.directive.settleLoaded(s);

        for (String id : List.of(CODES, "CASE_FOR_THE_DARK", "CASE_FOR_THE_CHOIR", "LOT_7")) {
            assertTrue(s.story.missions.isDone(id), id);
        }
        assertEquals(TOP_RANK, s.company.rank());
    }

    @Test
    void anOlderSaveWithTheEndingChosenOffersClaims() {
        GameState s = atRelay();
        s.story.missions.restore(new Missions.Saved(Map.of(CODES, new Mission.Saved(Mission.Status.RUNNING, 2, 0, -1.0)), Map.of()));
        s.directive.restore(new Directive.Saved("SHUT_DOWN", 0.0));
        s.directive.settleLoaded(s);
        s.playClock.restore(61.0 * 60.0);

        s.story.missions.update(s, 0.1, false);

        assertEquals("CLAIMS", s.story.missions.shown().id());
    }
}
