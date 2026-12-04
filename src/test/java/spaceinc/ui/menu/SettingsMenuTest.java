package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

class SettingsMenuTest {
    private GameState game;
    private TestUi player;
    /** Where the volume slider starts and its height, on a screen of the test window's size. */
    private float sliderLeft;
    private float sliderY;

    @BeforeEach
    void openSettings() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
        player.key(GLFW_KEY_ESCAPE);
        player.click(PauseMenu.button(game, PauseMenu.Item.SETTINGS));
        // The panel is 400 wide in the middle; the music slider is 352 long, 24 in and 90 down.
        sliderLeft = (TestGames.WIDTH - 400f) * 0.5f + 24f;
        sliderY = (TestGames.HEIGHT - SettingsMenu.PANEL_H) * 0.5f + SettingsMenu.MUSIC_SLIDER_Y + 5f;
    }

    private int savedVolume() {
        return PlayerSettings.load(PlayerSettings.FILE).getMusicVolume();
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "88, 25", "176, 50", "352, 100", "-6, 0", "358, 100"})
    void clickingTheSliderSetsAndSavesTheVolume(float along, int volume) {
        player.click(sliderLeft + along, sliderY);

        assertEquals(volume, game.settings.getMusicVolume());
        assertEquals(volume, savedVolume());
        assertFalse(game.draggingVolume);
    }

    @Test
    void theVolumeFollowsADragAndIsSavedOnRelease() {
        player.press(sliderLeft + 176f, sliderY);

        player.ui.handleMouseMove(sliderLeft + 264f, sliderY + 200f);

        assertEquals(75, game.settings.getMusicVolume());
        assertFalse(Files.exists(PersistenceFiles.SETTINGS));
        player.release(sliderLeft + 264f, sliderY + 200f);
        assertEquals(75, savedVolume());
    }

    @Test
    void movingTheMouseWithoutHoldingTheSliderChangesNothing() {
        player.ui.handleMouseMove(sliderLeft + 300f, sliderY);
        player.release(sliderLeft + 300f, sliderY);

        assertEquals(PlayerSettings.DEFAULT_MUSIC_VOLUME, game.settings.getMusicVolume());
        assertFalse(Files.exists(PersistenceFiles.SETTINGS));
    }

    @Test
    void leavingTheScreenMidDragStopsTheVolumeFollowing() {
        player.press(sliderLeft + 88f, sliderY);
        player.key(GLFW_KEY_ESCAPE);

        player.ui.handleMouseMove(sliderLeft + 300f, sliderY);
        player.release(sliderLeft + 300f, sliderY);

        assertEquals(25, savedVolume());
    }

    @Test
    void backReturnsToTheMenu() {
        float backY = (TestGames.HEIGHT - SettingsMenu.PANEL_H) * 0.5f + SettingsMenu.PANEL_H - 31f;

        player.click(TestGames.WIDTH * 0.5f, backY);

        assertEquals(null, game.menuSubMode);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void clickingElsewhereDoesNothing() {
        player.click(5f, 5f);

        assertEquals(SettingsMenu.MODE, game.menuSubMode);
        assertEquals(PlayerSettings.DEFAULT_MUSIC_VOLUME, game.settings.getMusicVolume());
    }

    @Test
    void aFailureToSaveIsReported() {
        PersistenceFiles.block(PersistenceFiles.SETTINGS);

        player.click(sliderLeft + 88f, sliderY);

        assertTrue(game.statusMsg.startsWith("COULD NOT SAVE SETTINGS: "), game.statusMsg);
        assertEquals(25, game.settings.getMusicVolume());
    }

    @Test
    void ledgerTipsCanBeTurnedOffAndBackOnAndAreSaved() {
        assertTrue(game.settings.ledgerTips());
        player.click(SettingsMenu.tipsButton(game));
        assertFalse(game.settings.ledgerTips());
        assertFalse(PlayerSettings.load(PlayerSettings.FILE).ledgerTips());
        player.click(SettingsMenu.tipsButton(game));
        assertTrue(PlayerSettings.load(PlayerSettings.FILE).ledgerTips());
    }
}
