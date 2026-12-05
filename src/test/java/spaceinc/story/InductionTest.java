package spaceinc.story;

import spaceinc.config.CommsRules;
import spaceinc.config.InductionRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER's induction tour, with the steps and lines of config/induction.yaml. */
class InductionTest {
    private static final InductionRules RULES = InductionRules.get();

    private final GameState s = TestGames.sol();
    private final Induction tour = s.story.induction;

    /** Shows everything waiting on the comms card. @return the files of the lines said, in order */
    private List<String> said() {
        for (int i = 0; i < 30; i++) s.story.comms.update(100.0, 0.0);
        return s.story.log.newestFirst().reversed().stream()
            .map(m -> m.resource().substring(m.resource().lastIndexOf('/') + 1).replace(".mp3", "")).toList();
    }

    private static int index(String id) {
        for (int i = 0; i < RULES.steps().size(); i++) {
            if (RULES.steps().get(i).id().equals(id)) return i;
        }
        throw new AssertionError("No step " + id);
    }

    private static InductionRules.Step step(String id) {
        return RULES.steps().get(index(id));
    }

    /** The tour as a loaded game would have it, on the step with this id. */
    private void runningAt(String id) {
        tour.restore(new Induction.Saved(Induction.Status.RUNNING, index(id), false));
    }

    private static String file(CommsRules.Line line) {
        return line.file();
    }

    @Test
    void aNewGameIsOfferedTheTourAndTakingItStartsAtTheFirstStep() {
        tour.offer(s);
        assertEquals(Induction.Status.OFFERED, tour.status());
        assertNull(tour.current());

        tour.take(s);

        assertEquals(Induction.Status.RUNNING, tour.status());
        assertEquals(1, tour.stepNumber());
        assertEquals(RULES.steps().size(), tour.stepCount());
        assertEquals(List.of(file(RULES.lines().offer()), file(RULES.steps().get(0).start())), said());
    }

    @Test
    void aStepIsDoneWhenItsGoalIsMetAndTheNextBeginsAfterAPause() {
        tour.take(s);
        s.ship.position.add(3f, 0f, 0f);

        tour.update(s, 0.1);
        assertEquals(2, tour.stepNumber());
        tour.update(s, RULES.pauseSeconds() * 0.5);
        assertEquals(List.of(file(step("FLY").start()), file(step("FLY").done())), said());

        tour.update(s, RULES.pauseSeconds());
        assertEquals(file(step("AFTERBURNER").start()), said().getLast());
    }

    @Test
    void aStepAlreadyDoneIsPassedWithAWord() {
        s.inventoryOpen = true;
        runningAt("CARGO_OPEN");

        tour.update(s, 0.1);

        assertEquals(List.of(file(RULES.lines().already().get(0))), said());
        assertEquals(index("CARGO_OPEN") + 2, tour.stepNumber());
    }

    @Test
    void aStepNotDoneIsNudgedOnce() {
        tour.take(s);
        tour.update(s, RULES.nudgeSeconds() + 1.0);
        tour.update(s, RULES.nudgeSeconds() * 3.0);

        assertEquals(List.of(file(step("FLY").start()), file(step("FLY").nudge())), said());
        assertEquals(1, tour.stepNumber());
    }

    @Test
    void aSlowStepWaitsLongerBeforeItsNudge() {
        runningAt("ARRIVE");
        double wait = step("ARRIVE").nudgeSeconds();
        tour.update(s, 0.1);
        tour.update(s, RULES.nudgeSeconds() + 1.0);
        assertEquals(List.of(file(step("ARRIVE").start())), said());

        tour.update(s, wait);

        assertTrue(wait > RULES.nudgeSeconds());
        assertEquals(file(step("ARRIVE").nudge()), said().getLast());
    }

    @Test
    void aStepWaitingForAnEventIsDoneWhenItIsRaised() {
        runningAt("HANGAR_STORE");
        tour.update(s, 0.1);
        tour.update(s, 0.1);
        assertEquals(index("HANGAR_STORE") + 1, tour.stepNumber());

        tour.heard(StoryEvent.HANGAR_STORED, null);
        tour.update(s, 0.1);

        assertEquals(index("HANGAR_STORE") + 2, tour.stepNumber());
        assertEquals(file(step("HANGAR_STORE").done()), said().getLast());
    }

