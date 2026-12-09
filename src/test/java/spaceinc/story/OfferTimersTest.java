package spaceinc.story;

import spaceinc.game.GameState;
import spaceinc.save.MissionSaves;
import spaceinc.proto.SaveGame;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mission's offer timer starts when the mission before it is done, and survives a load. */
class OfferTimersTest {
    private static final String CODES = "THE_CODES";
    private static final String LOT_7 = "LOT_7";

    private static GameState story() {
        GameState s = TestGames.sol();
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        return s;
    }

    private static boolean lotSevenDue(GameState s) {
        return s.story.missions.get(LOT_7).isDue(s, s.story.missions::isDone);
    }

    /** THE CODES done at minute 10, with LOT 7 (120 minutes after it) not looked at since. */
    private static GameState codesDoneAtMinuteTen() {
        GameState s = story();
        s.playClock.restore(10.0 * 60.0);
        s.story.missions.settle(CODES);
        StoryEvents.raise(s, StoryEvent.MISSION_DONE, CODES);
        return s;
    }

    @Test
    void theTimerStartsWhenTheMissionBeforeIsDoneNotWhenFirstChecked() {
        GameState s = codesDoneAtMinuteTen();

        s.playClock.restore(131.0 * 60.0);

        assertTrue(lotSevenDue(s));
    }

    @Test
    void theTimerSurvivesASaveAndLoad() {
        GameState s = codesDoneAtMinuteTen();
        SaveGame save = SaveGame.newBuilder().setMissions(MissionSaves.toProto(s.story.missions.saved())).build();

        GameState loaded = story();
        loaded.story.missions.restore(MissionSaves.fromProto(save));
        loaded.playClock.restore(100.0 * 60.0);
        assertFalse(lotSevenDue(loaded));
        loaded.playClock.restore(131.0 * 60.0);

        assertTrue(lotSevenDue(loaded));
    }

    @Test
    void aSyndicateDemandBeforeTheInvoiceCouldBeOfferedStillCounts() {
        GameState s = story();
        StoryEvents.raise(s, StoryEvent.TRIBUTE_DEMANDED, "SYNDICATE");
        s.story.missions.settle("THE_LONG_TABLE");

        assertTrue(s.story.missions.get("THE_FIRST_INVOICE").isDue(s, s.story.missions::isDone));
    }

    @Test
    void aDemandFromAnotherFactionDoesNotCount() {
        GameState s = story();
        StoryEvents.raise(s, StoryEvent.TRIBUTE_DEMANDED, "SCAVENGERS");
        s.story.missions.settle("THE_LONG_TABLE");

        assertFalse(s.story.missions.get("THE_FIRST_INVOICE").isDue(s, s.story.missions::isDone));
    }
}
