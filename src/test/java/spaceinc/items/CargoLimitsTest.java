package spaceinc.items;

import spaceinc.drones.DroneType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CargoLimitsTest {
    /** 0.2 kg and 0.1 m3 a unit. */
    private static final ShipInventory.ItemSpec IRON = AutomationKit.item("EL_FE");

    @Test
    void massCanBeWhatRunsOut() {
        assertEquals(5, CargoLimits.unitsThatFit(IRON, 1.0, 100.0, 50));
    }

    @Test
    void volumeCanBeWhatRunsOut() {
        assertEquals(3, CargoLimits.unitsThatFit(IRON, 100.0, 0.3, 50));
    }

    @Test
    void neverMoreThanWanted() {
        assertEquals(7, CargoLimits.unitsThatFit(IRON, 100.0, 100.0, 7));
    }

    @Test
    void noRoomMeansNone() {
        assertEquals(0, CargoLimits.unitsThatFit(IRON, -2.0, 100.0, 7));
    }

    @Test
    void somethingWeightlessIsLimitedOnlyByWhatIsWanted() {
        ShipInventory.ItemSpec ghost = new ShipInventory.ItemSpec("GHOST", "GHOST", "GH", "JUNK", true, 0.0, 0.0);

        assertEquals(9, CargoLimits.unitsThatFit(ghost, 0.0, 0.0, 9));
    }

    @Test
    void aFullInventoryTakesNothing() {
        ShipInventory inv = AutomationKit.roomy(new ShipInventory(1000.0, 1000.0, false));
        TestGames.give(inv, "EL_FE", 10);
        AutomationKit.fill(inv);

        assertEquals(0, CargoLimits.unitsThatFit(inv, IRON, 5));
    }

    @Test
    void aHoldCountsWhatIsAlreadyAboard() {
        Map<String, Integer> aboard = Map.of("EL_FE", 3);

        assertEquals(2, CargoLimits.unitsThatFit(new DroneType.Hold(1.0, 100.0), aboard, IRON, 50));
    }

    @Test
    void theHoldIsDescribedForThePlayer() {
        DroneType.Hold hold = new DroneType.Hold(400.0, 200.0);
        Map<String, Integer> aboard = new LinkedHashMap<>();

        assertEquals("EMPTY (0/400 KG)", CargoLimits.describeHold(aboard, hold));
        aboard.put("EL_FE", 50);
        aboard.put("EL_TI", 5);
        assertEquals("50X IRON (+1 MORE) - 11/400 KG", CargoLimits.describeHold(aboard, hold));
    }
}
