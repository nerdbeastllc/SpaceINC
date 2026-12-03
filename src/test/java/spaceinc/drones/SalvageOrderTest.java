package spaceinc.drones;

import spaceinc.combat.Wreck;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalvageOrderTest {
    private final GameState s = TestGames.sol();

    private Drone miner() {
        Drone d = new Drone(s.nextDroneId++, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f());
        s.deployedDrones.add(d);
        return d;
    }

    private Wreck wreck(float x, int salvage) {
        return s.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(x, 0f, 0f), "DRONE HULK"), salvage, 0.0);
    }

    @Test
    void aSalvagingDroneGoesToTheNearestWreckWithSalvageLeft() {
        Drone d = miner();
        d.salvaging = true;
        wreck(10f, 0);
        Wreck near = wreck(40f, 3);
        wreck(90f, 3);

        assertTrue(SalvageOrder.next(s, d));

        assertEquals(near.name, d.targetName);
        assertEquals(Drone.State.TRANSIT_TO_TARGET, d.state);
    }

    @Test
    void aDroneNotSalvagingIsLeftAlone() {
        Drone d = miner();
        wreck(10f, 3);

        assertFalse(SalvageOrder.next(s, d));
        assertNull(d.targetName);
    }

    @Test
    void aDroneAlreadyAtWorkKeepsItsJob() {
        Drone d = miner();
        d.salvaging = true;
        Wreck first = wreck(10f, 3);
        d.assignMiningTarget(first.toTarget());
        wreck(5f, 3);

        assertFalse(SalvageOrder.next(s, d));
        assertEquals(first.name, d.targetName);
    }

    @Test
    void withNoWreckTheDroneWaits() {
        Drone d = miner();
        d.salvaging = true;

        assertFalse(SalvageOrder.next(s, d));
        assertNull(SalvageOrder.nearest(s, d));
    }
}
