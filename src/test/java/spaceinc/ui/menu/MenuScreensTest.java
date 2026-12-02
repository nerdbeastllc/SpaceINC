package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuScreensTest {
    private GameState game;

    @BeforeEach
    void pauseTheGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        game.pauseMenuOpen = true;
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "OTHER"})
    void withNoScreenOpenTheClickIsLeftToTheMenu(String mode) {
        game.menuSubMode = mode;

        assertFalse(MenuScreens.click(game, 5f, 5f));
    }

    @Test
    void theSaveScreenGetsItsClicks() {
        SaveMenu.open(game);
        WindowRect cancel = SaveMenu.cancelButton(game);

        assertTrue(MenuScreens.click(game, cancel.x() + 5f, cancel.y() + 5f));
        assertEquals(null, game.menuSubMode);
    }

    @Test
    void theLoadScreenGetsItsClicks() {
        LoadMenu.open(game);
        WindowRect back = LoadMenu.backButton(game);

        assertTrue(MenuScreens.click(game, back.x() + 5f, back.y() + 5f));
        assertEquals(null, game.menuSubMode);
    }

    @Test
    void theSettingsScreenGetsItsClicks() {
        game.menuSubMode = SettingsMenu.MODE;
        float sliderLeft = (game.winWidth - 400f) * 0.5f + 24f;

        assertTrue(MenuScreens.click(game, sliderLeft, (game.winHeight - SettingsMenu.PANEL_H) * 0.5f + SettingsMenu.MUSIC_SLIDER_Y + 5f));

        assertEquals(0, game.settings.getMusicVolume());
        assertTrue(game.draggingVolume);
    }
}
