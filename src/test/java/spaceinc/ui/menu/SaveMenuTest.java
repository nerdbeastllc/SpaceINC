package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

/**
 * The save screen, driven with the mouse and keyboard.
 */
class SaveMenuTest {
    private GameState game;
    private TestUi player;

    @BeforeEach
    void openThePauseMenu() {
        TestSandbox.empty();
        game = TestGames.sol();
        game.gameName = "GAME";
        player = new TestUi(game);
        player.key(GLFW_KEY_ESCAPE);
    }

    private void openSaveScreen() {
        player.click(PauseMenu.button(game, PauseMenu.Item.SAVE));
    }

    private void rename(String name) {
        while (!game.saveNameInput.isEmpty()) player.key(GLFW_KEY_BACKSPACE);
        player.type(name);
    }

    /** Whether the save screen is still up, waiting for an answer about this save. */
    private List<Object> screen() {
        return java.util.Arrays.asList(game.menuSubMode, game.saveToOverwrite, game.pauseMenuOpen);
    }

    private static List<Object> asking(String saveName) {
        return java.util.Arrays.asList(SaveMenu.MODE, saveName, true);
    }

    @Test
    void theScreenOffersTheGamesNameAndThePlayersOwnSaves() {
        for (String name : List.of("ALPHA", "ALPHA-autosave", "BRAVO", "BRAVO-autosave-2")) {
            PersistenceFiles.saveWithCredits(game, name, 1);
        }
        game.saveScroll = 3;

        openSaveScreen();

        assertEquals(List.of("ALPHA", "BRAVO"), game.availableSaves);
        assertEquals("GAME", game.saveNameInput);
        assertEquals(0, game.saveScroll);
        assertEquals(asking(null), screen());
    }

    @Test
    void anEarlierQuestionIsForgottenWhenTheScreenOpens() {
        game.saveToOverwrite = "OLD";

        openSaveScreen();

        assertNull(game.saveToOverwrite);
    }

    @ParameterizedTest
    @CsvSource({
        "alpha one, ALPHA ONE",
        "a*b/c.d:e, ABCDE",
        "x_y-z 9, X_Y-Z 9",
        "abcdefghijklmnopqrstuvwxyz, ABCDEFGHIJKLMNOPQRST",
    })
    void typingBuildsASafeNameInCapitals(String typed, String shown) {
        openSaveScreen();

        rename(typed);

        assertEquals(shown, game.saveNameInput);
    }

