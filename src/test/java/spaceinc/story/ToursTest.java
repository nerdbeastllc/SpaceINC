package spaceinc.story;

import spaceinc.config.TestTours;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** LEDGER's tours in order: a later one is offered once the one before is over and the game is ready for it. */
class ToursTest {
    private final GameState s = TestGames.sol();
    private final Tours tours = new Tours(List.of(TestTours.induction(), TestTours.later()));
    private final Induction induction = tours.get("induction");
    private final Induction later = tours.get("later");

    private void frame() {
        tours.update(s, 0.1);
    }

    private void placeProto() {
        s.playerStructures.add(new PlayerStructure("PS_1", s.currentSystemId, StructureType.STORAGE_DEPOT, new Vector3f()));
    }

    @Test
    void aLaterTourWaitsForTheOneBeforeItToBeOver() {
        induction.offer(s);
        placeProto();
        frame();
        assertEquals(Induction.Status.NONE, later.status());

        induction.skip(s);
        frame();
        assertEquals(Induction.Status.OFFERED, later.status());
        assertSame(later, tours.shown());
    }

    @Test
    void aLaterTourWaitsUntilEveryGoalOfOneChoiceIsMet() {
        induction.restore(new Induction.Saved(Induction.Status.DONE, 1, false));
        s.credits = 5000;
        frame();
        assertEquals(Induction.Status.NONE, later.status(), "the credits, but no yard found");

        s.story.found.add("SOL_FACTORY");
        frame();
        assertEquals(Induction.Status.OFFERED, later.status());
    }

    @Test
    void nothingIsOfferedWhileAnotherTourIsUnderWay() {
        induction.restore(new Induction.Saved(Induction.Status.DONE, 1, false));
        placeProto();
        induction.take(s);
        frame();
        assertEquals(Induction.Status.NONE, later.status());
        assertSame(induction, tours.shown());
    }

    @Test
    void aStepThePlayerIsNotReadyForEndsTheTourAndLeavesTheHomework() {
        s.credits = 0;
        induction.take(s);
        s.ship.position.add(5f, 0f, 0f);
        for (int i = 0; i < 40; i++) frame();

        assertEquals(Induction.Status.HOMEWORK, induction.status(), "MAP is only for a player with 500 CR");
    }

    @Test
    void theHomeworkIsDoneWhenItsGoalIsMet() {
        induction.restore(new Induction.Saved(Induction.Status.HOMEWORK, 1, false));
        frame();
        assertEquals(Induction.Status.HOMEWORK, induction.status());

        tours.heard(StoryEvent.STRUCTURE_COMPLETE);
        frame();
        assertEquals(Induction.Status.DONE, induction.status());
        assertNull(tours.shown());
    }

    @Test
    void thePanelShowsTheTourUnderWayBeforeAnOlderTourHomework() {
        induction.restore(new Induction.Saved(Induction.Status.HOMEWORK, 1, false));
        assertSame(induction, tours.shown());

        placeProto();
        frame();
        assertSame(later, tours.shown());
    }

    @Test
    void eachTourIsSavedUnderItsId() {
        induction.restore(new Induction.Saved(Induction.Status.SKIPPED, 0, false));
        Map<String, Induction.Saved> saved = tours.saved();

        Tours loaded = new Tours(List.of(TestTours.induction(), TestTours.later()));
        loaded.restore(Map.of("induction", saved.get("induction")));

        assertEquals(Induction.Status.SKIPPED, loaded.get("induction").status());
        assertEquals(Induction.Status.NONE, loaded.get("later").status());
    }
}
