package spaceinc.combat.allies;

import spaceinc.combat.defence.StructureDamageTest;
import spaceinc.combat.hostiles.DronePrey;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.hostiles.Prey;
import spaceinc.combat.hostiles.ShipPrey;
import spaceinc.combat.hostiles.StructurePrey;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guarding combat drones answer an attack on the player's drones and structures anywhere in the system. */
class CombatDroneResponseTest {
    private final GameState s = TestGames.sol();
    private final Drone fighter = DroneDamageTest.deploy(s, "DRONE_COMBAT", away(5f));

    private Vector3f away(float km) {
        return new Vector3f(s.ship.position).add(km, 0f, 0f);
    }

    private Hostile hunting(Vector3f at, Prey prey) {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, at);
        h.doing = Hostile.Doing.CHASE;
        h.prey = prey;
        return h;
    }

    private void runFor(float seconds) {
        for (float t = 0f; t < seconds; t += 0.05f) CombatDroneController.step(s, fighter, 0.05f);
    }

    @Test
    void aGuardWarpsToAMinerUnderAttackFarFromTheShip() {
        Drone miner = DroneDamageTest.deploy(s, "DRONE_MINING", away(400f));
        Hostile raider = hunting(away(410f), new DronePrey(miner));

        runFor(5f);

        assertEquals(Drone.State.ENGAGING, fighter.state);
        assertTrue(fighter.position.distance(raider.position) < 40f);
        assertTrue(raider.hitpoints.hullDamage() > 0.0);
    }

    @Test
    void aGuardGoesToAStructureUnderAttack() {
        PlayerStructure depot = StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, away(-600f));
        Hostile raider = hunting(away(-590f), new StructurePrey(depot));

        assertSame(raider, CombatDroneTargets.choose(s, fighter));
    }

    @Test
    void defendersOfTheMinersAlsoAnswerAStructureUnderAttack() {
        DroneDamageTest.deploy(s, "DRONE_MINING", away(20f));
        fighter.order = DroneOrder.DEFEND_MINERS;
        PlayerStructure depot = StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, away(-600f));
        Hostile raider = hunting(away(-590f), new StructurePrey(depot));

        assertSame(raider, CombatDroneTargets.choose(s, fighter));
    }

    @Test
    void aRaiderNearWhatItGuardsComesFirst() {
        Hostile atTheShip = hunting(away(30f), new ShipPrey(s.ship));
        Drone miner = DroneDamageTest.deploy(s, "DRONE_MINING", away(400f));
        hunting(away(410f), new DronePrey(miner));

        assertSame(atTheShip, CombatDroneTargets.choose(s, fighter));
    }

    @Test
    void ofTwoRaidsItTakesTheNearerOne() {
        Drone near = DroneDamageTest.deploy(s, "DRONE_MINING", away(200f));
        Drone far = DroneDamageTest.deploy(s, "DRONE_MINING", away(-700f));
        Hostile nearRaider = hunting(away(210f), new DronePrey(near));
        hunting(away(-710f), new DronePrey(far));

        assertSame(nearRaider, CombatDroneTargets.choose(s, fighter));
    }

    @Test
    void aRaiderWhosePreyIsGoneIsLeftAlone() {
        Drone miner = DroneDamageTest.deploy(s, "DRONE_MINING", away(400f));
        hunting(away(410f), new DronePrey(miner));
        s.deployedDrones.remove(miner);

        assertNull(CombatDroneTargets.choose(s, fighter));
    }

    @Test
    void stoppedDronesDoNotAnswer() {
        Drone miner = DroneDamageTest.deploy(s, "DRONE_MINING", away(400f));
        hunting(away(410f), new DronePrey(miner));
        fighter.order = DroneOrder.STOP;

        runFor(1f);

        assertEquals(Drone.State.FOLLOW_SHIP, fighter.state);
    }
}
