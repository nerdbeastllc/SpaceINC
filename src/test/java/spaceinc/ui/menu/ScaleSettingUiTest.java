package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.game.SystemScale;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.world.StarSystemConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

/** The system scale slider, its Apply button and the confirmation. */
class ScaleSettingUiTest {
    private GameState game;
    private TestUi player;
    private float sliderLeft;
    private float sliderY;

    @BeforeEach
    void openSettings() {
        TestSandbox.empty();
        game = TestGames.sol();
        game.gameName = "GAME";
        player = new TestUi(game);
        player.key(GLFW_KEY_ESCAPE);
        player.click(PauseMenu.button(game, PauseMenu.Item.SETTINGS));
        sliderLeft = (TestGames.WIDTH - 400f) * 0.5f + 24f;
        sliderY = (TestGames.HEIGHT - SettingsMenu.PANEL_H) * 0.5f + 167f;
    }

    private void moveSliderTo(int percent) {
        player.click(sliderLeft + SettingsMenu.SLIDER_W * SystemScale.level(percent), sliderY);
    }

    private int savedScale() {
        return PlayerSettings.load(PlayerSettings.FILE).getSystemScale();
    }

    private void apply() {
        player.click(SystemScaleMenu.applyButton(game));
    }

    @Test
    void theSliderStartsAtTheSavedScale() {
        assertEquals(100, game.pendingSystemScale);
    }

    @ParameterizedTest
    @CsvSource({"0, 40", "88, 80", "176, 120", "352, 200", "-6, 40", "358, 200", "15, 50"})
    void theSliderSnapsToTenPercentSteps(float along, int percent) {
        player.click(sliderLeft + along, sliderY);

        assertEquals(percent, game.pendingSystemScale);
    }

    @Test
    void movingTheSliderChangesNeitherTheSettingNorTheFile() {
        moveSliderTo(150);

        assertEquals(150, game.pendingSystemScale);
        assertEquals(100, game.settings.getSystemScale());
        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    @Test
    void theSliderFollowsADragInSteps() {
        player.press(sliderLeft + SettingsMenu.SLIDER_W * SystemScale.level(100), sliderY);

        player.ui.handleMouseMove(sliderLeft + SettingsMenu.SLIDER_W * SystemScale.level(160) + 2f, sliderY + 80f);

        assertEquals(160, game.pendingSystemScale);
        player.release(sliderLeft, sliderY);
        player.ui.handleMouseMove(sliderLeft + 300f, sliderY);
        assertEquals(160, game.pendingSystemScale);
    }

    @Test
    void applyDoesNothingWhileTheSliderIsAtTheSavedScale() {
        apply();

        assertEquals(SettingsMenu.MODE, game.menuSubMode);
    }

    @Test
    void applyAsksForConfirmationBeforeChangingAnything() {
        moveSliderTo(150);

        apply();

        assertEquals(ScaleConfirm.MODE, game.menuSubMode);
        assertEquals(100, game.settings.getSystemScale());
        assertFalse(Files.exists(PlayerSettings.FILE));
        assertFalse(game.quitRequested);
    }

    @Test
    void cancelPutsTheSliderBackWhereItWas() {
        moveSliderTo(150);
        apply();

        player.click(ScaleConfirm.cancelButton(game));

        assertEquals(SettingsMenu.MODE, game.menuSubMode);
        assertEquals(100, game.pendingSystemScale);
        assertEquals(100, game.settings.getSystemScale());
        assertFalse(game.quitRequested);
        assertFalse(Files.exists(PlayerSettings.FILE));
    }

    @Test
    void escapeCancelsTheConfirmationToo() {
        moveSliderTo(150);
        apply();

        player.key(GLFW_KEY_ESCAPE);

        assertEquals(SettingsMenu.MODE, game.menuSubMode);
        assertEquals(100, game.pendingSystemScale);
    }

    @Test
    void okAutosavesKeepsTheScaleAndAsksForTheGameToClose() {
        moveSliderTo(150);
        apply();

        player.click(ScaleConfirm.okButton(game));

        assertTrue(game.quitRequested);
        assertEquals(150, savedScale());
        assertTrue(SaveManager.listSaveNames().contains("GAME-autosave"));
    }

    @Test
    void theAutosaveRecordsTheScaleTheGameWasPlayedAt() throws Exception {
        moveSliderTo(150);
        apply();

        player.click(ScaleConfirm.okButton(game));

        assertEquals(StarSystemConfig.distanceScale(), SaveManager.loadGame("GAME-autosave").distanceScale);
    }

    @Test
    void ifTheGameCannotBeSavedNothingChangesAndTheGameStaysOpen() {
        PersistenceFiles.block(PersistenceFiles.SAVES.resolve("autosave.tmp"));
        moveSliderTo(150);
        apply();

        player.click(ScaleConfirm.okButton(game));

        assertFalse(game.quitRequested);
        assertEquals(100, game.settings.getSystemScale());
        assertEquals(SettingsMenu.MODE, game.menuSubMode);
        assertTrue(game.statusMsg.startsWith("SYSTEM SCALE NOT CHANGED"), game.statusMsg);
    }

    @Test
    void ifTheSettingCannotBeSavedTheGameStaysOpenAtTheOldScale() {
        PersistenceFiles.block(PersistenceFiles.SETTINGS);
        moveSliderTo(150);
        apply();

        player.click(ScaleConfirm.okButton(game));

        assertFalse(game.quitRequested);
        assertEquals(100, game.settings.getSystemScale());
        assertTrue(game.statusMsg.startsWith("SYSTEM SCALE NOT CHANGED"), game.statusMsg);
    }

    @Test
    void reopeningTheScreenShowsTheSavedScaleNotAnUnappliedOne() {
        moveSliderTo(150);
        player.key(GLFW_KEY_ESCAPE);

        player.click(PauseMenu.button(game, PauseMenu.Item.SETTINGS));

        assertEquals(100, game.pendingSystemScale);
    }

    @Test
    void fromTheMainMenuThereIsNothingToAutosaveButTheScaleIsStillKept() {
        TitleMenu.open(game);
        SettingsMenu.open(game);
        moveSliderTo(80);
        apply();

        player.click(ScaleConfirm.okButton(game));

        assertTrue(game.quitRequested);
        assertEquals(80, savedScale());
        assertTrue(SaveManager.listSaveNames().isEmpty());
    }
}
