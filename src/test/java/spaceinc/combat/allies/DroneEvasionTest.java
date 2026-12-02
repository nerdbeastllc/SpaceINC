package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DroneEvasionTest {
    private final GameState s = TestGames.sol();
    private final Drone miner = DroneDamageTest.deploy(s, "DRONE_MINING", away(60f));

    private Vector3f away(float km) {
        return new Vector3f(s.ship.position).add(km, 0f, 0f);
    }

    private void mining() {
        miner.targetName = "MARS";
        miner.state = Drone.State.ORBIT_MINING;
    }

    @Test
    void aMinerAtWorkFallsBackWhenARaiderComesNear() {
        mining();
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(80f));

        assertTrue(DroneEvasion.step(s, miner, 0.1f));

        assertEquals(Drone.State.EVADING, miner.state);
        assertTrue(miner.isHeadingToShip());
    }

    @Test
    void aRaiderFarOffOrASightingIsNoCauseToRun() {
        mining();
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(200f));
        HostileBrainTest.hostile(s, 1, Hostile.Mode.SIGHTING, away(65f));

        assertFalse(DroneEvasion.step(s, miner, 0.1f));

        assertEquals(Drone.State.ORBIT_MINING, miner.state);
    }

    @Test
    void anIdleDroneBesideTheShipDoesNotRun() {
        HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(80f));

        assertFalse(DroneEvasion.step(s, miner, 0.1f));
    }

    @Test
    void itGoesBackToWorkOnceItHasBeenSafeForAWhile() {
        mining();
        Hostile raider = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, away(80f));
        DroneEvasion.step(s, miner, 0.1f);

        raider.doing = Hostile.Doing.LEAVE;
        for (int i = 0; i < 40; i++) DroneEvasion.step(s, miner, 0.1f);

        assertEquals(Drone.State.TRANSIT_TO_TARGET, miner.state);
    }

    @Test
    void aFullDroneGoesBackToDeliver() {
        miner.cargoHold.put(MineralRegistry.requireOre("HEMATITE"), miner.cargoCapacity);

        DroneEvasion.resume(miner);

        assertEquals(Drone.State.RETURN_TO_SHIP, miner.state);
    }
}
