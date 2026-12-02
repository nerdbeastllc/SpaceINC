package spaceinc.combat.defence;

import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructureRepairsTest {
    private final GameState s = TestGames.sol();
    private final PlayerStructure depot = StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, new Vector3f());

    @Test
    void aStructureWithNoHullNeedsAQuarterOfItsMaterials() {
        depot.hitpoints.restore(0.0, 5000.0);

        assertTrue(StructureRepairs.plan(depot));

        // STRUCTURAL_BEAM 60, HULL_PLATE 60, DECK_PLATING 40, WIRE_HARNESS 20
        assertEquals(Map.of("SUB_STRUCTURAL_BEAM", 15, "SUB_HULL_PLATE", 15, "SUB_DECK_PLATING", 10,
            "SUB_WIRE_HARNESS", 5), depot.repairRemaining);
        assertEquals(45, StructureRepairs.partsLeft(depot));
        assertEquals(45, StructureRepairs.fullRepairParts(depot));
    }

    @Test
    void lighterDamageNeedsFewerParts() {
        depot.hitpoints.restore(0.0, 1000.0);

        StructureRepairs.plan(depot);

        assertEquals(Map.of("SUB_STRUCTURAL_BEAM", 3, "SUB_HULL_PLATE", 3, "SUB_DECK_PLATING", 2,
            "SUB_WIRE_HARNESS", 1), depot.repairRemaining);
    }

    @Test
    void anUndamagedStructureNeedsNothing() {
        assertFalse(StructureRepairs.plan(depot));
        assertFalse(depot.needsParts());
    }

    @Test
    void eachPartMendsASliceOfTheHull() {
        depot.hitpoints.restore(0.0, 5000.0);
        depot.offline = true;
        StructureRepairs.plan(depot);

        depot.deliver("SUB_HULL_PLATE", 9);

        assertEquals(9 * 5000.0 / 45, depot.hitpoints.hull(depot.capacity()), 1e-6);
        assertEquals(6, depot.remainingFor("SUB_HULL_PLATE"));
        assertTrue(depot.offline);
    }

    @Test
    void theLastPartBringsItBackOnline() {
        depot.hitpoints.restore(0.0, 5000.0);
        depot.offline = true;
        StructureRepairs.plan(depot);

        for (String part : Map.copyOf(depot.repairRemaining).keySet()) depot.deliver(part, 99);

        assertFalse(depot.offline);
        assertFalse(depot.needsParts());
        assertEquals(0.0, depot.hitpoints.hullDamage(), 1e-9);
    }

    @Test
    void partsTheRepairDoesNotNeedAreRefused() {
        depot.hitpoints.restore(0.0, 1000.0);
        StructureRepairs.plan(depot);

        depot.deliver("SUB_COMPUTER_CORE", 5);

        assertEquals(1000.0, depot.hitpoints.hullDamage(), 1e-9);
    }

    @Test
    void aStructureUnderConstructionStillTakesItsBuildParts() {
        PlayerStructure unfinished = new PlayerStructure("P9", "SOL", StructureType.STORAGE_DEPOT, new Vector3f());

        unfinished.deliver("SUB_HULL_PLATE", 10);

        assertEquals(50, unfinished.remainingFor("SUB_HULL_PLATE"));
        assertTrue(unfinished.needsParts());
    }

    @Test
    void assigningBuildersWithNothingToMendSaysSo() {
        StructureRepairs.assignBuilders(s, depot);

        assertEquals("ORBITAL STORAGE DEPOT NEEDS NO REPAIR", s.statusMsg);
    }

    @Test
    void assignedBuildersSetOffToFetchParts() {
        depot.hitpoints.restore(0.0, 1000.0);
        Drone builder = DroneDamageTest.deploy(s, "DRONE_BUILDER", new Vector3f(5f, 0f, 0f));

        StructureRepairs.assignBuilders(s, depot);

        assertEquals(depot.id, builder.buildStructureId);
        assertEquals(Drone.State.TRANSIT_TO_SUPPLY, builder.state);
    }
}
