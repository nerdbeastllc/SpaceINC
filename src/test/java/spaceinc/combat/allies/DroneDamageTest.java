package spaceinc.combat.allies;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.hostiles.DronePrey;
import spaceinc.combat.hostiles.HostileBrain;
import spaceinc.combat.hostiles.Prey;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.game.Simulation;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DroneDamageTest {
    private static final WeaponSpec AUTOCANNON = ItemCatalog.get().weapons.get("MOD_AUTOCANNON");

    public static Drone deploy(GameState s, String itemId, Vector3f at) {
        Drone d = new Drone(s.nextDroneId++, DroneType.fromItemId(itemId), s.currentSystemId, at);
        s.deployedDrones.add(d);
        return d;
    }

    private static Prey.Strike hit(double damage) {
        return new Prey.Strike(AUTOCANNON, damage);
    }

    private static Vector3f away(GameState s, float km) {
        return new Vector3f(s.ship.position).add(km, 0f, 0f);
    }

    @Test
    void eachKindOfDroneHasItsOwnHull() {
        GameState s = TestGames.sol();
        assertEquals(200.0, deploy(s, "DRONE_MINING", away(s, 30f)).capacity().hull());
        Drone fighter = deploy(s, "DRONE_COMBAT", away(s, 30f));
        assertEquals(new Hitpoints.Capacity(200.0, 500.0), fighter.capacity());
    }

    @Test
    void aHitWearsTheHullDown() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));

        assertFalse(DroneDamage.takeHit(s, d, hit(50.0)));

        assertTrue(d.hitpoints.hullDamage() > 0.0);
        assertFalse(d.isKnockedOut());
    }

    @Test
    void aCombatDronesShieldTakesTheFirstHits() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_COMBAT", away(s, 30f));

        assertTrue(DroneDamage.takeHit(s, d, hit(50.0)));

        assertEquals(0.0, d.hitpoints.hullDamage());
    }

    @Test
    void inASafeSystemADroneWithNoHullIsDisabledAndDrifts() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        d.targetName = "MARS";
        d.cargoHold.put(MineralRegistry.requireOre("HEMATITE"), 3);

        DroneDamage.takeHit(s, d, hit(10_000.0));

        assertEquals(Drone.State.DISABLED, d.state);
        assertTrue(s.deployedDrones.contains(d));
        assertNull(d.targetName);
        assertEquals(3, d.getTotalCargoCount());
        Vector3f before = new Vector3f(d.position);
        DroneDamage.step(s, d, 1f);
        assertTrue(d.position.distance(before) > 0.5f);
    }

    @Test
    void inADangerousSystemADroneWithNoHullIsDestroyed() {
        GameState s = TestGames.in("EPSILON");
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        s.selectedTarget = TargetInfo.forDrone(d);

        DroneDamage.takeHit(s, d, hit(10_000.0));

        assertFalse(s.deployedDrones.contains(d));
        assertNull(s.selectedTarget);
        assertTrue(s.statusMsg.endsWith("DESTROYED"), s.statusMsg);
    }

    @Test
    void flyingCloseTakesADisabledDroneInTow() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        DroneDamage.knockOut(s, d);
        d.drift.zero();

        DroneDamage.step(s, d, 0.1f);
        assertEquals(Drone.State.DISABLED, d.state);

        s.ship.position.set(d.position).add(3f, 0f, 0f);
        DroneDamage.step(s, d, 0.1f);
        assertEquals(Drone.State.IN_TOW, d.state);
        assertTrue(d.isHeadingToShip());
    }

    @Test
    void aKnockedOutDroneTakesNoOrdersAndRecallingItFliesTheShipOverToTowIt() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        DroneDamage.knockOut(s, d);
        d.drift.zero();

        assertFalse(FleetCommand.isCommandable(s, d));
        FleetCommand.recallAll(s);
        assertEquals(Drone.State.DISABLED, d.state);

        FleetCommand.recall(s, d);
        assertTrue(s.ship.autopilot.isActive());
        assertTrue(s.statusMsg.contains("TO TAKE IT IN TOW"), s.statusMsg);
        for (int i = 0; i < 1200 && d.state == Drone.State.DISABLED; i++) Simulation.frame(s, key -> false, 0.05f);

        assertEquals(Drone.State.IN_TOW, d.state);
        assertFalse(s.ship.autopilot.isActive(), "the autopilot lets go once the drone is in tow");
    }

    @Test
    void aDroneInTowStillCannotBeRecalled() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        DroneDamage.knockOut(s, d);
        d.state = Drone.State.IN_TOW;

        FleetCommand.recall(s, d);

        assertEquals(Drone.State.IN_TOW, d.state);
        assertTrue(s.statusMsg.contains("NEEDS REPAIR"), s.statusMsg);
    }

    @Test
    void hostilesLeaveAKnockedOutDroneAlone() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        DroneDamage.knockOut(s, d);

        assertTrue(new DronePrey(d).isGone(s));
        assertNull(HostileBrain.nearestDrone(s, s.ship.position));
    }

    @Test
    void repairingADroneInTowBringsItBackToWork() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_MINING", away(s, 30f));
        DroneDamage.knockOut(s, d);
        d.state = Drone.State.IN_TOW;

        DroneDamage.repair(d, 50.0);
        assertEquals(Drone.State.IN_TOW, d.state);

        DroneDamage.repair(d, 1_000.0);
        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
        assertEquals(0.0, d.hitpoints.hullDamage());
    }

    @Test
    void aCombatDronesShieldRechargesAfterAWhile() {
        GameState s = TestGames.sol();
        Drone d = deploy(s, "DRONE_COMBAT", away(s, 30f));
        DroneDamage.takeHit(s, d, hit(100.0));
        double hit = d.hitpoints.shieldDamage();

        for (int i = 0; i < 100; i++) DroneDamage.step(s, d, 0.1f);

        assertTrue(d.hitpoints.shieldDamage() < hit);
    }
}
