package spaceinc.game;

import spaceinc.config.ItemCatalog;
import spaceinc.items.ModSpec;
import spaceinc.save.PersistenceSavedGame;
import spaceinc.save.PersistenceSavedPart;
import spaceinc.save.SaveManager;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.menu.LoadMenu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameLoaderTest {
    private GameState game;

    @BeforeEach
    void noSaves() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    @ParameterizedTest
    @CsvSource({"ALPHA, ALPHA", "ALPHA-autosave, ALPHA", "ALPHA-autosave-3, ALPHA"})
    void aLoadedGameTakesItsNameFromTheSave(String saveName, String gameName) throws IOException {
        SaveManager.saveGame(saveName, game);

        GameLoader.load(game, saveName);

        assertEquals(gameName, game.gameName);
        assertEquals("LOADED SAVE: " + saveName + ".PB (V1)", game.statusMsg);
    }

    /** Opens everything that a replaced game could have left open. */
    private void openEverything() {
        game.atTitle = true;
        game.peril = Peril.DEAD;
        game.menuSubMode = LoadMenu.MODE;
        game.pauseMenuOpen = true;
        game.galaxyMapOpen = true;
        game.factoryOpen = true;
        game.fleet.open = true;
        game.buildMenuOpen = true;
        game.placingStructureType = StructureType.STORAGE_DEPOT;
        game.shipMenuOpen = true;
        game.droneMenuTarget = game.ship.inventory.items.getFirst();
        game.draggingItem = game.ship.inventory.items.getFirst();
        game.splitSourceItem = game.ship.inventory.items.getFirst();
        game.splitDialogTarget = game.ship.inventory.items.getFirst();
        game.refineryOpen = true;
        game.stationHangarOpen = true;
        game.marketMode = "BUY";
    }

    private List<Object> whatIsOpen() {
        Object[] state = {game.atTitle, game.peril != Peril.NONE, game.menuSubMode, game.pauseMenuOpen,
            game.galaxyMapOpen, game.factoryOpen, game.fleet.open, game.buildMenuOpen, game.placingStructureType,
            game.shipMenuOpen, game.droneMenuTarget, game.draggingItem, game.splitSourceItem,
            game.splitDialogTarget, game.refineryOpen, game.stationHangarOpen, game.marketMode};
        return Arrays.stream(state).filter(o -> o != null && !Boolean.FALSE.equals(o)).toList();
    }

    @Test
    void loadingClosesWhateverWasOpen() throws IOException {
        SaveManager.saveGame("A", game);
        openEverything();

        GameLoader.load(game, "A");

        assertEquals(List.of(), whatIsOpen());
    }

    @Test
    void aNewGameClosesWhateverWasOpen() {
        openEverything();

        GameLoader.newGame(game);

        assertEquals(List.of(), whatIsOpen());
    }

    @Test
    void loadingStartsTheAutosaveWaitAgain() throws IOException {
        SaveManager.saveGame("A", game);
        game.autosave.update(game, 299f);

        GameLoader.load(game, "A");
        game.autosave.update(game, 299f);

        assertEquals(List.of("A"), SaveManager.listSaveNames());
    }

    @Test
    void whatTheOldGameHadIsReplacedNotAddedTo() throws IOException {
        SaveManager.saveGame("BARE", game);
        GameState busy = PersistenceSavedGame.create();

        GameLoader.load(busy, "BARE");

        for (PersistenceSavedPart part : PersistenceSavedPart.values()) {
            if (part != PersistenceSavedPart.NEXT_IDS) assertEquals(part.of(game), part.of(busy), part.name());
        }
    }

    @Test
    void newDronesAndStructuresAreNumberedAfterTheLoadedOnes() throws IOException {
        SaveManager.saveGame("FULL", PersistenceSavedGame.create());

        GameLoader.load(game, "FULL");

        assertEquals(List.of(10, 8), List.of(game.nextDroneId, game.nextStructureId));
    }

    @Test
    void numberingStartsAgainForASaveWithoutAny() throws IOException {
        SaveManager.saveGame("BARE", game);
        GameState busy = PersistenceSavedGame.create();

        GameLoader.load(busy, "BARE");

        assertEquals(List.of(1, 1), List.of(busy.nextDroneId, busy.nextStructureId));
    }

    @Test
    void fittedModificationsCountTowardsTheShipsCapacity() throws IOException {
        ModSpec expander = ItemCatalog.get().mods.values().stream()
            .filter(mod -> mod.stat("cargoMass") > 0).findFirst().orElseThrow();
        game.ship.fitting.fit(expander.slotType(), 0, expander);
        SaveManager.saveGame("BIG", game);
        GameState other = TestGames.sol();

        GameLoader.load(other, "BIG");

        assertEquals(other.ship.inventory.baseMaxMassKg + expander.stat("cargoMass"),
            other.ship.inventory.maxMassKg);
    }

    @Test
    void loadingClearsTheSelectedItem() throws IOException {
        SaveManager.saveGame("A", game);
        game.ship.inventory.selectedItem = game.ship.inventory.items.getFirst();

        GameLoader.load(game, "A");

        assertEquals(null, game.ship.inventory.selectedItem);
    }

    @ParameterizedTest
    @CsvSource({"PLACE", "SHIP", "TANKS", "CARGO", "FITTING", "HANGARS", "DRONES", "REFINERIES",
        "FACTORIES", "STRUCTURES", "MARKET"})
    void aNewGameStartsLikeTheVeryFirst(PersistenceSavedPart part) {
        GameState busy = PersistenceSavedGame.create();

        GameLoader.newGame(busy);

        assertEquals(part.of(TestGames.sol()), part.of(busy));
    }

    @Test
    void aNewGameHasStartingMoneyAndAnUnusedName() throws IOException {
        SaveManager.saveGame("SAVE_1", game);
        game.credits = 5;

        GameLoader.newGame(game);

        assertEquals(ItemCatalog.get().economy.startingCredits(), game.credits);
        assertEquals("SAVE_2", game.gameName);
        assertEquals("STARTED A NEW GAME", game.statusMsg);
    }
}
