package spaceinc.drones;

import spaceinc.combat.allies.CombatDroneController;
import spaceinc.combat.allies.DroneDamageTest;
import spaceinc.combat.allies.DroneOrder;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.hostiles.ShipPrey;
import spaceinc.config.DroneCombatRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DroneWarpTest {
    private static final float DT = 0.05f;

    private final GameState s = TestGames.sol();

    private Vector3f away(float km) {
        return new Vector3f(s.ship.position).add(km, 0f, 0f);
    }

    private Drone drone(String itemId, float km) {
        return DroneDamageTest.deploy(s, itemId, away(km));
    }

    private static DroneCombatRules.Warp warp() {
        return DroneCombatRules.get().warp();
    }

    @Test
    void aCombatDroneWarpsToAFarGoalAtWarpSpeed() {
        Drone fighter = drone("DRONE_COMBAT", 0f);
        Vector3f before = new Vector3f(fighter.position);

        DroneWarp.fly(s, fighter, away(1000f), DT, 30f);

        assertTrue(fighter.warping);
        assertEquals(warp().speed() * DT, fighter.position.distance(before), 0.01);
    }

    @Test
    void aDroneThatCannotWarpGoesAtItsOwnSpeed() {
        Drone miner = drone("DRONE_MINING", 0f);
        Vector3f before = new Vector3f(miner.position);

        DroneWarp.fly(s, miner, away(1000f), DT, 16f);

        assertFalse(miner.warping);
        assertEquals(16f * DT, miner.position.distance(before), 0.01);
    }

    @Test
    void aNearGoalNeedsNoWarp() {
        Drone fighter = drone("DRONE_COMBAT", 0f);

        DroneWarp.fly(s, fighter, away((float) warp().fromKm() - 1f), DT, 30f);

        assertFalse(fighter.warping);
    }

    @Test
    void itDropsOutOfWarpCloseToAGoalThatIsStill() {
        Drone fighter = drone("DRONE_COMBAT", 0f);
        Vector3f goal = away(1000f);

        for (int i = 0; i < 200 && (i == 0 || fighter.warping); i++) DroneWarp.fly(s, fighter, goal, DT, 30f);

        assertFalse(fighter.warping);
        assertTrue(fighter.position.distance(goal) <= warp().dropKm());
    }

    @Test
    void itStaysInWarpWhileTheGoalRacesAway() {
        Drone fighter = drone("DRONE_COMBAT", 0f);
        Vector3f goal = away(100f);
        for (int i = 0; i < 60; i++) {
            goal.x += 400f * DT;
            DroneWarp.fly(s, fighter, goal, DT, 30f);
        }

        assertTrue(fighter.warping);
        assertTrue(fighter.position.distance(goal) <= warp().dropKm());
    }

    @Test
    void aGuardKeepsUpWithTheShipUnderWarp() {
        Drone fighter = drone("DRONE_COMBAT", 5f);
        for (int i = 0; i < 100; i++) {
            s.ship.position.x += 500f * DT;
            CombatDroneController.step(s, fighter, DT);
        }

        assertTrue(fighter.position.distance(s.ship.position) < warp().fromKm());
    }

    @Test
    void itWarpsToAFarRaiderItWasToldToAttackAndHoldsFireOnTheWay() {
        Drone fighter = drone("DRONE_COMBAT", 5f);
        Hostile raider = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(2000f));
        raider.doing = Hostile.Doing.CHASE;
        raider.prey = new ShipPrey(s.ship);
        fighter.order = DroneOrder.ATTACK_TARGET;
        fighter.attackTarget = raider;

        CombatDroneController.step(s, fighter, DT);
        assertTrue(fighter.warping);
        assertEquals(0.0, raider.hitpoints.hullDamage() + raider.hitpoints.shieldDamage(), 1e-9);

        for (int i = 0; i < 200; i++) CombatDroneController.step(s, fighter, DT);
        assertFalse(fighter.warping);
        assertTrue(fighter.position.distance(raider.position) < DroneCombatRules.get().gun().weapon().range());
    }
}
