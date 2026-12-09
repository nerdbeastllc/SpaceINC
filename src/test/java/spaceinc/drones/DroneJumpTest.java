package spaceinc.drones;

import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.combat.allies.DroneOrder;
import spaceinc.combat.hostiles.Prey;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.DroneCombatRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Combat drones jump with the ship. */
class DroneJumpTest {
    private final GameState s = TestGames.sol();

    private Drone deploy(String itemId, float km) {
        return DroneDamageTest.deploy(s, itemId, new Vector3f(s.ship.position).add(km, 0f, 0f));
    }

    private void jump() {
        s.jumpToSystem(s.galaxyMap.findById("SIRIUS"));
    }

    @Test
    void aGuardComesThroughTheJumpBesideTheShip() {
        Drone fighter = deploy("DRONE_COMBAT", 300f);

        jump();

        assertEquals("SIRIUS", fighter.systemId);
        float guard = (float) DroneCombatRules.get().ranges().guardRadius();
        assertEquals(guard, fighter.position.distance(s.ship.position), 0.5f);
        assertFalse(fighter.warping);
    }

    @Test
    void stoppedAndAttackingDronesComeToo() {
        Drone stopped = deploy("DRONE_COMBAT", 10f);
        stopped.order = DroneOrder.STOP;
        Drone attacking = deploy("DRONE_COMBAT", 10f);
        attacking.order = DroneOrder.ATTACK_TARGET;

        jump();

        assertEquals("SIRIUS", stopped.systemId);
        assertEquals("SIRIUS", attacking.systemId);
    }

    @Test
    void defendersOfTheMinersStayWithThem() {
        Drone fighter = deploy("DRONE_COMBAT", 10f);
        fighter.order = DroneOrder.DEFEND_MINERS;

        jump();

        assertEquals("SOL", fighter.systemId);
    }

    @Test
    void aKnockedOutDroneStaysWhereItFell() {
        Drone fighter = deploy("DRONE_COMBAT", 10f);
        WeaponSpec gun = ItemCatalog.get().weapons.get("MOD_AUTOCANNON");
        while (!fighter.isKnockedOut()) spaceinc.combat.allies.DroneDamage.takeHit(s, fighter, new Prey.Strike(gun, 1000.0));

        jump();

        assertEquals("SOL", fighter.systemId);
    }

    @Test
    void dronesThatCannotWarpStayBehind() {
        Drone miner = deploy("DRONE_MINING", 10f);

        jump();

        assertEquals("SOL", miner.systemId);
    }

    @Test
    void onlyDronesInTheSystemLeftGoAlong() {
        Drone fighter = deploy("DRONE_COMBAT", 10f);
        fighter.systemId = "VEGA";

        jump();

        assertEquals("VEGA", fighter.systemId);
        assertTrue(s.deployedDrones.contains(fighter));
    }
}
