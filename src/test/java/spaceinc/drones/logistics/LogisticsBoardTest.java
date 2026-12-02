package spaceinc.drones.logistics;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.testsupport.AutomationKit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static spaceinc.drones.logistics.LogisticsKit.IRON;
import static spaceinc.drones.logistics.LogisticsKit.TITANIUM;

class LogisticsBoardTest {
    private GameState game;
    private PlayerStructure factory;
    private PlayerStructure depot;
    private Drone hauler;

    @BeforeEach
    void plateFactoryAndDepot() {
        game = AutomationKit.game();
        factory = LogisticsKit.plateFactory(game, 20f);
        depot = LogisticsKit.depot(game, 40f, 50, 50);
        hauler = LogisticsKit.hauler(game, factory);
    }

    private SupplySite site(PlayerStructure ps) {
        return LogisticsKit.site(game, ps);
    }

    private List<SupplyRequest> requests(PlayerStructure ps) {
        return game.logistics.requests(game, site(ps));
    }

    private Map<String, Integer> plan(Drone d, PlayerStructure home) {
        return game.logistics.planTrip(game, d, site(home)).map(LogisticsBoard.Trip::plan).orElse(Map.of());
    }

    @Test
    void anEmptyFactoryAsksForTwoJobsOfEachInput() {
        List<SupplyRequest> open = requests(factory);

        assertEquals(List.of(IRON, TITANIUM), open.stream().map(SupplyRequest::itemId).toList());
        assertEquals(List.of(16, 8), open.stream().map(SupplyRequest::shortfall).toList());
    }

    @Test
    void aStockedFactoryAsksForNothing() {
        LogisticsKit.give(factory, 16, 8);

        assertEquals(List.of(), requests(factory));
    }

    @Test
    void aFactoryWithAFullHangarAsksForNothing() {
        AutomationKit.fill(factory.inventory);

        assertEquals(List.of(), requests(factory));
    }

    @Test
    void theDroneFetchesJustWhatIsMissing() {
        LogisticsKit.give(factory, 10, 0);

        LogisticsBoard.Trip trip = game.logistics.planTrip(game, hauler, site(factory)).orElseThrow();

        assertEquals(depot.id, trip.source().id());
        assertEquals(Map.of(IRON, 6, TITANIUM, 8), trip.plan());
    }

    @Test
    void anotherFactoryOnlyGivesUpWhatItsOwnLinesDoNotNeed() {
        depot.inventory.items.clear();
        PlayerStructure other = LogisticsKit.plateFactory(game, 60f);
        LogisticsKit.give(other, 20, 8);

        assertEquals(Map.of(IRON, 4), plan(hauler, factory));
    }

    @Test
    void twoFactoriesThatAreBothShortTakeNothingFromEachOther() {
        depot.inventory.items.clear();
        PlayerStructure other = LogisticsKit.plateFactory(game, 60f);
        LogisticsKit.give(other, 10, 4);

        assertEquals(Map.of(), plan(hauler, factory));
    }

    @Test
    void aStorageWithPickupOffIsLeftAlone() {
        game.logisticsPickupBlocked.add(depot.id);

        assertEquals(Map.of(), plan(hauler, factory));
    }

    @Test
    void unitsAnotherDroneWillFetchAreNotFetchedTwice() {
        Drone first = LogisticsKit.hauler(game, factory);
        first.state = Drone.State.TRANSIT_TO_PICKUP;
        first.pickupSiteId = depot.id;
        first.pickupPlan.put(IRON, 16);

        assertEquals(Map.of(TITANIUM, 8), plan(hauler, factory));
        assertEquals(34, LogisticsBoard.spare(game, site(depot), IRON, hauler));
    }

    @Test
    void goodsAboardAreAlreadyOnTheirWay() {
        Drone carrying = LogisticsKit.hauler(game, factory);
        carrying.itemCargo.put(IRON, 10);

        assertEquals(Map.of(IRON, 6, TITANIUM, 8), plan(hauler, factory));
    }

    @Test
    void aSmallHoldTakesWhatItCanCarry() {
        DroneType tiny = new DroneType(AutomationKit.item("DRONE_LOGISTICS"), EnumSet.of(DroneType.Ability.HAUL),
            new DroneType.Look(DroneType.Model.LOGISTICS, new float[]{1f, 1f, 1f}), new DroneType.Hold(1.0, 100.0));
        Drone small = new Drone(99, tiny, game.currentSystemId, game.ship.position);
        small.logisticsSiteId = factory.id;

        assertEquals(Map.of(IRON, 5), plan(small, factory));
    }

    @Test
    void theFactoryThatHasWaitedLongestIsServedFirst() {
        depot.inventory.items.clear();
        LogisticsKit.give(depot, 16, 0);
        requests(factory);
        game.starSystem.update(1.0f);
        PlayerStructure later = LogisticsKit.plateFactory(game, 60f);
        Drone laterHauler = LogisticsKit.hauler(game, later);

        assertEquals(Map.of(), plan(laterHauler, later));
        assertEquals(Map.of(IRON, 16), plan(hauler, factory));
    }

    @Test
    void goodsNeverShuttleBackAndForth() {
        depot.inventory.items.clear();
        PlayerStructure other = LogisticsKit.plateFactory(game, 60f);
        LogisticsKit.give(other, 40, 20);
        Drone otherHauler = LogisticsKit.hauler(game, other);
        int[] lowest = {Integer.MAX_VALUE};

        for (int second = 0; second < 240; second++) {
            AutomationKit.fly(game, 1.0);
            lowest[0] = Math.min(lowest[0], LogisticsKit.count(other, IRON));
        }

        assertEquals(List.of(16, 8), List.of(LogisticsKit.count(factory, IRON), LogisticsKit.count(factory, TITANIUM)));
        assertEquals(List.of(24, 12), List.of(LogisticsKit.count(other, IRON), LogisticsKit.count(other, TITANIUM)));
        assertTrue(lowest[0] >= 16, "the other factory went below its own buffer: " + lowest[0]);
        assertTrue(hauler.itemCargo.isEmpty() && otherHauler.itemCargo.isEmpty());
        assertEquals(Drone.State.LOGISTICS_STANDBY, otherHauler.state);
    }
}
