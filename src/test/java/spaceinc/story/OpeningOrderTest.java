package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The opening: Okafor's first mission comes after the induction, not after the first structure. */
class OpeningOrderTest {
    private static GameState story() {
        GameState s = TestGames.sol();
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        return s;
    }

    private static boolean paperworkDue(GameState s) {
        return s.story.missions.get("THE_PAPERWORK").isDue(s, s.story.missions::isDone);
    }

    @Test
    void thePaperworkWaitsWhileTheInductionRuns() {
        GameState s = story();

        assertFalse(paperworkDue(s));
    }

    private static void induction(GameState s, Induction.Status status) {
        s.story.tours.restore(Map.of("induction", new Induction.Saved(status, 0, false)));
    }

    @Test
    void thePaperworkComesOnceTheInductionIsSkipped() {
        GameState s = story();

        induction(s, Induction.Status.SKIPPED);

        assertTrue(paperworkDue(s));
    }

    @Test
    void thePaperworkDoesNotWaitForTheInductionsHomework() {
        GameState s = story();

        induction(s, Induction.Status.HOMEWORK);

        assertTrue(paperworkDue(s));
    }

    @Test
    void thePaperworkComesFifteenMinutesInWhateverTheInductionIsDoing() {
        GameState s = story();
        assertFalse(paperworkDue(s));

        s.playClock.restore(15.0 * 60.0 + 1.0);

        assertTrue(paperworkDue(s));
    }

    @Test
    void theFabricationCourseIsOfferedAtTheFirstStructure() {
        InductionRules fabrication = InductionRules.tours().stream().filter(t -> t.id().equals("fabrication")).findFirst().orElseThrow();

        assertTrue(fabrication.offer().anyOf().stream().anyMatch(choice -> choice.size() == 1
            && choice.getFirst().kind() == GoalKind.STRUCTURES && choice.getFirst().amount() == 1.0));
    }
}