    @Test
    void theLastStepLeavesHomeworkThatEndsWithAFinishedStructure() {
        runningAt("FITTING");
        tour.update(s, 0.1);
        s.fittingOpen = true;
        tour.update(s, 0.1);

        assertEquals(Induction.Status.HOMEWORK, tour.status());
        assertEquals(file(RULES.lines().graduate()), said().getLast());
        tour.heard(StoryEvent.ITEM_SOLD, null);
        tour.update(s, 0.1);
        assertEquals(Induction.Status.HOMEWORK, tour.status());

        tour.heard(StoryEvent.STRUCTURE_COMPLETE, null);
        tour.update(s, 0.1);
        assertEquals(Induction.Status.DONE, tour.status());
    }

    @Test
    void theHomeworkCanBePutAway() {
        runningAt("FITTING");
        s.fittingOpen = true;
        tour.update(s, 0.1);

        tour.dismiss();

        assertEquals(Induction.Status.DONE, tour.status());
    }

    @Test
    void theTourCanBeSkippedAtAnyStepButOnlyOnce() {
        tour.take(s);
        tour.skip(s);
        tour.skip(s);

        assertEquals(Induction.Status.SKIPPED, tour.status());
        assertEquals(List.of(file(step("FLY").start()), file(RULES.lines().skip())), said());
    }

    @Test
    void finishedHomeworkIsNotSkipped() {
        runningAt("FITTING");
        s.fittingOpen = true;
        tour.update(s, 0.1);

        tour.skip(s);

        assertEquals(Induction.Status.HOMEWORK, tour.status());
    }

    @Test
    void aReplayStartsAgainFromTheFirstStep() {
        tour.take(s);
        tour.skip(s);

        tour.take(s);

        assertEquals(Induction.Status.RUNNING, tour.status());
        assertEquals(1, tour.stepNumber());
    }

    @Test
    void lowAirDuringTheTourIsToppedUpOnce() {
        tour.take(s);
        emptyOxygen();

        tour.update(s, 0.1);
        assertEquals(RULES.reserveUnits(), oxygen());
        assertEquals(file(RULES.lines().airReserve()), said().getLast());

        emptyOxygen();
        tour.update(s, 0.1);
        assertEquals(0, oxygen());
    }

    @Test
    void noAirIsGivenWhenTheTourIsNotRunning() {
        emptyOxygen();

        tour.update(s, 0.1);

        assertEquals(0, oxygen());
    }

    @Test
    void aSavedTourResumesAtItsStepWhenTheGameIsLoaded() {
        runningAt("ORE");
        Story.Saved saved = s.story.saved();
        GameState loaded = TestGames.sol();
        loaded.story.restore(saved);

        StoryEvents.begin(loaded, StoryEvent.LOAD_GAME);

        Induction resumed = loaded.story.induction;
        assertEquals(Induction.Status.RUNNING, resumed.status());
        assertEquals(step("ORE"), resumed.current());
        for (int i = 0; i < 30; i++) loaded.story.comms.update(100.0, 0.0);
        List<String> heard = loaded.story.log.newestFirst().stream().map(CommsMessage::text).toList();
        assertTrue(heard.contains(RULES.lines().resume().text()));
        assertFalse(heard.contains(RULES.lines().offer().text()));
    }

    @Test
    void aSaveKeepsTheStepAndTheReserve() {
        tour.restore(new Induction.Saved(Induction.Status.RUNNING, 5, true));

        assertEquals(new Induction.Saved(Induction.Status.RUNNING, 5, true), tour.saved());
    }

    @Test
    void aSavedStepPastTheEndIsKeptInRange() {
        tour.restore(new Induction.Saved(Induction.Status.RUNNING, 999, false));

        assertEquals(RULES.steps().size(), tour.stepNumber());
        assertFalse(tour.saved().reserveUsed());
    }

    private String oxygenId() {
        return ItemCatalog.get().survival.fuelItem(ShipTanks.Tank.OXYGEN);
    }

    private int oxygen() {
        return TestGames.count(s.ship.inventory, oxygenId());
    }

    private void emptyOxygen() {
        for (ShipInventory.CargoItem item : List.copyOf(s.ship.inventory.items)) {
            if (item.id.equals(oxygenId())) s.ship.inventory.removeUnits(item, item.count);
        }
    }
}