    @Test
    void backspaceOnAnEmptyNameDoesNothing() {
        openSaveScreen();
        rename("");

        player.key(GLFW_KEY_BACKSPACE);
        player.key(GLFW_KEY_A);

        assertEquals("", game.saveNameInput);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "SETTINGS", "LOAD"})
    void typingGoesNowhereAwayFromTheSaveScreen(String mode) {
        game.menuSubMode = mode;
        game.saveNameInput = "KEEP";

        player.type("x");
        player.key(GLFW_KEY_BACKSPACE);
        player.key(GLFW_KEY_ENTER);

        assertEquals("KEEP", game.saveNameInput);
        assertEquals(List.of(), SaveManager.listSaveNames());
    }

    @Test
    void typingGoesNowhereOnceThePauseMenuIsClosed() {
        game.menuSubMode = SaveMenu.MODE;
        game.pauseMenuOpen = false;
        game.saveNameInput = "KEEP";

        player.type("x");
        SaveMenu.key(game, GLFW_KEY_ENTER);

        assertEquals("KEEP", game.saveNameInput);
        assertEquals(List.of(), SaveManager.listSaveNames());
    }

    @Test
    void aNewNameSavesAtOnceAndNamesTheGame() {
        openSaveScreen();
        rename("alpha one");
        game.credits = 100;

        player.click(SaveMenu.saveButton(game));

        assertEquals(100, PersistenceFiles.savedCredits("ALPHA_ONE"));
        assertEquals("ALPHA_ONE", game.gameName);
        assertEquals("SAVED GAME: ALPHA_ONE.PB", game.statusMsg);
        assertEquals(java.util.Arrays.asList(null, null, false), screen());
    }

    @Test
    void enterSavesToo() {
        openSaveScreen();

        player.key(GLFW_KEY_ENTER);

        assertEquals(List.of("GAME"), SaveManager.listSaveNames());
    }

    @Test
    void anEmptyNameSavesAsQuicksave() {
        openSaveScreen();
        rename("");

        player.click(SaveMenu.saveButton(game));

        assertEquals(List.of("quicksave"), SaveManager.listSaveNames());
    }

    @ParameterizedTest
    @CsvSource({"alpha-autosave, ALPHA", "ALPHA-AUTOSAVE-3, ALPHA"})
    void anAutosavesEndingIsDroppedFromTheName(String typed, String saved) {
        openSaveScreen();
        rename(typed);

        player.click(SaveMenu.saveButton(game));

        assertEquals(List.of(saved), SaveManager.listSaveNames());
    }

    private void askToReplaceAlpha() {
        PersistenceFiles.saveWithCredits(game, "ALPHA", 100);
        game.credits = 200;
        openSaveScreen();
        rename("alpha");
        player.click(SaveMenu.saveButton(game));
    }

    @Test
    void anExistingSaveIsNotReplacedWithoutAsking() {
        askToReplaceAlpha();

        assertEquals(asking("ALPHA"), screen());
        assertEquals(100, PersistenceFiles.savedCredits("ALPHA"));
    }

    @Test
    void whileAskingNeitherASecondClickNorTheKeyboardConfirms() {
        askToReplaceAlpha();

        player.click(SaveMenu.saveButton(game));
        player.click(5f, 5f);
        player.key(GLFW_KEY_ENTER);
        player.key(GLFW_KEY_BACKSPACE);
        player.type("x");

        assertEquals(asking("ALPHA"), screen());
        assertEquals("ALPHA", game.saveNameInput);
        assertEquals(100, PersistenceFiles.savedCredits("ALPHA"));
    }

    @Test
    void overwriteReplacesTheSave() {
        askToReplaceAlpha();

        player.click(SaveMenu.overwriteButton(game));

        assertEquals(200, PersistenceFiles.savedCredits("ALPHA"));
        assertEquals(java.util.Arrays.asList(null, null, false), screen());
    }

    @Test
    void cancellingTheQuestionKeepsTheSave() {
        askToReplaceAlpha();

        player.click(SaveMenu.keepButton(game));

        assertEquals(asking(null), screen());
        assertEquals(100, PersistenceFiles.savedCredits("ALPHA"));
    }

    @Test
    void escapeGoesBackOneStepAtATime() {
        askToReplaceAlpha();

        player.key(GLFW_KEY_ESCAPE);
        assertEquals(asking(null), screen());
        player.key(GLFW_KEY_ESCAPE);

        assertEquals(java.util.Arrays.asList(null, null, true), screen());
        assertEquals(100, PersistenceFiles.savedCredits("ALPHA"));
    }

    @Test
    void cancelGoesBackToTheMenuAndKeepsTheGamesName() {
        openSaveScreen();
        rename("other");

        player.click(SaveMenu.cancelButton(game));

        assertEquals(java.util.Arrays.asList(null, null, true), screen());
        assertEquals("GAME", game.gameName);
        assertEquals(List.of(), SaveManager.listSaveNames());
    }

    @Test
    void clickingASaveInTheScrolledListFillsInItsName() {
        for (int i = 1; i <= 8; i++) PersistenceFiles.saveWithCredits(game, "SLOT_" + i, i);
        openSaveScreen();
        player.ui.handleScroll(-1, 700f, 450f);

        player.click(SaveMenu.row(game, 4));

        assertEquals("SLOT_6", game.saveNameInput);
        assertEquals(asking(null), screen());
    }

    @Test
    void aFailedSaveIsReportedAndTheScreenStays() {
        openSaveScreen();
        PersistenceFiles.block(PersistenceFiles.SAVES.resolve("OTHER.pb").resolve("deeper"));
        rename("other");
        player.click(SaveMenu.saveButton(game));

        player.click(SaveMenu.overwriteButton(game));

        assertTrue(game.statusMsg.startsWith("SAVE FAILED: "), game.statusMsg);
        assertEquals(asking(null), screen());
        assertEquals("GAME", game.gameName);
    }

    @ParameterizedTest
    @CsvSource({"640, 400", "1440, 900", "2560, 1440"})
    void everyPartIsInsideThePanelOnScreen(int width, int height) {
        game.resizeWindow(width, height);
        WindowRect panel = SaveMenu.panel(game);
        List<WindowRect> parts = List.of(SaveMenu.nameBox(game), SaveMenu.row(game, 0), SaveMenu.row(game, 4),
            SaveMenu.saveButton(game), SaveMenu.cancelButton(game));

        assertEquals(panel, panel.overlap(new WindowRect(0f, 0f, width, height)));
        parts.forEach(part -> assertEquals(part, part.overlap(panel)));
    }

    @Test
    void theQuestionsButtonsAreClearOfSave() {
        WindowRect save = SaveMenu.saveButton(game);

        for (WindowRect answer : List.of(SaveMenu.keepButton(game), SaveMenu.overwriteButton(game))) {
            WindowRect shared = answer.overlap(save);
            assertFalse(shared.width() > 0f && shared.height() > 0f);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"café", "étoile", "мир"})
    void theNameShownIsTheNameTheSaveGets(String typed) {
        openSaveScreen();
        rename(typed);
        String shown = game.saveNameInput;

        player.click(SaveMenu.saveButton(game));

        assertEquals(shown.isEmpty() ? "quicksave" : shown, game.gameName);
    }
}
