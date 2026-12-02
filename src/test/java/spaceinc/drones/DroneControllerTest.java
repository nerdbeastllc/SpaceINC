package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Deploying drones, picking them with the mouse and calling them back. */
class DroneControllerTest {
    private GameState game;
    private ShipInventory cargo;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        cargo = AutomationKit.roomy(game.ship.inventory);
    }

    private ShipInventory.CargoItem stow(String itemId, int count) {
        TestGames.give(cargo, itemId, count);
        return cargo.items.get(cargo.items.size() - 1);
    }

    private void recall(Drone d) {
        d.state = Drone.State.RECALLING;
        AutomationKit.fly(game, 3);
    }

    @Test
    void deployingAStackPutsEveryDroneAroundTheShip() {
        ShipInventory.CargoItem stack = stow("DRONE_MINING", 3);
        game.droneMenuTarget = stack;

        DroneController.deployStack(game, cargo, stack);

        assertEquals(List.of(1, 2, 3), game.deployedDrones.stream().map(d -> d.id).toList());
        assertTrue(game.deployedDrones.stream()
            .allMatch(d -> Math.abs(d.position.distance(game.ship.position) - 2.57f) < 0.05f));
        assertTrue(cargo.items.isEmpty());
        assertNull(game.droneMenuTarget);
    }

    @Test
    void deployedDronesDoNotShareASpot() {
        DroneController.deployStack(game, cargo, stow("DRONE_BUILDER", 2));

        assertTrue(game.deployedDrones.get(0).position.distance(game.deployedDrones.get(1).position) > 4f);
        assertEquals("DEPLOYED 2X BUILDER DRONE", game.statusMsg);
    }

    @Test
    void onlyDroneItemsCanBeDeployed() {
        DroneController.deployStack(game, cargo, stow("ORE_HEMATITE", 4));
        DroneController.deployStack(game, cargo, null);

        assertTrue(game.deployedDrones.isEmpty());
        assertEquals(4, TestGames.count(cargo, "ORE_HEMATITE"));
    }

    @Test
    void dronesInAStationHangarCannotBeDeployed() {
        ShipInventory hangar = game.getHangarFor(AutomationKit.market(game));
        TestGames.give(hangar, "DRONE_MINING", 1);

        DroneController.deployStack(game, hangar, hangar.items.get(0));

        assertTrue(game.deployedDrones.isEmpty());
        assertEquals(1, TestGames.count(hangar, "DRONE_MINING"));
    }

    @Test
    void theCountLeavesOutRecallingDronesAndOtherSystems() {
        AutomationKit.drone(game, "MINING");
        AutomationKit.drone(game, "MINING").state = Drone.State.RECALLING;
        game.deployedDrones.add(new Drone(9, DroneType.find("MINING"), "VEGA", new Vector3f()));

        assertEquals(1, DroneController.countDeployedInSystem(game));
    }

    private Drone droneAt(float x, float y, float z) {
        Drone d = AutomationKit.drone(game, "MINING");
        d.position.set(x, y, z);
        return d;
    }

    private static TargetInfo pickAlongX(GameState s) {
        return DroneController.pickDrone(s, new Vector3f(), new Vector3f(1f, 0f, 0f));
    }

    @Test
    void theNearestDroneOnTheLineOfSightIsPicked() {
        droneAt(30f, 0f, 0f);
        Drone near = droneAt(10f, 0.5f, 0f);
        droneAt(20f, 0f, 0f);

        assertSame(near, pickAlongX(game).drone);
    }

    @Test
    void dronesBehindBesideOrElsewhereAreNotPicked() {
        droneAt(-10f, 0f, 0f);
        droneAt(10f, 5f, 0f);
        game.deployedDrones.add(new Drone(9, DroneType.find("MINING"), "VEGA", new Vector3f(10f, 0f, 0f)));

        assertNull(pickAlongX(game));
    }

    @Test
    void distantDronesAreEasierToHit() {
        Drone far = droneAt(500f, 8f, 0f);

        assertSame(far, pickAlongX(game).drone);
    }

    @Test
    void aFollowingDroneStaysCloseToTheShip() {
        Drone d = droneAt(game.ship.position.x + 60f, 0f, game.ship.position.z);

        AutomationKit.fly(game, 6);

        assertTrue(d.position.distance(game.ship.position) < 5f);
        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
    }

    @Test
    void aDroneAlreadyAtItsGoalHoldsStill() {
        Drone d = AutomationKit.drone(game, "MINING");
        d.position.set(game.ship.position);
        d.state = Drone.State.RECALLING;
        d.yaw = 1.5f;

        DroneController.updateDrones(game, AutomationKit.STEP);

        assertEquals(1.5f, d.yaw);
    }

    @Test
    void aRecalledDroneReturnsToTheCargoHold() {
        Drone d = AutomationKit.drone(game, "MINING");

        recall(d);

        assertTrue(game.deployedDrones.isEmpty());
        assertEquals(1, TestGames.count(cargo, "DRONE_MINING"));
        assertEquals("RECALLED MINING DRONE #1 TO CARGO", game.statusMsg);
    }

    @Test
    void aDistantDroneFliesHomeBeforeItIsStowed() {
        Drone d = AutomationKit.drone(game, "MINING");
        d.position.add(100f, 0f, 0f);
        d.state = Drone.State.RECALLING;

        AutomationKit.fly(game, 1);
        assertEquals(List.of(d), game.deployedDrones);
        AutomationKit.fly(game, 10);

        assertEquals(1, TestGames.count(cargo, "DRONE_MINING"));
    }

    @Test
    void aRecalledDroneBringsItsOreAndParts() {
        Drone d = AutomationKit.drone(game, "BUILDER");
        d.cargoHold.put(MineralRegistry.requireOre("HEMATITE"), 3);
        d.itemCargo.put("SUB_HULL_PLATE", 2);
        d.itemCargo.put("SUB_NO_LONGER_DEFINED", 5);

        recall(d);

        assertAll(
            () -> assertTrue(game.deployedDrones.isEmpty()),
            () -> assertEquals(3, TestGames.count(cargo, "ORE_HEMATITE")),
            () -> assertEquals(2, TestGames.count(cargo, "SUB_HULL_PLATE")),
            () -> assertEquals(1, TestGames.count(cargo, "DRONE_BUILDER")));
    }

    @Test
    void withNoRoomARecalledDroneStaysOutAndForgetsItsJob() {
        Drone d = AutomationKit.drone(game, "MINING");
        d.targetName = "LUNA";
        AutomationKit.fill(cargo);

        recall(d);

        assertEquals(List.of(d), game.deployedDrones);
        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
        assertTrue(!d.hasJob() && cargo.items.isEmpty());
        assertEquals("SHIP CARGO FULL - CANNOT RECALL DRONE", game.statusMsg);
    }

    @Test
    void partsThatDoNotFitStayAboardTheDrone() {
        Drone d = AutomationKit.drone(game, "BUILDER");
        d.itemCargo.put("SUB_HULL_PLATE", 4);
        cargo.maxMassKg = d.type.toItemSpec().unitMassKg + 1.0;

        recall(d);

        assertEquals(4, d.getBuildCargoCount());
        assertEquals(List.of(d), game.deployedDrones);
        assertTrue(cargo.items.isEmpty());
    }

    @Test
    void recallingLetsGoOfTheDroneEverywhere() {
        Drone d = AutomationKit.drone(game, "MINING");
        game.selectedTarget = TargetInfo.forDrone(d);
        game.cameraFocus.lookAt(game.selectedTarget);
        game.ship.autopilot.engage(game.selectedTarget);

        recall(d);

        assertNull(game.selectedTarget);
        assertTrue(game.cameraFocus.isOnShip());
        assertFalse(game.ship.autopilot.isActive());
    }

    @Test
    void recallingKeepsAnotherLockedTarget() {
        Drone gone = AutomationKit.drone(game, "MINING");
        TargetInfo other = TargetInfo.forDrone(AutomationKit.drone(game, "MINING"));
        game.selectedTarget = other;

        recall(gone);

        assertSame(other, game.selectedTarget);
    }
}
