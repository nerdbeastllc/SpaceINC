package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

class PauseMenuTest {
    private GameState game;
    private TestUi player;

    @BeforeEach
    void pauseTheGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
        player.key(GLFW_KEY_ESCAPE);
    }

    private void choose(PauseMenu.Item item) {
        player.click(PauseMenu.button(game, item));
    }

    @ParameterizedTest
    @CsvSource({
        "CONTINUE, false, , CLOSED, false",
        "SAVE, true, SAVE, CLOSED, false",
        "LOAD, true, LOAD, CLOSED, false",
        "SETTINGS, true, SETTINGS, CLOSED, false",
        "CONTROLS, true, CONTROLS, CLOSED, false",
        "ABOUT, true, , ABOUT, false",
        "QUIT, true, , CLOSED, true",
    })
    void eachButtonDoesWhatItSays(PauseMenu.Item item, boolean paused, String mode, LegalState.Mode legal,
            boolean quit) {
        choose(item);

        assertEquals(Arrays.asList(paused, mode, legal, quit),
            Arrays.asList(game.pauseMenuOpen, game.menuSubMode, game.legal.mode, player.quit));
    }

    @Test
    void mainMenuSavesTheGameAndLeavesIt() {
        game.gameName = "LEFT";

        choose(PauseMenu.Item.MAIN_MENU);

        assertTrue(game.atTitle);
        assertEquals(List.of("LEFT-autosave"), SaveManager.listSaveNames());
    }

    @Test
    void clickingBesideTheButtonsDoesNothing() {
        assertTrue(PauseMenu.click(game, 5f, 5f));

        assertTrue(game.pauseMenuOpen);
        assertEquals(null, game.menuSubMode);
    }

    @ParameterizedTest
    @CsvSource({"640, 400", "1440, 900"})
    void theButtonsAreOnScreenAndApart(int width, int height) {
        game.resizeWindow(width, height);
        float previousBottom = 0f;

        for (PauseMenu.Item item : PauseMenu.Item.values()) {
            WindowRect button = PauseMenu.button(game, item);
            assertTrue(button.y() > previousBottom, item + " " + button);
            assertEquals(button, button.overlap(new WindowRect(0f, 0f, width, height)));
            previousBottom = button.y() + button.height();
        }
    }
}
