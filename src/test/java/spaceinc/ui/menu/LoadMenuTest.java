package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

class LoadMenuTest {
    private GameState game;
    private TestUi player;

    @BeforeEach
    void openThePauseMenu() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
        player.key(GLFW_KEY_ESCAPE);
    }

    private void openLoadScreen() {
        player.click(PauseMenu.button(game, PauseMenu.Item.LOAD));
    }

    private void eightSaves() {
        for (int i = 1; i <= 8; i++) PersistenceFiles.saveWithCredits(game, "SLOT_" + i, 1000 + i);
    }

    @Test
    void theScreenListsEverySaveAutosavesIncluded() {
        for (String name : List.of("B", "A-autosave")) PersistenceFiles.saveWithCredits(game, name, 1);
        game.saveScroll = 5;

        openLoadScreen();

        assertEquals(LoadMenu.MODE, game.menuSubMode);
        assertEquals(List.of("A-autosave", "B"), game.availableSaves);
        assertEquals(0, game.saveScroll);
    }

    @Test
    void clickingASaveLoadsIt() {
        eightSaves();
        openLoadScreen();
        player.ui.handleScroll(-1, 700f, 450f);
        player.ui.handleScroll(-1, 700f, 450f);

        player.click(LoadMenu.list(game).area(5));

        assertEquals(1008, game.credits);
        assertEquals("SLOT_8", game.gameName);
        assertEquals(false, game.pauseMenuOpen);
    }

    @Test
    void backReturnsToThePauseMenu() {
        openLoadScreen();

        player.click(LoadMenu.backButton(game));

        assertEquals(null, game.menuSubMode);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void clickingElsewhereDoesNothing() {
        eightSaves();
        openLoadScreen();
        int credits = game.credits;

        player.click(5f, 5f);

        assertEquals(LoadMenu.MODE, game.menuSubMode);
        assertEquals(credits, game.credits);
    }

    @Test
    void aSaveThatCannotBeLoadedKeepsTheScreenUp() {
        PersistenceFiles.writeBytes("BROKEN", "nonsense".getBytes());
        openLoadScreen();

        player.click(LoadMenu.list(game).area(0));

        assertEquals(LoadMenu.MODE, game.menuSubMode);
        assertTrue(game.statusMsg.startsWith("LOAD FAILED"), game.statusMsg);
    }

    @Test
    void theRowsStopShortOfTheBackButton() {
        WindowRect lastRow = LoadMenu.list(game).area(LoadMenu.list(game).rows() - 1);

        assertTrue(lastRow.y() + lastRow.height() < LoadMenu.backButton(game).y());
    }
}
