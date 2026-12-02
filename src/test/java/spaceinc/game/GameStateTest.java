package spaceinc.game;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.items.ShipInventory;
import spaceinc.ship.Ship;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;
import spaceinc.ui.menu.LegalState;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStateTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    private StarSystem.MarketStation station() {
        return game.starSystem.marketStations.getFirst();
    }

    @ParameterizedTest
    @CsvSource({"800, 600, 800, 600", "0, 0, 1, 1", "-5, 300, 1, 300"})
    void theWindowIsNeverSmallerThanOnePixel(int width, int height, int expectedWidth, int expectedHeight) {
        game.resizeWindow(width, height);

        assertEquals(List.of(expectedWidth, expectedHeight), List.of(game.winWidth, game.winHeight));
    }

    @Test
    void resizingPutsSavedWindowsBackWhereTheyWereLeft() {
        game.settings.setWindowLayout(UiWindow.SHIP_INVENTORY.key, new WindowRect(900f, 500f, 460f, 300f));

        game.resizeWindow(600, 400);
        WindowRect squeezed = UiWindow.SHIP_INVENTORY.read(game);
        game.resizeWindow(1600, 1000);

        assertEquals(new WindowRect(140f, 100f, 460f, 300f), squeezed);
        assertEquals(new WindowRect(900f, 500f, 460f, 300f), UiWindow.SHIP_INVENTORY.read(game));
    }

    @Test
    void aStatusMessageShowsForAWhile() {
        game.setStatus("HELLO");

        assertEquals("HELLO", game.statusMsg);
        assertEquals(3.5f, game.statusTimer);
    }

    static Stream<Consumer<GameState>> pausingScreens() {
        return Stream.of(
            s -> s.atTitle = true,
            s -> s.pauseMenuOpen = true,
            s -> s.peril = Peril.DEAD,
            s -> s.peril = Peril.STRANDED,
            s -> s.legal.open(LegalState.Mode.ABOUT));
    }

    @ParameterizedTest
    @MethodSource("pausingScreens")
    void menusAndFullScreenNoticesPauseTheGame(Consumer<GameState> show) {
        assertFalse(game.isPaused());

        show.accept(game);

        assertTrue(game.isPaused());
    }

    @Test
    void gameWindowsDoNotPauseTheGame() {
        game.inventoryOpen = true;
        game.galaxyMapOpen = true;
        game.factoryOpen = true;

        assertFalse(game.isPaused());
    }

    @Test
    void eachStationKeepsItsOwnHangar() {
        StarSystem.MarketStation first = station();
        ShipInventory hangar = game.getHangarFor(first);

        assertSame(hangar, game.getHangarFor(first));
        assertEquals(List.of(), hangar.items);
        assertNotSame(hangar, game.getHangarFor(game.starSystem.marketStations.get(1)));
    }

    @Test
    void aStationRefineryStartsAsTheDefaultAndIsKept() {
        RefineryGraph refinery = game.getRefineryFor(station());

        assertSame(refinery, game.getRefineryFor(station()));
        assertEquals(RefineryGraph.createDefault().nodes.size(), refinery.nodes.size());
    }

    @Test
    void aStationFactoryStartsAsTheDefaultAndIsKept() {
        FactoryGraph factory = game.getFactoryFor(station());

        assertSame(factory, game.getFactoryFor(station().id));
        assertEquals(FactoryGraph.createDefault().nodes.size(), factory.nodes.size());
    }

    private List<Object> openFactory() {
        return Arrays.asList(game.factoryOpen, game.activeFactoryId, game.activeFactoryTitle,
            game.activeFactoryMaxAssemblers, game.activeFactoryHangar);
    }

    @Test
    void aStationFactoryUsesTheStationsHangarAndTwoAssemblers() {
        StarSystem.MarketStation station = station();

        game.openFactoryForStation(station);

        assertEquals(Arrays.asList(true, station.id, station.name, 2, game.getHangarFor(station)), openFactory());
        assertSame(station, game.activeStation);
        assertEquals("OPENED " + station.name + " FACTORY (MAX 2 ASSEMBLERS)", game.statusMsg);
    }

    @Test
    void anOrbitalFactoryUsesItsOwnStorageAndSixAssemblers() {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_1", "SOL", StructureType.ORBITAL_FACTORY,
            game.ship.position);

        game.openFactoryForStructure(ps);

        assertEquals(Arrays.asList(true, "PSTRUCT_1", "ORBITAL FACTORY", 6, ps.inventory), openFactory());
        assertEquals("OPENED ORBITAL FACTORY FACTORY (MAX 6 ASSEMBLERS)", game.statusMsg);
    }

    /** Leaves behind the things that belong to the system the ship is in. */
    private void useThingsHere() {
        game.unconfirmedJumpId = "VEGA";
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);
        game.objectList.scroll = 4;
        game.activeStation = station();
        game.stationHangarOpen = true;
        game.refineryOpen = true;
        game.wiringFromNodeId = 2;
        game.draggingRefineryNodeId = 3;
        game.refineryDropdownNodeId = 1;
        game.marketMode = "SELL";
        game.ship.position.set(1f, 2f, 3f);
        game.ship.velocity.set(4f, 0f, 4f);
        game.fleet.toggleSelected(1);
    }

    @Test
    void jumpingForgetsEverythingAboutTheSystemLeftBehind() {
        useThingsHere();

        game.jumpToSystem(game.galaxyMap.findById("SIRIUS"));

        Object[] left = {game.unconfirmedJumpId, game.selectedTarget, game.activeStation, game.marketMode,
            game.stationHangarOpen, game.refineryOpen, game.fleet.isSelected(1)};
        assertEquals(Arrays.asList(null, null, null, null, false, false, false), Arrays.asList(left));
        assertEquals(List.of(0, 0, 0, 0), List.of(game.objectList.scroll, game.wiringFromNodeId,
            game.draggingRefineryNodeId, game.refineryDropdownNodeId));
    }

    @Test
    void jumpingArrivesAtRestInTheNewSystem() {
        useThingsHere();

        game.jumpToSystem(game.galaxyMap.findById("SIRIUS"));

        assertEquals("SIRIUS", game.currentSystemId);
        assertEquals(Ship.arrivalPoint(), game.ship.position);
        assertEquals(0f, game.ship.velocity.length());
        assertEquals("JUMPED TO SIRIUS SYSTEM", game.statusMsg);
    }

    @Test
    void dronesLookForTheirTargetsAgainAfterAJump() {
        Drone drone = new Drone(1, DroneType.find("MINING"), "SOL", game.ship.position);
        drone.targetPosSupplier = () -> game.ship.position;
        game.deployedDrones.add(drone);

        game.jumpToSystem(game.galaxyMap.findById("SIRIUS"));

        assertEquals(null, drone.targetPosSupplier);
    }

    @Test
    void aGameWithoutAsteroidsCanStillJump() {
        game.asteroidField = null;

        game.jumpToSystem(game.galaxyMap.findById("CENTAURI"));

        assertEquals("CENTAURI", game.currentSystemId);
    }
}
