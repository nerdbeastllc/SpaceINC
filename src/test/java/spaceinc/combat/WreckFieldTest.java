package spaceinc.combat;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WreckFieldTest {
    private static final double STAYS = 30.0 * 60.0;
    private final WreckField field = new WreckField();

    private Wreck leave(String systemId, float x, int salvage) {
        return field.leave(new Wreck.Site(systemId, new Vector3f(x, 0f, 0f), "DRONE HULK"), salvage, 100.0);
    }

    @Test
    void aWreckIsNamedAndNumbered() {
        Wreck first = leave("SOL", 0f, 5);
        Wreck second = leave("SOL", 10f, 5);

        assertEquals("WRECK-1 DRONE HULK", first.name);
        assertEquals("DRONE HULK", first.what());
        assertEquals(2, second.id);
        assertEquals(3, field.nextId());
        assertEquals(100.0 + STAYS, first.expiresAt, 1e-9);
    }

    @Test
    void itIsMinedForSalvageUntilBare() {
        Wreck wreck = leave("SOL", 0f, 2);
        TargetInfo target = wreck.toTarget();

        assertTrue(target.takeUnit.getAsBoolean());
        assertTrue(target.takeUnit.getAsBoolean());
        assertFalse(target.takeUnit.getAsBoolean());
        assertSame(MineralRegistry.requireOre("SALVAGE"), wreck.deposits().get(0).ore);
    }

    @Test
    void bareAndOldWrecksAreCleared() {
        Wreck bare = leave("SOL", 0f, 1);
        Wreck old = leave("SOL", 10f, 5);
        bare.takeUnit();

        field.update(100.0);
        assertEquals(List.of(old), field.all());

        field.update(100.0 + STAYS);
        assertTrue(field.all().isEmpty());
    }

    @Test
    void wrecksAreFoundInTheirOwnSystem() {
        Wreck sol = leave("SOL", 0f, 5);
        leave("VEGA", 0f, 5);

        assertEquals(List.of(sol), field.inSystem("SOL"));
        assertSame(sol, field.find("SOL", sol.name));
        assertNull(field.find("VEGA", sol.name));
    }

    @Test
    void theNearestWreckOnTheRayIsPicked() {
        leave("SOL", 40f, 5);
        Wreck near = leave("SOL", 20f, 5);

        assertSame(near, field.pick("SOL", new Vector3f(), new Vector3f(1f, 0f, 0f)));
        assertNull(field.pick("SOL", new Vector3f(), new Vector3f(0f, 0f, 1f)));
    }

    @Test
    void restoringKeepsNumbersAheadOfTheWrecks() {
        Wreck saved = new Wreck(9, new Wreck.Site("SOL", new Vector3f(), "DRONE HULK"), 3, 500.0);

        field.restore(List.of(saved), 2);

        assertEquals(10, field.nextId());
        assertEquals(List.of(saved), field.all());
    }

    @Test
    void aDroneWithSalvageAboardTakesItHomeWhenTheWreckIsBare() {
        Drone drone = new Drone(1, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f());
        drone.assignMiningTarget(leave("SOL", 0f, 1).toTarget());
        drone.cargoHold.put(MineralRegistry.requireOre("SALVAGE"), 1);

        DroneController.stopMining(drone);

        assertEquals(Drone.State.RETURN_TO_SHIP, drone.state);
        assertNull(drone.takeTargetUnit);
    }

    @Test
    void aDroneIsRelinkedToItsWreckOrStopped() {
        GameState s = TestGames.sol();
        Wreck wreck = s.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(5f, 0f, 5f), "DRONE HULK"), 3, 0.0);
        Drone drone = new Drone(1, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f());
        drone.assignMiningTarget(wreck.toTarget());
        drone.takeTargetUnit = null;

        assertTrue(WreckField.relink(s, drone));
        assertTrue(drone.takeTargetUnit.getAsBoolean());
        assertEquals(2, wreck.salvage());

        s.combat.wrecks.restore(List.of(), 1);
        assertTrue(WreckField.relink(s, drone));
        assertNull(drone.targetName);
        assertEquals(Drone.State.FOLLOW_SHIP, drone.state);
    }
}
