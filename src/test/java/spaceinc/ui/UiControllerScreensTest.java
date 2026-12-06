package spaceinc.ui;

import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.SurvivalLayout;
import spaceinc.ui.menu.LegalLayout;
import spaceinc.ui.menu.LegalState;
import spaceinc.ui.menu.LoadMenu;
import spaceinc.ui.menu.ModeMenu;
import spaceinc.ui.menu.PauseMenu;
import spaceinc.ui.menu.SaveMenu;
import spaceinc.ui.menu.SettingsMenu;
import spaceinc.ui.menu.TitleMenu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/** Clicks and the wheel on the screens that stand in front of the game. */
class UiControllerScreensTest {
    private GameState game;
    private TestUi ui;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
    }

    @Test
    void acceptingTheAgreementStartsTheGame() {
        game.legal.open(LegalState.Mode.ACCEPT);

        ui.click(LegalLayout.of(game).acceptButton());

        assertFalse(game.legal.isOpen());
        assertFalse(ui.quit);
    }

    @Test
    void decliningTheAgreementClosesTheGame() {
        game.legal.open(LegalState.Mode.ACCEPT);

        ui.click(LegalLayout.of(game).declineButton());

        assertTrue(ui.quit);
    }

    @Test
    void theQuitButtonOfTheMainMenuClosesTheGame() {
        TitleMenu.open(game);

        ui.click(TitleMenu.button(game, TitleMenu.Item.SETTINGS));
        assertEquals(SettingsMenu.MODE, game.menuSubMode);
        assertFalse(ui.quit);
        game.menuSubMode = null;
        ui.click(TitleMenu.button(game, TitleMenu.Item.QUIT));

        assertTrue(ui.quit);
    }

    @Test
    void newGameOnTheMainMenuStartsPlaying() {
        TitleMenu.open(game);

        ui.click(TitleMenu.button(game, TitleMenu.Item.NEW_GAME));
        assertEquals(ModeMenu.MODE, game.menuSubMode);
        ui.click(ModeMenu.button(game, GameMode.STORY));

        assertFalse(game.atTitle);
        assertFalse(ui.quit);
    }

    @Test
    void theRescueButtonTowsTheShipToAStation() {
        game.peril = Peril.STRANDED;
        int before = game.credits;

        ui.click(SurvivalLayout.rescueButton(game));

        assertEquals(Peril.NONE, game.peril);
        assertTrue(game.credits < before);
    }

    @Test
    void newGameOnTheGameOverScreenStartsAgain() {
        game.peril = Peril.DEAD;

        ui.click(SurvivalLayout.newGameButton(game));
        ui.release(0f, 0f);

        assertEquals(Peril.NONE, game.peril);
        assertEquals("STARTED A NEW GAME", game.statusMsg);
    }

    @Test
    void resumeOnThePauseMenuReturnsToTheGame() {
        game.pauseMenuOpen = true;

        ui.click(PauseMenu.button(game, PauseMenu.Item.CONTINUE));

        assertFalse(game.pauseMenuOpen);
        assertFalse(ui.quit);
    }

    @Test
    void quitOnThePauseMenuClosesTheGame() {
        game.pauseMenuOpen = true;

        ui.click(PauseMenu.button(game, PauseMenu.Item.QUIT));

        assertTrue(ui.quit);
    }

    @Test
    void aScreenOpenedFromThePauseMenuGetsTheClicks() {
        game.pauseMenuOpen = true;
        ui.click(PauseMenu.button(game, PauseMenu.Item.SAVE));
        assertEquals(SaveMenu.MODE, game.menuSubMode);

        ui.click(SaveMenu.cancelButton(game));

        assertNull(game.menuSubMode);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void nothingInSpaceCanBeClickedThroughThePauseMenu() {
        game.pauseMenuOpen = true;

        ui.click(TestGames.WIDTH * 0.5f, 20f);

        assertNull(game.selectedTarget);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void aRepeatedMouseButtonEventDoesNothing() {
        game.pauseMenuOpen = true;
        WindowRect quit = PauseMenu.button(game, PauseMenu.Item.QUIT);

        ui.ui.handleLeftButton(GLFW_REPEAT, 0, quit.x() + 5f, quit.y() + 5f);
        ui.ui.handleRightButton(GLFW_REPEAT, 5f, 5f);

        assertFalse(ui.quit);
        assertFalse(game.rightDragging);
    }

    @Test
    void theWheelScrollsTheAgreement() {
        game.legal.open(LegalState.Mode.ACCEPT);
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(-1, 10f, 10f);

        assertEquals(3, game.legal.scroll);
        assertEquals(zoom, game.camera.getZoom());
    }

    private void listSaves(int count) {
        game.availableSaves = java.util.stream.IntStream.range(0, count).mapToObj(i -> "SAVE_" + i).toList();
    }

    @Test
    void theWheelScrollsAListOfSaves() {
        game.pauseMenuOpen = true;
        game.menuSubMode = LoadMenu.MODE;
        listSaves(20);

        ui.ui.handleScroll(-1, 10f, 10f);

        assertEquals(1, game.saveScroll);
    }

    @Test
    void theWheelDoesNotZoomOnTheMainMenu() {
        TitleMenu.open(game);
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(3, 10f, 10f);

        assertEquals(zoom, game.camera.getZoom());
    }
}
