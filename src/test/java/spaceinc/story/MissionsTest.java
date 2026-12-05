package spaceinc.story;

import spaceinc.config.MissionRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.config.ItemCatalog;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Story missions: offered, taken now or later, run through goals, stages and choices, rewarded and saved. */
class MissionsTest {
    static final MissionRules TEST = MissionConfigs.test();

    private final GameState s = game();
    private final Missions missions = s.story.missions;

    private static GameState game() {
        GameState s = TestGames.sol();
        s.story.missions.use(TEST);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.story.comms.restore(java.util.Set.of());
        return s;
    }

    private void tick() {
        StoryEvents.update(s, 0.1f, false);
    }

    private Mission first() {
        return missions.get("FIRST");
    }

    private void takeFirst() {
        tick();
        missions.take(s, "FIRST");
    }

    private void giveCores(int units) {
        ShipInventory.ItemSpec cores = ItemCatalog.get().items.get("VOID_CORE");
        s.ship.inventory.addOrStack(cores, units);
    }

    private void atStation() {
        s.ship.position.set(s.starSystem.marketStations.get(0).position);
    }

    @Test
    void aMissionWithNoConditionsIsOfferedAtOnce() {
        tick();

        assertSame(first(), missions.shown());
        assertEquals(Mission.Status.OFFERED, first().status());
        assertEquals("A TEST OF THE MISSION ENGINE", first().objective());
    }

    @Test
    void noMissionIsOfferedWhileATourIsShowing() {
        s.story.induction.offer(s);

        tick();

        assertNull(missions.shown());
    }

    @Test
    void notNowPutsItInTheLogAndItCanBeTakenLater() {
        tick();
        missions.putOff();

        assertEquals(java.util.List.of(first()), missions.waiting());
        assertNull(missions.shown());
        tick();
        assertNull(missions.shown(), "a mission put off is not offered again");

        assertEquals("MISSION TAKEN: THE TEST", missions.take(s, "FIRST"));
        assertEquals(Mission.Status.RUNNING, first().status());
    }

    @Test
    void aGoalStepIsDoneWhenItsGoalIsMet() {
        takeFirst();
        assertEquals("GO TO VEGA", first().objective());

        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        tick();

        assertEquals(2, first().stepNumber());
        assertEquals("BRING VOID CORES TO SOL · 0 / 3", first().objective());
    }

    @Test
    void aDeliveryIsHandedInAtItsStationAndPays() {
        takeFirst();
        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        tick();
        s.jumpToSystem(s.galaxyMap.findById("SOL"));
        assertFalse(first().canDeliver(s));
        atStation();
        giveCores(3);
        long before = s.credits;

        assertTrue(first().canDeliver(s));
        missions.deliver(s);

        assertEquals(3, first().stepNumber());
        assertEquals(before + 1000, s.credits);
    }

    private void toChoice() {
        takeFirst();
        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        tick();
        s.jumpToSystem(s.galaxyMap.findById("SOL"));
        atStation();
        giveCores(3);
        missions.deliver(s);
    }

    @Test
    void aChoiceIsArmedByOneClickAndMadeByTheSecond() {
        toChoice();
        long before = s.credits;
        double federation = s.story.reputation.of("FEDERATION");

        assertTrue(missions.press(s, "PAY").contains("SURE?"));
        assertEquals("PAY", first().armed());
        assertEquals(Mission.Status.RUNNING, first().status());

        missions.press(s, "PAY");

        assertEquals("PAY", missions.choice("FIRST", "decide"));
        assertEquals(federation + 5, s.story.reputation.of("FEDERATION"), 1e-9);
        assertEquals(before - 2000 + 5000, s.credits, "the choice's cost, then the mission's reward");
    }

    @Test
    void armingAnotherOptionMovesTheArm() {
        toChoice();

        missions.press(s, "PAY");
        missions.press(s, "REFUSE");

        assertEquals("REFUSE", first().armed());
        assertNull(missions.choice("FIRST", "decide"));
    }

    @Test
    void finishingPaysItsReward() {
        toChoice();
        double holdouts = s.story.reputation.of("HOLDOUTS");

        missions.press(s, "REFUSE");
        missions.press(s, "REFUSE");

        assertTrue(missions.isDone("FIRST"));
        assertEquals(holdouts + 3, s.story.reputation.of("HOLDOUTS"), 1e-9);
        assertTrue(s.discoveries.archive.isUnlocked("severance_terms"));
        assertEquals(1, TestGames.count(s.ship.inventory, "BP_RAILGUN_MK2"));
        assertTrue(s.statusMsg.startsWith("MISSION COMPLETE: THE TEST"), s.statusMsg);
    }

    @Test
    void droppingPutsItBackToBeTakenFromTheStart() {
        takeFirst();
        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        tick();

        missions.drop(s);

        assertEquals(Mission.Status.WAITING, first().status());
        missions.take(s, "FIRST");
        assertEquals(1, first().stepNumber());
    }

    @Test
    void aMissionAfterAnotherWaitsForItAndItsTime() {
        toChoice();
        missions.press(s, "PAY");
        missions.press(s, "PAY");
        tick();
        assertEquals(Mission.Status.NONE, missions.get("SECOND").status());

        s.playClock.restore(s.playClock.seconds() + 61.0);
        tick();

        assertEquals(Mission.Status.OFFERED, missions.get("SECOND").status());
    }

    @Test
    void anEventGoalCanWaitForItsSubject() {
        Mission second = missions.get("SECOND");
        second.restore(new Mission.Saved(Mission.Status.RUNNING, 0, 0, -1.0));
        tick();

        StoryEvents.raise(s, StoryEvent.CAMPAIGN_WON, "RIGEL_LINE");
        tick();
        assertFalse(missions.isDone("SECOND"));

        StoryEvents.raise(s, StoryEvent.CAMPAIGN_WON, "LANTERN");
        tick();
        assertTrue(missions.isDone("SECOND"));
    }

    @Test
    void aSavedMissionComesBackAtItsStepWithItsProgress() {
        toChoice();
        Missions.Saved saved = missions.saved();

        GameState other = game();
        other.story.missions.restore(saved);
        StoryEvents.begin(other, StoryEvent.LOAD_GAME);
        StoryEvents.update(other, 0.1f, false);

        assertEquals(saved, other.story.missions.saved());
        assertEquals(3, other.story.missions.get("FIRST").stepNumber());
        assertEquals("PAY OR REFUSE", other.story.missions.get("FIRST").objective());
    }

    @Test
    void aDeliveryHalfDoneComesBackHalfDone() {
        takeFirst();
        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        tick();
        s.jumpToSystem(s.galaxyMap.findById("SOL"));
        atStation();
        giveCores(1);
        missions.deliver(s);

        Missions.Saved saved = missions.saved();
        assertEquals(1, saved.missions().get("FIRST").progress());

        GameState other = game();
        other.story.missions.restore(saved);
        StoryEvents.update(other, 0.1f, false);
        assertEquals("BRING VOID CORES TO SOL · 1 / 3", other.story.missions.get("FIRST").objective());
    }
}
