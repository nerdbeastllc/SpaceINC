package spaceinc.structures;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerStructureTest {
    private static final String BEAM = "SUB_STRUCTURAL_BEAM";

    private PlayerStructure depot;

    @BeforeEach
    void newStructure() {
        depot = new PlayerStructure("PSTRUCT_1", "SOL", StructureType.STORAGE_DEPOT, new Vector3f(1f, 0f, 2f));
    }

    private void deliverEverything() {
        depot.type.cost.forEach(depot::deliver);
    }

    @Test
    void aNewStructureIsUnbuilt() {
        assertTrue(depot.proto);
        assertEquals(180, depot.totalRequired());
        assertEquals(0, depot.totalDelivered());
        assertEquals(0f, depot.completionFraction());
    }

    @Test
    void deliveriesCountTowardsCompletion() {
        depot.deliver(BEAM, 45);

        assertEquals(0.25f, depot.completionFraction(), 0.0001f);
        assertEquals(15, depot.remainingFor(BEAM));
    }

    @Test
    void noMoreThanTheCostIsAccepted() {
        depot.deliver(BEAM, 500);

        assertEquals(Map.of(BEAM, 60), depot.delivered);
        assertEquals(0, depot.remainingFor(BEAM));
    }

    @Test
    void uselessDeliveriesChangeNothing() {
        depot.deliver("SUB_SHIELD_COIL", 5);
        depot.deliver(BEAM, 0);
        depot.deliver(BEAM, -3);

        assertTrue(depot.delivered.isEmpty());
        assertEquals(0, depot.remainingFor("SUB_SHIELD_COIL"));
    }

    @Test
    void anExcessInTheRecordDoesNotCountTwice() {
        depot.delivered.put(BEAM, 100);

        assertEquals(60, depot.totalDelivered());
        assertEquals(0, depot.remainingFor(BEAM));
    }

    @Test
    void theNextNeededPartFollowsTheCostOrder() {
        assertEquals(BEAM, depot.nextNeededItemId());

        depot.deliver(BEAM, 60);

        assertEquals("SUB_HULL_PLATE", depot.nextNeededItemId());
    }

    @Test
    void theStructureBecomesOperationalWithTheLastPart() {
        deliverEverything();

        assertFalse(depot.proto);
        assertEquals(1f, depot.completionFraction());
        assertNull(depot.nextNeededItemId());
    }

    @Test
    void anOperationalStructureTakesNoMoreParts() {
        depot.proto = false;

        depot.deliver(BEAM, 5);

        assertTrue(depot.delivered.isEmpty());
    }

    @Test
    void itHasStorageOfItsOwn() {
        assertTrue(depot.inventory.items.isEmpty());
        assertEquals(500_000.0, depot.inventory.maxMassKg);
    }
}
