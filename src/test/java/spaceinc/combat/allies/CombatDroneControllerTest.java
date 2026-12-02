package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.hostiles.ShipPrey;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.fleet.FleetButton;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatDroneControllerTest {
    private final GameState s = TestGames.sol();
    private final Drone fighter = DroneDamageTest.deploy(s, "DRONE_COMBAT", away(5f));

    private Vector3f away(float km) {
        return new Vector3f(s.ship.position).add(km, 0f, 0f);
    }

    private Hostile hunting(Vector3f at) {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, at);
        h.doing = Hostile.Doing.CHASE;
        h.prey = new ShipPrey(s.ship);
        return h;
    }

    private void runFor(float seconds) {
        for (float t = 0f; t < seconds; t += 0.05f) CombatDroneController.step(s, fighter, 0.05f);
    }

    @Test
    void withNothingToFightItGuardsTheShip() {
        runFor(10f);

        assertEquals(Drone.State.GUARDING, fighter.state);
        float guard = (float) DroneCombatRules.get().ranges().guardRadius();
        assertEquals(guard, fighter.position.distance(s.ship.position), 2f);
    }

    @Test
    void aGuardGoesAfterARaiderHuntingTheShipAndHurtsIt() {
        Hostile raider = hunting(away(30f));

        runFor(5f);

        assertEquals(Drone.State.ENGAGING, fighter.state);
        assertTrue(raider.hitpoints.hullDamage() > 0.0);
    }

    @Test
    void dronesShootingAHostileDoNotCountAsTheShipShootingIt() {
        Hostile raider = hunting(away(30f));

        runFor(5f);

        assertTrue(raider.alliedHits > 0);
        assertFalse(raider.isProvoked());
    }

    @Test
    void aRaiderOutsideTheGuardsReachIsLeftAlone() {
        hunting(away(150f));

        runFor(1f);

        assertEquals(Drone.State.GUARDING, fighter.state);
    }

    @Test
    void attackOrdersGoAfterTheLockedTarget() {
        Hostile raider = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(30f));
        s.combat.lock.lock(raider);

        FleetCommand.fight(s, DroneOrder.ATTACK_TARGET);

        assertEquals(DroneOrder.ATTACK_TARGET, fighter.order);
        assertSame(raider, CombatDroneTargets.choose(s, fighter));
    }

    @Test
    void anAttackOrderNeedsATarget() {
        FleetCommand.fight(s, DroneOrder.ATTACK_TARGET);

        assertEquals(DroneOrder.GUARD_SHIP, fighter.order);
        assertEquals("LOCK A TARGET FIRST [T]", s.statusMsg);
    }

    @Test
    void anAttackWhoseTargetIsGoneFallsBackToGuarding() {
        Hostile raider = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(30f));
        fighter.order = DroneOrder.ATTACK_TARGET;
        fighter.attackTarget = raider;
        s.combat.hostiles.clear();

        assertNull(CombatDroneTargets.choose(s, fighter));

        assertEquals(DroneOrder.GUARD_SHIP, fighter.order);
        assertNull(fighter.attackTarget);
    }

    @Test
    void defendersStayWithTheMiners() {
        Drone miner = DroneDamageTest.deploy(s, "DRONE_MINING", away(100f));
        fighter.order = DroneOrder.DEFEND_MINERS;

        assertEquals(0f, CombatDroneTargets.anchor(s, fighter).distance(miner.position), 1e-4f);
    }

    @Test
    void stoppedDronesFollowTheShipAndHoldFire() {
        hunting(away(30f));
        FleetCommand.stop(s);

        assertFalse(CombatDroneController.step(s, fighter, 0.05f));

        assertEquals(DroneOrder.STOP, fighter.order);
        assertEquals(Drone.State.FOLLOW_SHIP, fighter.state);
    }

    @Test
    void theFightButtonsNeedACombatDrone() {
        assertTrue(FleetButton.Fight.GUARD.isAvailable(s));
        assertFalse(FleetButton.Fight.ATTACK.isAvailable(s));

        s.deployedDrones.remove(fighter);
        assertFalse(FleetButton.Fight.GUARD.isAvailable(s));
    }
}
