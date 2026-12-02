package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuilderDroneControllerTest {
    private static final String BEAM = "SUB_STRUCTURAL_BEAM";
    private static final String PLATE = "SUB_HULL_PLATE";

    private GameState game;
    private ShipInventory cargo;
    private PlayerStructure depot;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        cargo = AutomationKit.roomy(game.ship.inventory);
        depot = AutomationKit.structure(game, StructureType.STORAGE_DEPOT, 30f);
    }

    private Drone builder() {
        return AutomationKit.drone(game, "BUILDER");
    }

    /** Puts every part the depot still needs into an inventory. */
    private void supply(ShipInventory inv) {
        depot.type.cost.keySet().forEach(id -> TestGames.give(inv, id, depot.remainingFor(id)));
    }

    /** Delivers all of the depot's cost except this many beams. */
    private void completeAllButBeams(int missing) {
        depot.type.cost.forEach((id, n) -> depot.deliver(id, id.equals(BEAM) ? n - missing : n));
    }

    private Drone assignedBuilder() {
        Drone d = builder();
        BuilderDroneController.assignBuildTarget(game, depot);
        return d;
    }

    @Test
    void assigningSendsAnEmptyBuilderToFetchParts() {
        Drone d = assignedBuilder();

        assertAll(
            () -> assertEquals(Drone.State.TRANSIT_TO_SUPPLY, d.state),
            () -> assertEquals(depot.id, d.buildStructureId),
            () -> assertEquals(depot.type.displayName, d.targetName),
            () -> assertEquals(depot.position, d.lastTargetPos),
            () -> assertEquals("ASSIGNED 1 BUILDER DRONE(S) TO ORBITAL STORAGE DEPOT", game.statusMsg));
    }

    @Test
    void aBuilderAlreadyCarryingPartsGoesStraightToTheSite() {
        Drone d = builder();
        d.itemCargo.put(BEAM, 2);

        BuilderDroneController.assignBuildTarget(game, depot);

        assertEquals(Drone.State.TRANSIT_TO_TARGET, d.state);
    }

    @Test
    void onlySelectedBuildersTakeTheJob() {
        Drone chosen = builder();
        Drone other = builder();
        Drone miner = AutomationKit.drone(game, "MINING");
        game.fleet.select(List.of(chosen.id, miner.id));

        BuilderDroneController.assignBuildTarget(game, depot);

        assertTrue(chosen.hasJob());
        assertFalse(other.hasJob() || miner.hasJob());
    }

    @Test
    void nothingIsAssignedWithoutAStructureUnderConstruction() {
        Drone d = builder();
        depot.proto = false;

        BuilderDroneController.assignBuildTarget(game, depot);
        BuilderDroneController.assignBuildTarget(game, null);

        assertFalse(d.hasJob());
        assertEquals("", game.statusMsg);
    }

    @Test
    void assigningWithoutBuildersSaysNothing() {
        BuilderDroneController.assignBuildTarget(game, depot);

        assertEquals("", game.statusMsg);
    }

    @Test
    void aBuilderLoadsAHoldfulAtTheShip() {
        supply(cargo);
        Drone d = assignedBuilder();

        assertTrue(AutomationKit.flyUntil(game, 20, () -> d.state == Drone.State.TRANSIT_TO_TARGET));

        assertEquals(Map.of(BEAM, 6), d.itemCargo);
        assertEquals(depot.type.cost.get(BEAM) - 6, TestGames.count(cargo, BEAM));
        assertNull(d.supplyStationId);
    }

    @Test
    void theHoldIsFilledFromSeveralKindsOfPart() {
        TestGames.give(cargo, BEAM, 2);
        TestGames.give(cargo, PLATE, 20);
        Drone d = assignedBuilder();

        AutomationKit.flyUntil(game, 20, () -> d.state == Drone.State.TRANSIT_TO_TARGET);

        assertEquals(Map.of(BEAM, 2, PLATE, 4), d.itemCargo);
    }

    @Test
    void partsAreInstalledOneAtATime() {
        Drone d = builder();
        d.itemCargo.put(BEAM, 6);
        BuilderDroneController.assignBuildTarget(game, depot);
        assertTrue(AutomationKit.flyUntil(game, 20, () -> d.state == Drone.State.ORBIT_BUILDING));

        AutomationKit.fly(game, 0.85 * 3 + 0.1);

        assertEquals(3, depot.totalDelivered());
        assertEquals(3, d.getBuildCargoCount());
    }

    @Test
    void anEmptiedBuilderGoesForMore() {
        Drone d = builder();
        d.itemCargo.put(BEAM, 1);
        BuilderDroneController.assignBuildTarget(game, depot);

        assertTrue(AutomationKit.flyUntil(game, 30, () -> d.state == Drone.State.TRANSIT_TO_SUPPLY));

        assertEquals(1, depot.totalDelivered());
        assertTrue(d.itemCargo.isEmpty());
    }

    @Test
    void theStructureIsBuiltFromExactlyItsCost() {
        supply(cargo);
        TestGames.give(cargo, BEAM, 10);
        Drone d = assignedBuilder();

        assertTrue(AutomationKit.flyUntil(game, 600, () -> !depot.proto));
        AutomationKit.fly(game, 1);

        assertAll(
            () -> assertEquals(10, AutomationKit.unitsOfKind(cargo, "SUBCOMPONENT")),
            () -> assertEquals(Drone.State.FOLLOW_SHIP, d.state),
            () -> assertFalse(d.hasJob()),
            () -> assertTrue(d.itemCargo.isEmpty()));
    }

    @Test
    void completionIsAnnounced() {
        completeAllButBeams(1);
        TestGames.give(cargo, BEAM, 1);
        assignedBuilder();

        assertTrue(AutomationKit.flyUntil(game, 60, () -> !depot.proto));

        assertEquals("ORBITAL STORAGE DEPOT CONSTRUCTION COMPLETE!", game.statusMsg);
    }

    @Test
    void partsComeFromAStationHangarWhenTheShipHasNone() {
        StarSystem.MarketStation station = AutomationKit.market(game);
        ShipInventory hangar = AutomationKit.roomy(game.getHangarFor(station));
        TestGames.give(hangar, BEAM, 4);
        TestGames.give(cargo, "ORE_HEMATITE", 4);
        Drone d = assignedBuilder();

        assertTrue(AutomationKit.flyUntil(game, 200, () -> d.getBuildCargoCount() > 0));

        assertEquals(station.id, d.supplyStationId);
        assertEquals(0, TestGames.count(hangar, BEAM));
        assertEquals(Map.of(BEAM, 4), d.itemCargo);
    }

    @Test
    void withoutSuppliesTheBuilderWaitsBesideTheSite() {
        Drone d = assignedBuilder();

        AutomationKit.fly(game, 20);

        assertEquals(Drone.State.TRANSIT_TO_SUPPLY, d.state);
        assertTrue(d.position.distance(depot.position) < depot.type.radius + 2.5f);
        assertEquals(0, depot.totalDelivered());
    }

    @Test
    void aWaitingBuilderCollectsPartsThatTurnUp() {
        Drone d = assignedBuilder();
        AutomationKit.fly(game, 10);

        TestGames.give(cargo, BEAM, 3);

        assertTrue(AutomationKit.flyUntil(game, 60, () -> depot.totalDelivered() == 3));
        assertEquals(Drone.State.TRANSIT_TO_SUPPLY, d.state);
    }

    @Test
    void aPartlyLoadedBuilderBuildsWhenThereIsNoMoreToFetch() {
        Drone d = assignedBuilder();
        d.itemCargo.put(BEAM, 2);
        d.state = Drone.State.TRANSIT_TO_SUPPLY;

        AutomationKit.fly(game, AutomationKit.STEP);

        assertEquals(Drone.State.TRANSIT_TO_TARGET, d.state);
    }

    @Test
    void aFullBuilderDoesNotStopForSupplies() {
        supply(cargo);
        Drone d = assignedBuilder();
        d.itemCargo.put(BEAM, d.buildCapacity);

        AutomationKit.fly(game, AutomationKit.STEP);

        assertEquals(Drone.State.TRANSIT_TO_TARGET, d.state);
        assertEquals(depot.type.cost.get(BEAM), TestGames.count(cargo, BEAM));
    }

    @Test
    void losingTheStructureEndsTheJob() {
        Drone d = assignedBuilder();
        game.playerStructures.clear();

        AutomationKit.fly(game, AutomationKit.STEP);

        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
        assertFalse(d.hasJob());
    }

    @Test
    void aBuildStateWithoutAStructureIsDropped() {
        Drone d = builder();
        d.state = Drone.State.ORBIT_BUILDING;

        AutomationKit.fly(game, AutomationKit.STEP);

        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
    }

    @Test
    void aRecalledBuilderStopsBuildingAndComesHome() {
        Drone d = assignedBuilder();
        supply(cargo);
        FleetCommand.recall(game, d);

        assertTrue(AutomationKit.flyUntil(game, 30, () -> game.deployedDrones.isEmpty()));

        assertEquals(0, depot.totalDelivered());
        assertEquals(1, TestGames.count(cargo, "DRONE_BUILDER"));
    }

    @Test
    void anAssignedBuilderToldToFollowDoesSo() {
        Drone d = assignedBuilder();
        d.state = Drone.State.FOLLOW_SHIP;

        assertFalse(BuilderDroneController.step(game, d, AutomationKit.STEP));

        assertEquals(depot.id, d.buildStructureId);
    }

    @Test
    void anIdleBuilderIsNotBusyBuilding() {
        assertFalse(BuilderDroneController.step(game, builder(), AutomationKit.STEP));
    }

    /** Parts in the ship, aboard drones and installed in the depot. */
    private int partsAnywhere() {
        int aboard = game.deployedDrones.stream().mapToInt(Drone::getBuildCargoCount).sum();
        return AutomationKit.unitsOfKind(cargo, "SUBCOMPONENT") + aboard + depot.totalDelivered();
    }

    @Test
    void partsTheStructureDoesNotNeedAreNotUsedUp() {
        Drone d = builder();
        d.itemCargo.put("SUB_SHIELD_COIL", 3);
        BuilderDroneController.assignBuildTarget(game, depot);

        AutomationKit.fly(game, 30);

        assertEquals(3, partsAnywhere());
    }

    @Test
    void surplusPartsFetchedByASecondBuilderAreNotLost() {
        depot.type.cost.forEach((id, n) -> depot.deliver(id, id.equals(BEAM) || id.equals(PLATE) ? n - 2 : n));
        TestGames.give(cargo, BEAM, 10);
        builder();
        builder();
        int before = partsAnywhere();
        BuilderDroneController.assignBuildTarget(game, depot);

        AutomationKit.fly(game, 30);

        assertEquals(0, depot.remainingFor(BEAM));
        assertEquals(before, partsAnywhere());
    }
}
