package spaceinc.drones.logistics;

import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static spaceinc.drones.logistics.LogisticsKit.IRON;
import static spaceinc.drones.logistics.LogisticsKit.TITANIUM;

class LogisticsDroneControllerTest {
    private static final double LIMIT = 60.0;

    private GameState game;
    private PlayerStructure factory;
    private PlayerStructure depot;

    @BeforeEach
    void plateFactoryAndDepot() {
        game = AutomationKit.game();
        AutomationKit.roomy(game.ship.inventory);
        factory = LogisticsKit.plateFactory(game, 20f);
        depot = LogisticsKit.depot(game, 40f, 50, 50);
    }

    private Drone hauler() {
        return LogisticsKit.hauler(game, factory);
    }

    private boolean flyUntil(Drone d, Drone.State state) {
        return AutomationKit.flyUntil(game, LIMIT, () -> d.state == state);
    }

    @Test
    void assigningGivesTheDroneItsFactory() {
        Drone d = hauler();

        assertAll(
            () -> assertEquals(Drone.State.LOGISTICS_STANDBY, d.state),
            () -> assertEquals(factory.id, d.logisticsSiteId),
            () -> assertEquals("ORBITAL FACTORY", d.targetName),
            () -> assertEquals("ASSIGNED 1 LOGISTICS DRONE(S) TO ORBITAL FACTORY", game.statusMsg));
    }

    @Test
    void onlyFactoriesSettlementsAndDepotsCanBeServed() {
        Drone d = AutomationKit.drone(game, "LOGISTICS");
        String station = AutomationKit.market(game).id;

        LogisticsDroneController.assign(game, SupplySites.find(game, station));

        assertFalse(d.hasJob());
    }

    @Test
    void otherDronesAreNotGivenTheJob() {
        Drone miner = AutomationKit.drone(game, "MINING");
        hauler();

        assertNull(miner.logisticsSiteId);
    }

    @Test
    void theDroneFetchesWhatTheFactoryLacksAndDeliversIt() {
        Drone d = hauler();

        assertTrue(AutomationKit.flyUntil(game, LIMIT, () -> LogisticsKit.count(factory, TITANIUM) == 8));
        assertTrue(flyUntil(d, Drone.State.LOGISTICS_STANDBY));

        assertAll(
            () -> assertEquals(16, LogisticsKit.count(factory, IRON)),
            () -> assertEquals(List.of(34, 42), List.of(LogisticsKit.count(depot, IRON), LogisticsKit.count(depot, TITANIUM))),
            () -> assertTrue(d.itemCargo.isEmpty()),
            () -> assertNull(d.pickupSiteId));
    }

    @Test
    void withNothingToFetchTheDroneSaysSo() {
        depot.inventory.items.clear();
        Drone d = hauler();

        assertTrue(flyUntil(d, Drone.State.NO_SOURCE));
    }

    @Test
    void withNothingNeededTheDroneStandsBy() {
        LogisticsKit.give(factory, 16, 8);
        Drone d = hauler();

        AutomationKit.fly(game, 3.0);

        assertEquals(Drone.State.LOGISTICS_STANDBY, d.state);
    }

    @Test
    void aSourceEmptiedOnTheWayIsGivenUp() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_PICKUP));
        depot.inventory.items.clear();

        assertTrue(flyUntil(d, Drone.State.NO_SOURCE));
        assertTrue(d.itemCargo.isEmpty() && d.pickupPlan.isEmpty());
    }

    @Test
    void pickupSwitchedOffOnTheWayIsRespected() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_PICKUP));
        game.logisticsPickupBlocked.add(depot.id);

        assertTrue(flyUntil(d, Drone.State.NO_SOURCE));
        assertEquals(50, LogisticsKit.count(depot, IRON));
    }

    @Test
    void aLineSwitchedOffOnTheWayGetsNothing() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_PICKUP));
        game.getFactoryFor(factory.id).running = false;

        assertTrue(flyUntil(d, Drone.State.LOGISTICS_STANDBY));
        assertTrue(d.itemCargo.isEmpty());
        assertEquals(50, LogisticsKit.count(depot, IRON));
    }

    @Test
    void aFullHangarMakesTheDroneWaitUntilThereIsRoom() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_DROPOFF));
        double room = factory.inventory.maxMassKg;
        AutomationKit.fill(factory.inventory);

        assertTrue(flyUntil(d, Drone.State.DROPOFF_BLOCKED));
        assertFalse(d.itemCargo.isEmpty());
        factory.inventory.maxMassKg = room;

        assertTrue(flyUntil(d, Drone.State.LOGISTICS_STANDBY));
        assertEquals(16, LogisticsKit.count(factory, IRON));
    }

    @Test
    void stoppingTakesTheGoodsBackWhereTheyCameFrom() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_DROPOFF));

        LogisticsDroneController.stop(d);

        assertEquals(Drone.State.RETURNING_CARGO, d.state);
        assertTrue(flyUntil(d, Drone.State.FOLLOW_SHIP));
        assertEquals(List.of(50, 50), List.of(LogisticsKit.count(depot, IRON), LogisticsKit.count(depot, TITANIUM)));
        assertFalse(d.hasJob());
    }

    @Test
    void goodsWhoseSourceIsGoneGoToTheShip() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_DROPOFF));
        game.playerStructures.remove(depot);

        LogisticsDroneController.stop(d);

        assertTrue(flyUntil(d, Drone.State.FOLLOW_SHIP));
        assertEquals(16, TestGames.count(game.ship.inventory, IRON));
    }

    @Test
    void stoppingAnEmptyDroneSendsItToTheShip() {
        Drone d = hauler();

        LogisticsDroneController.stop(d);

        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
    }

    @Test
    void aDroneWhoseFactoryIsGoneStops() {
        Drone d = hauler();
        game.playerStructures.remove(factory);

        AutomationKit.fly(game, 0.1);

        assertEquals(Drone.State.FOLLOW_SHIP, d.state);
        assertEquals("LOGISTICS DRONE #" + d.id + " LOST ITS FACTORY", game.statusMsg);
    }

    @Test
    void aRecalledDroneBringsItsCargoAboard() {
        Drone d = hauler();
        assertTrue(flyUntil(d, Drone.State.TRANSIT_TO_DROPOFF));

        FleetCommand.recall(game, d);

        assertTrue(AutomationKit.flyUntil(game, LIMIT, () -> !game.deployedDrones.contains(d)));
        assertEquals(List.of(16, 8, 1), List.of(TestGames.count(game.ship.inventory, IRON),
            TestGames.count(game.ship.inventory, TITANIUM), TestGames.count(game.ship.inventory, "DRONE_LOGISTICS")));
    }

    @Test
    void unloadingPutsInWhatFitsAndKeepsTheRest() {
        Drone d = hauler();
        d.itemCargo.putAll(Map.of(IRON, 10, "NO_SUCH_ITEM", 3));
        ShipInventory small = AutomationKit.roomy(new ShipInventory(1.0, 100.0, false));
        small.maxMassKg = 1.0;

        assertEquals(5, LogisticsDroneController.unload(d, small));
        assertEquals(Map.of(IRON, 5), d.itemCargo);
    }
}
