package spaceinc.wells;

import spaceinc.config.WellRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Wells becoming known, and their well-glass fields mined and regrowing. */
class WellsTest {
    private final WellRules rules = WellRules.get();

    private static GameState game(String systemId) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        return s;
    }

    @Test
    void aWellIsKnownOnceTheShipHasBeenThere() {
        GameState s = game("PROXIMA");
        assertFalse(s.wells.isKnown("PROXIMA"));

        s.wells.update(s, 0.1);

        assertTrue(s.wells.isKnown("PROXIMA"));
        assertTrue(s.statusMsg.startsWith("WELL FOUND"), s.statusMsg);
        assertFalse(s.wells.isKnown("RIGEL"));
    }

    @Test
    void aSystemWithoutAWellHasNone() {
        GameState s = game("VEGA");

        s.wells.update(s, 0.1);

        assertNull(s.wells.wellHere(s));
        assertTrue(s.wells.known().isEmpty());
    }

    @Test
    void theWellAndItsFieldAreTargets() {
        GameState s = game("RIGEL");

        TargetInfo well = s.wells.wellHere(s);
        TargetInfo field = s.wells.fieldHere(s);

        assertEquals("LIVING WELL · THE CHOIR USES IT", well.category);
        assertEquals(rules.in("RIGEL"), well.well);
        assertEquals("WELL_GLASS", field.deposits.get(0).ore.key);
        assertNotNull(field.takeUnit);
    }

    @Test
    void aFieldRunsOutAndGrowsBack() {
        GameState s = game("PROXIMA");
        GlassField field = s.wells.field("PROXIMA");
        int most = field.most();
        while (field.take()) {
            assertTrue(field.units() < most);
        }
        assertTrue(s.wells.fieldHere(s).deposits.isEmpty());

        s.wells.update(s, rules.glass().regrowSeconds() * 2.5);

        assertEquals(2, field.units());
    }

    @Test
    void aDroneMiningAFieldIsLinkedBackToIt() {
        GameState s = game("PROXIMA");
        Drone d = new Drone(s.nextDroneId++, DroneType.fromItemId("DRONE_MINING"), "PROXIMA", s.ship.position);
        d.assignMiningTarget(s.wells.fieldHere(s));
        d.takeTargetUnit = null;

        assertTrue(s.wells.relink(s, d));

        assertTrue(d.takeTargetUnit.getAsBoolean());
        assertEquals(rules.glass().units().get(WellRules.Kind.EMPTY) - 1, s.wells.field("PROXIMA").units());
    }

    @Test
    void aSaveKeepsWhatIsKnownTheHarmAndTheFields() {
        GameState s = game("PROXIMA");
        s.wells.update(s, 0.1);
        s.wells.harm(10);
        s.wells.field("PROXIMA").take();

        Wells back = new Wells(rules);
        back.restore(s.wells.saved());

        assertEquals(s.wells.saved(), back.saved());
        assertEquals(10, back.choirHarm());
    }

    @Test
    void anOlderSaveHasFullFields() {
        Wells back = new Wells(rules);
        back.restore(new Wells.Saved(List.of("NO_SUCH"), 0, Map.of()));

        assertTrue(back.known().isEmpty());
        assertEquals(back.field("RIGEL").most(), back.field("RIGEL").units());
    }
}
