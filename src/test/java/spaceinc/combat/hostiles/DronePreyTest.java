package spaceinc.combat.hostiles;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DronePreyTest {
    private final GameState s = TestGames.sol();
    private final Drone drone = new Drone(3, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f());
    private final MineralRegistry.OreType hematite = MineralRegistry.requireOre("HEMATITE");

    @Test
    void unitsAreTakenOneAtATimeUntilTheHoldIsEmpty() {
        drone.cargoHold.put(hematite, 2);

        assertSame(hematite, DronePrey.takeOneUnit(drone));
        assertSame(hematite, DronePrey.takeOneUnit(drone));
        assertTrue(drone.cargoHold.isEmpty());
        assertNull(DronePrey.takeOneUnit(drone));
    }

    @Test
    void aDroneIsGoneOnceRecalledOrElsewhere() {
        DronePrey prey = new DronePrey(drone);
        assertTrue(prey.isGone(s));

        s.deployedDrones.add(drone);
        assertFalse(prey.isGone(s));

        s.jumpToSystem(s.galaxyMap.findById("VEGA"));
        assertTrue(prey.isGone(s));
    }

    @Test
    void theShipIsGoneOnceDisabled() {
        ShipPrey ship = new ShipPrey(s.ship);
        assertFalse(ship.isGone(s));

        s.peril = Peril.DISABLED;
        assertTrue(ship.isGone(s));
    }

    @Test
    void aDroneIsNamedAsThePlayerSeesIt() {
        assertEquals(drone.type.displayName + " #3", new DronePrey(drone).name());
    }
}
