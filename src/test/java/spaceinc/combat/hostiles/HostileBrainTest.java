package spaceinc.combat.hostiles;

import spaceinc.config.CombatRules;
import spaceinc.config.HostileRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.ship.SurvivalController;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class HostileBrainTest {
    private final GameState s = TestGames.sol();

    public static Hostile hostile(GameState s, int tier, Hostile.Mode mode, Vector3f at) {
        HostileRules rules = HostileRules.get();
        return s.combat.hostiles.spawn(rules.hull("SKIFF"), rules.profile(tier), mode, at);
    }

    private Drone drone(Vector3f at) {
        Drone d = new Drone(s.nextDroneId++, DroneType.fromItemId("DRONE_MINING"), s.currentSystemId, at);
        s.deployedDrones.add(d);
        return d;
    }

    private Vector3f nearShip(float x) {
        return new Vector3f(s.ship.position).add(x, 0f, 0f);
    }

    @Test
    void aTierOneScavengerHuntsTheNearestDrone() {
        drone(nearShip(80f));
        Drone near = drone(nearShip(30f));
        Hostile h = hostile(s, 1, Hostile.Mode.RAID, nearShip(10f));

        HostileBrain.think(s, h);

        assertSame(near, ((DronePrey) h.prey).drone());
        assertEquals(Hostile.Doing.ATTACK, h.doing);
    }

    @Test
    void aTierOneScavengerLeavesTheShipAloneUntilShot() {
        Hostile h = hostile(s, 1, Hostile.Mode.RAID, nearShip(10f));

        HostileBrain.think(s, h);
        assertNull(h.prey);
        assertEquals(Hostile.Doing.PATROL, h.doing);

        h.hitpoints.takeHit(10.0, CombatRules.Multipliers.EVEN, h.capacity());
        HostileBrain.think(s, h);
        assertInstanceOf(ShipPrey.class, h.prey);
    }

    @Test
    void aProvokedScavengerTurnsFromTheDronesToTheShip() {
        drone(nearShip(30f));
        Hostile h = hostile(s, 1, Hostile.Mode.RAID, nearShip(100f));
        h.hitpoints.takeHit(10.0, CombatRules.Multipliers.EVEN, h.capacity());

        HostileBrain.think(s, h);

        assertTrue(h.prey.isShip());
        assertEquals(Hostile.Doing.CHASE, h.doing);
    }

    @Test
    void inTierTwoACarryingShipIsFairGame() {
        Hostile h = hostile(s, 2, Hostile.Mode.RAID, nearShip(10f));
        s.ship.inventory.items.removeIf(SurvivalController::isForfeit);
        assertFalse(HostileBrain.mayAttackShip(s, h));

        TestGames.give(s.ship.inventory, "ORE_HEMATITE", 3);
        assertTrue(HostileBrain.mayAttackShip(s, h));
    }

    @Test
    void inTheFrontierTheShipIsAlwaysFairGame() {
        assertTrue(HostileBrain.mayAttackShip(s, hostile(s, 4, Hostile.Mode.RAID, nearShip(10f))));
    }

    @Test
    void aBadlyHurtScavengerFlees() {
        Hostile h = hostile(s, 1, Hostile.Mode.RAID, nearShip(10f));
        h.hitpoints.restore(0.0, 200.0);

        HostileBrain.think(s, h);

        assertEquals(Hostile.Doing.FLEE, h.doing);
        assertNull(h.prey);
    }

    @Test
    void aSightingWatchesTheDronesThenLeaves() {
        drone(nearShip(30f));
        Hostile h = hostile(s, 1, Hostile.Mode.SIGHTING, nearShip(30f));

        HostileBrain.think(s, h);
        assertEquals(Hostile.Doing.CHASE, h.doing);

        h.age = HostileBrain.SIGHTING_SECONDS;
        HostileBrain.think(s, h);
        assertEquals(Hostile.Doing.LEAVE, h.doing);
    }

    @Test
    void aSightingNeverTurnsOnTheShip() {
        Hostile h = hostile(s, 5, Hostile.Mode.SIGHTING, nearShip(10f));
        h.hitpoints.takeHit(10.0, CombatRules.Multipliers.EVEN, h.capacity());

        assertFalse(HostileBrain.mayAttackShip(s, h));
    }

    @Test
    void aRaiderWithNothingToHuntGivesUp() {
        Hostile h = hostile(s, 1, Hostile.Mode.RAID, nearShip(10f));
        HostileBrain.think(s, h);
        h.age = HostileBrain.PATROL_SECONDS;

        HostileBrain.think(s, h);

        assertEquals(Hostile.Doing.LEAVE, h.doing);
    }

    @Test
    void itThinksOnlyEveryReactionTime() {
        drone(nearShip(30f));
        Hostile h = hostile(s, 1, Hostile.Mode.RAID, nearShip(10f));
        h.thinkIn = 1.0;

        HostileBrain.update(s, h, 0.5);
        assertNull(h.prey);

        HostileBrain.update(s, h, 0.6);
        assertInstanceOf(DronePrey.class, h.prey);
        assertEquals(h.profile.reactionSeconds(), h.thinkIn, 1e-9);
    }
}
