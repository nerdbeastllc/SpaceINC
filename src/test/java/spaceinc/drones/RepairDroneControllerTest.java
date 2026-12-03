package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairDroneControllerTest {
    private final GameState s = TestGames.sol();
    private Drone repairer;

    @BeforeEach
    void deployARepairDrone() {
        repairer = AutomationKit.drone(s, "REPAIR");
    }

    private Drone damagedMiner(float km, double hullDamage) {
        Drone d = AutomationKit.drone(s, "MINING");
        d.position.set(s.ship.position).add(km, 0f, 0f);
        d.hitpoints.restore(0.0, hullDamage);
        return d;
    }

    private PlayerStructure damagedStructure(float km, double hullDamage) {
        PlayerStructure ps = AutomationKit.structure(s, StructureType.STORAGE_DEPOT, km);
        ps.proto = false;
        ps.hitpoints.restore(0.0, hullDamage);
        return ps;
    }

    @Test
    void theRepairDroneIsItsOwnType() {
        assertTrue(repairer.type.canRepair);
        assertFalse(repairer.type.canMine || repairer.type.canBuild || repairer.type.canHaul || repairer.type.canCombat);
    }

    @Test
    void withNothingToMendItKeepsByTheShip() {
        assertFalse(RepairDroneController.step(s, repairer, 0.1f));

        assertEquals(Drone.State.FOLLOW_SHIP, repairer.state);
    }

    @Test
    void itGoesOfItsOwnAccordToADamagedDroneAndMendsItWhole() {
        Drone miner = damagedMiner(30f, 100.0);

        AutomationKit.fly(s, 0.1);
        assertEquals(Drone.State.REPAIRING, repairer.state);

        assertTrue(AutomationKit.flyUntil(s, 30.0, () -> miner.hitpoints.hullDamage() <= 0.0));
        AutomationKit.fly(s, 0.1);
        assertEquals(Drone.State.FOLLOW_SHIP, repairer.state);
    }

    @Test
    void aDisabledDroneMendedWholeIsBackInAction() {
        Drone miner = damagedMiner(60f, 200.0);
        miner.state = Drone.State.DISABLED;

        assertTrue(AutomationKit.flyUntil(s, 40.0, () -> miner.state == Drone.State.FOLLOW_SHIP));
        assertEquals(0.0, miner.hitpoints.hullDamage());
    }

    @Test
    void aDamagedStructureIsMendedAndBroughtBackOnline() {
        PlayerStructure depot = damagedStructure(40f, 300.0);
        depot.offline = true;
        depot.repairRemaining.put("SUB_HULL_PLATE", 4);

        assertTrue(AutomationKit.flyUntil(s, 40.0, () -> depot.hitpoints.hullDamage() <= 0.0));

        assertFalse(depot.offline);
        assertTrue(depot.repairRemaining.isEmpty());
    }

    @Test
    void theNearestPatientComesFirst() {
        damagedMiner(80f, 50.0);
        Drone near = damagedMiner(20f, 50.0);

        assertEquals("MINING DRONE #" + near.id, RepairDroneController.nearest(s, repairer).name());
    }

    @Test
    void structuresUnderConstructionAndDronesElsewhereAreLeftAlone() {
        PlayerStructure proto = damagedStructure(20f, 100.0);
        proto.proto = true;
        Drone away = new Drone(s.nextDroneId++, DroneType.find("MINING"), "VEGA", new Vector3f());
        away.hitpoints.restore(0.0, 100.0);
        s.deployedDrones.add(away);

        assertNull(RepairDroneController.nearest(s, repairer));
    }

    @Test
    void itWorksFromBesideWhatItMends() {
        Drone miner = damagedMiner(30f, 150.0);
        RepairDroneController.Patient patient = RepairDroneController.nearest(s, repairer);

        Vector3f spot = RepairDroneController.beside(repairer, patient, 3f);

        assertEquals(3f, spot.distance(miner.position), 1e-4f);
        assertSame(miner.position, patient.position());
    }
}
