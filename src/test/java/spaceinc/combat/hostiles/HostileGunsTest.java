package spaceinc.combat.hostiles;

import spaceinc.config.HostileRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostileGunsTest {
    private final GameState s = TestGames.sol();

    private Hostile attacking(Prey prey, float gap) {
        Hostile h = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(prey.position()).add(gap, 0f, 0f));
        h.prey = prey;
        h.doing = Hostile.Doing.ATTACK;
        return h;
    }

    private static int fireFor(GameState s, Hostile h, float seconds) {
        int shots = 0;
        for (float t = 0f; t < seconds; t += 0.05f) shots += HostileGuns.update(s, h, 0.05);
        return shots;
    }

    @Test
    void anAttackingSkiffWearsDownTheShip() {
        Hostile h = attacking(new ShipPrey(s.ship), 20f);

        assertTrue(fireFor(s, h, 10f) > 10);

        assertTrue(s.ship.hitpoints.hits() > 0);
        assertTrue(s.ship.hitpoints.shieldDamage() + s.ship.hitpoints.hullDamage() > 0.0);
    }

    @Test
    void itHoldsFireUnlessAttacking() {
        Hostile h = attacking(new ShipPrey(s.ship), 20f);
        h.doing = Hostile.Doing.CHASE;

        assertEquals(0, fireFor(s, h, 5f));
    }

    @Test
    void itHoldsFireOutOfReach() {
        Hostile h = attacking(new ShipPrey(s.ship), 200f);

        assertEquals(0, fireFor(s, h, 5f));
    }

    @Test
    void aSkiffDoesItsTiersShareOfTheDamage() {
        HostileRules.AiProfile profile = HostileRules.get().profile(1);

        assertEquals(0.5, profile.aim().damageShare());
        assertEquals(0.55, profile.aim().accuracy());
    }

    @Test
    void shootingADroneStealsItsOreAndRaisesTheAlarm() {
        Drone drone = new Drone(5, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f(s.ship.position).add(40f, 0f, 0f));
        s.deployedDrones.add(drone);
        drone.cargoHold.put(MineralRegistry.requireOre("HEMATITE"), 20);
        Hostile h = attacking(new DronePrey(drone), 10f);

        fireFor(s, h, 20f);

        int stolen = h.loot.getOrDefault(MineralRegistry.requireOre("HEMATITE"), 0);
        assertTrue(stolen > 0);
        assertEquals(20 - stolen, drone.cargoHold.getOrDefault(MineralRegistry.requireOre("HEMATITE"), 0));
        assertTrue(s.combat.alert.isActive());
        assertTrue(s.combat.alert.message().contains(TargetInfo.droneName(drone)));
    }
}
