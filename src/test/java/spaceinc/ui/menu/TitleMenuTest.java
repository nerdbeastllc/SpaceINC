package spaceinc.ui.menu;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.testsupport.PersistenceFiles;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleMenuTest {
    private GameState game;
    private TestUi player;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
    }

    private void choose(TitleMenu.Item item) {
        player.click(TitleMenu.button(game, item));
    }

    /** What is on screen: the menu, the screen opened from it, and the license. */
    private List<Object> screen() {
        return Arrays.asList(game.atTitle, game.menuSubMode, game.legal.mode, player.quit);
    }

    private static List<Object> shows(boolean atTitle, String mode, LegalState.Mode legal, boolean quit) {
        return Arrays.asList(atTitle, mode, legal, quit);
    }

    @Test
    void openingTheMenuClosesTheGameOnScreen() {
        game.inventoryOpen = true;
        game.fittingOpen = true;
        game.pauseMenuOpen = true;
        game.peril = Peril.DEAD;

        TitleMenu.open(game);

        assertEquals(List.of(true, false, false, false, Peril.NONE),
            List.of(game.atTitle, game.inventoryOpen, game.fittingOpen, game.pauseMenuOpen, game.peril));
        assertTrue(game.isPaused());
    }

    @Test
    void withNoSavesThereIsNothingToContinue() {
        TitleMenu.open(game);

        assertFalse(TitleMenu.isAvailable(game, TitleMenu.Item.CONTINUE));
        choose(TitleMenu.Item.CONTINUE);

        assertEquals(shows(true, null, LegalState.Mode.CLOSED, false), screen());
        assertEquals("", game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({"NEW_GAME", "LOAD", "SETTINGS", "LICENSE", "QUIT"})
    void everyOtherChoiceIsAlwaysAvailable(TitleMenu.Item item) {
        assertTrue(TitleMenu.isAvailable(game, item));
    }

    @Test
    void continueLoadsTheSaveWrittenLast() {
        PersistenceFiles.saveWithCredits(game, "OLDER", 111);
        PersistenceFiles.saveWithCredits(game, "NEWER-autosave", 222);
        PersistenceFiles.writtenAt("OLDER", 1000);
        PersistenceFiles.writtenAt("NEWER-autosave", 2000);
        TitleMenu.open(game);

        choose(TitleMenu.Item.CONTINUE);

        assertEquals(222, game.credits);
        assertEquals("NEWER", game.gameName);
        assertFalse(game.atTitle);
    }

    @Test
    void aSaveThatCannotBeContinuedKeepsTheMenuUp() {
        PersistenceFiles.writeBytes("BROKEN", "nonsense".getBytes());
        TitleMenu.open(game);

        choose(TitleMenu.Item.CONTINUE);

        assertTrue(game.atTitle);
        assertTrue(game.statusMsg.startsWith("LOAD FAILED"), game.statusMsg);
    }

    @Test
    void newGameAsksWhichMode() {
        TitleMenu.open(game);

        choose(TitleMenu.Item.NEW_GAME);

        assertEquals(shows(true, ModeMenu.MODE, LegalState.Mode.CLOSED, false), screen());
    }

    @ParameterizedTest
    @CsvSource({"STORY", "FREE_PLAY"})
    void aModeChosenStartsPlayingInIt(GameMode mode) {
        game.credits = 5;
        game.mode = mode == GameMode.STORY ? GameMode.FREE_PLAY : GameMode.STORY;
        TitleMenu.open(game);
        choose(TitleMenu.Item.NEW_GAME);

        player.click(ModeMenu.button(game, mode));

        assertEquals(shows(false, null, LegalState.Mode.CLOSED, false), screen());
        assertEquals(ItemCatalog.get().economy.startingCredits(), game.credits);
        assertEquals(mode, game.mode);
    }

    @Test
    void backFromTheModesIsTheMenu() {
        TitleMenu.open(game);
        choose(TitleMenu.Item.NEW_GAME);

        player.click(ModeMenu.backButton(game));

        assertEquals(shows(true, null, LegalState.Mode.CLOSED, false), screen());
    }

    @ParameterizedTest
    @CsvSource({"800, 600", "1280, 720"})
    void theModesFitTheirCard(int width, int height) {
        game.winWidth = width;
        game.winHeight = height;
        for (GameMode mode : GameMode.values()) {
            WindowRect at = ModeMenu.button(game, mode);
            for (String line : ModeMenu.about(mode)) {
                assertTrue((line.length() * 6f - 1f) * 1.05f <= 620f - 48f, line);
            }
            assertTrue(at.y() + at.height() < ModeMenu.backButton(game).y(), mode.name());
        }
    }

    @ParameterizedTest
    @CsvSource({"LOAD, LOAD, CLOSED", "SETTINGS, SETTINGS, CLOSED", "LICENSE, , ABOUT"})
    void otherChoicesOpenTheirScreenOverTheMenu(TitleMenu.Item item, String mode, LegalState.Mode legal) {
        TitleMenu.open(game);

        choose(item);

        assertEquals(shows(true, mode, legal, false), screen());
    }

    @Test
    void quitClosesTheGame() {
        TitleMenu.open(game);

        choose(TitleMenu.Item.QUIT);

        assertTrue(player.quit);
    }

    @Test
    void clickingBesideTheButtonsDoesNothing() {
        TitleMenu.open(game);

        assertTrue(TitleMenu.click(game, 5f, 5f));

        assertEquals(shows(true, null, LegalState.Mode.CLOSED, false), screen());
    }

    @Test
    void aScreenOpenOverTheMenuTakesTheClicks() {
        TitleMenu.open(game);
        choose(TitleMenu.Item.SETTINGS);

        // Where QUIT is on the menu underneath is the settings panel: the click goes to the
        // settings screen, which stays open, and the game keeps running.
        choose(TitleMenu.Item.QUIT);

        assertEquals(shows(true, SettingsMenu.MODE, LegalState.Mode.CLOSED, false), screen());
    }

    @Test
    void leavingAGameSavesItAndOffersToContinueIt() {
        game.gameName = "LEFT";

        TitleMenu.leaveGame(game);

        assertTrue(game.atTitle);
        assertEquals("LEFT-autosave", game.continueSave);
    }

    @Test
    void aGameThatCannotBeSavedIsNotLeft() {
        PersistenceFiles.block(PersistenceFiles.SAVES.resolve("autosave.tmp"));
        game.pauseMenuOpen = true;

        TitleMenu.leaveGame(game);

        assertFalse(game.atTitle);
        assertTrue(game.pauseMenuOpen);
    }

    @ParameterizedTest
    @CsvSource({"640, 480", "800, 600", "1440, 900", "2560, 1440"})
    void theButtonsFitTheWindowBelowTheName(int width, int height) {
        game.resizeWindow(width, height);
        float previousBottom = 130f;

        for (TitleMenu.Item item : TitleMenu.Item.values()) {
            WindowRect button = TitleMenu.button(game, item);
            assertTrue(button.y() >= previousBottom, item + " " + button);
            assertEquals(button, button.overlap(new WindowRect(0f, 0f, width, height)));
            previousBottom = button.y() + button.height();
        }
    }
}
