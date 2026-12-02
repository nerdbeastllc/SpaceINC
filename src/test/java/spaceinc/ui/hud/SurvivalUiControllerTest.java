package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.save.SaveManager;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** Clicks on the rescue and game over screens, including their {@link Peril} states. */
class SurvivalUiControllerTest {
    private GameState game;

    @BeforeEach
    void sol() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    private void click(WindowRect area) {
        SurvivalUiController.click(game, area.x() + area.width() * 0.5f, area.y() + area.height() * 0.5f);
    }

    private void saveGame(String name, int credits) throws Exception {
        game.credits = credits;
        SaveManager.saveGame(name, game);
    }

    private void die() {
        game.availableSaves = SaveManager.listSaveNames();
        game.peril = Peril.DEAD;
        game.credits = 5;
    }

    @Test
    void theRescueButtonRescuesAStrandedShip() {
        game.peril = Peril.STRANDED;
        game.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 0.0);

        click(SurvivalLayout.rescueButton(game));

        assertEquals(Peril.NONE, game.peril);
        assertTrue(game.ship.tanks.isFull(ShipTanks.Tank.HYDROGEN));
    }

    @Test
    void aClickElsewhereLeavesAStrandedShipStranded() {
        game.peril = Peril.STRANDED;

        SurvivalUiController.click(game, 5f, 5f);

        assertEquals(Peril.STRANDED, game.peril);
        assertEquals("", game.statusMsg);
    }

    @Test
    void newGameStartsAfresh() {
        die();
        game.currentSystemId = "RIGEL";

        click(SurvivalLayout.newGameButton(game));

        assertEquals(Peril.NONE, game.peril);
        assertEquals("SOL", game.currentSystemId);
        assertEquals(ItemCatalog.get().economy.startingCredits(), game.credits);
    }

    @Test
    void mainMenuLeavesForTheTitle() {
        die();

        click(SurvivalLayout.mainMenuButton(game));

        assertTrue(game.atTitle);
    }

    @Test
    void clickingASaveLoadsIt() throws Exception {
        saveGame("RICH", 9999);
        die();

        click(SurvivalLayout.saveList(game).area(0));

        assertEquals(Peril.NONE, game.peril);
        assertEquals(9999, game.credits);
    }

    @Test
    void theSaveListCanBeScrolledToOlderSaves() throws Exception {
        for (int i = 0; i < 8; i++) saveGame("SAVE" + i, 1000 + i);
        die();
        TestUi ui = new TestUi(game);
        ui.ui.handleScroll(-1, 0f, 0f);
        ui.ui.handleScroll(-1, 0f, 0f);
        assertEquals(2, game.saveScroll);
        String lastShown = game.availableSaves.get(7);

        ui.click(SurvivalLayout.saveList(game).area(5));

        assertEquals(1000 + Integer.parseInt(lastShown.substring(4)), game.credits);
    }

    @Test
    void aClickElsewhereLeavesTheGameOver() throws Exception {
        saveGame("RICH", 9999);
        die();

        SurvivalUiController.click(game, 5f, 5f);

        assertEquals(Peril.DEAD, game.peril);
        assertEquals(5, game.credits);
    }

    @Test
    void thereIsNothingToClickWhileAllIsWell() {
        click(SurvivalLayout.newGameButton(game));
        click(SurvivalLayout.rescueButton(game));

        assertEquals("", game.statusMsg);
    }

    @ParameterizedTest
    @EnumSource(value = Peril.class, names = {"STRANDED", "DEAD"})
    void keysDoNothingWhileInPeril(Peril peril) {
        game.peril = peril;
        TestUi ui = new TestUi(game);

        ui.key(GLFW_KEY_ESCAPE);
        ui.key(GLFW_KEY_I);

        assertEquals(peril, game.peril);
        assertEquals(false, game.pauseMenuOpen || game.inventoryOpen);
    }

    @ParameterizedTest
    @EnumSource(Peril.class)
    void onlyPerilStopsTheGame(Peril peril) {
        game.peril = peril;

        assertEquals(peril != Peril.NONE, game.isPaused());
    }
}
