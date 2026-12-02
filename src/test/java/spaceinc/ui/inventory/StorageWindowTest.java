package spaceinc.ui.inventory;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageWindowTest {
    private GameState game;
    private StarSystem.MarketStation station;
    private PlayerStructure depot;

    @BeforeEach
    void aStationAndADepot() {
        game = TestGames.sol();
        station = game.starSystem.marketStations.get(0);
        depot = new PlayerStructure("PSTRUCT_1", "SOL", StructureType.STORAGE_DEPOT, new Vector3f());
        depot.proto = false;
        game.playerStructures.add(depot);
    }

    @ParameterizedTest
    @CsvSource({"true, true, false, true", "true, false, true, true", "true, false, false, false",
        "false, true, true, false"})
    void isOpenWhenShownAndThereIsSomethingToShow(boolean shown, boolean hasStation, boolean hasStructure,
                                                  boolean open) {
        game.stationHangarOpen = shown;
        game.activeStation = hasStation ? station : null;
        game.openStructure = hasStructure ? depot : null;

        assertEquals(open, StorageWindow.isOpen(game));
    }

    @Test
    void showingAStationOpensItsHangarBesideTheShipsCargo() {
        game.openStructure = depot;

        StorageWindow.showStation(game, station);

        assertTrue(StorageWindow.isOpen(game) && game.inventoryOpen);
        assertNull(game.openStructure);
        assertSame(game.getHangarFor(station), StorageWindow.inventory(game));
        assertEquals("OPENED " + station.name + " HANGAR", game.statusMsg);
    }

    @Test
    void aStationHangarIsTitledAfterTheStation() {
        StorageWindow.showStation(game, station);

        assertEquals(station.name + " HANGAR", StorageWindow.title(game));
        assertEquals("-> TO STATION", StorageWindow.sendLabel(game));
    }

    @Test
    void showingAStructureOpensItsOwnStorageWithoutAnyStation() {
        StorageWindow.showStructure(game, depot);

        assertTrue(StorageWindow.isOpen(game) && game.inventoryOpen);
        assertSame(depot.inventory, StorageWindow.inventory(game));
        assertEquals("OPENED ORBITAL STORAGE DEPOT STORAGE", game.statusMsg);
        assertTrue(game.stationHangars.isEmpty());
    }

    @Test
    void aStructureIsShownByItsTypeEvenWhileAStationIsInUse() {
        StorageWindow.showStructure(game, depot);
        game.activeStation = station;

        assertSame(depot.inventory, StorageWindow.inventory(game));
        assertEquals("ORBITAL STORAGE DEPOT", StorageWindow.title(game));
        assertEquals("-> TO STORAGE", StorageWindow.sendLabel(game));
    }

    @Test
    void aJumpClosesTheWindow() {
        StorageWindow.showStructure(game, depot);

        game.jumpToSystem(game.galaxyMap.findById("SIRIUS"));

        assertFalse(StorageWindow.isOpen(game));
        assertNull(game.openStructure);
    }

    @ParameterizedTest
    @CsvSource({"0, true", "22, true", "22.01, false", "200, false"})
    void cargoMovesOnlyWithinRangeOfAStructure(float km, boolean inRange) {
        StorageWindow.showStructure(game, depot);
        game.ship.position.set(0f, 0f, km);

        assertEquals(inRange, StorageWindow.isInRange(game));
    }

    @Test
    void beingTooFarFromAStructureIsReported() {
        StorageWindow.showStructure(game, depot);
        game.ship.position.set(0f, 30f, 40f);

        StorageWindow.isInRange(game);

        assertEquals("TOO FAR FROM STRUCTURE (50.0 KM > 22.0 KM)".replace('.', decimalPoint()), game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({"21, true", "23, false"})
    void cargoMovesOnlyWithinRangeOfAStation(float km, boolean inRange) {
        StorageWindow.showStation(game, station);
        game.ship.position.set(new Vector3f(station.position).add(km, 0f, 0f));

        assertEquals(inRange, StorageWindow.isInRange(game));
        assertEquals(!inRange, game.statusMsg.startsWith("TOO FAR FROM STATION ("));
    }

    /** Status distances are formatted for the player's own locale. */
    private static char decimalPoint() {
        return String.format("%.1f", 0.0).charAt(1);
    }
}
