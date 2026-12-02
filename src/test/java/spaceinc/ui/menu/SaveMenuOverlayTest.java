package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The save screen and the question asked before a save is replaced. */
@GraphicsTest
class SaveMenuOverlayTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void openSaveScreen() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        game.pauseMenuOpen = true;
        SaveMenu.open(game);
        game.saveNameInput = "ALPHA";
    }

    @Test
    void theNameBeingTypedIsShownWithACursor() {
        ui.type("2");

        assertTrue(hud.show(game).says("ALPHA2_"));
        assertTrue(hud.says("NO SAVED GAMES YET"));
    }

    private void listSaves(int count) {
        game.availableSaves = IntStream.range(0, count).mapToObj(i -> "GAME_" + i).toList();
    }

    @Test
    void earlierSavesAreListedFromTheScrollPosition() {
        listSaves(12);
        game.saveScroll = 2;

        hud.show(game);

        assertTrue(hud.says("OR PICK A SAVED GAME TO OVERWRITE:"));
        assertEquals(List.of("GAME_2.PB", "GAME_3.PB", "GAME_4.PB", "GAME_5.PB", "GAME_6.PB"),
            hud.texts().stream().filter(t -> t.endsWith(".PB")).toList());
        assertTrue(hud.says("SCROLL FOR MORE: 3-7 OF 12"));
    }

    @Test
    void theSaveMatchingTheTypedNameIsMarked() {
        listSaves(2);
        game.saveNameInput = "game_1";

        hud.show(game);

        assertEquals(HudOverlay.GOLD, hud.exactly("GAME_1.PB").color());
        assertEquals(HudOverlay.WHITE, hud.exactly("GAME_0.PB").color());
    }

    @Test
    void clickingAListedSaveFillsInItsName() {
        listSaves(3);

        hud.click(ui, "GAME_2.PB");

        assertEquals("GAME_2", game.saveNameInput);
    }

    @Test
    void theSaveButtonWritesTheGame() {
        hud.click(ui, "SAVE");

        assertTrue(SaveManager.exists("ALPHA"));
        assertFalse(game.pauseMenuOpen);
    }

    @Test
    void theCancelButtonGoesBackToThePauseMenu() {
        hud.click(ui, "CANCEL");

        assertNull(game.menuSubMode);
        assertTrue(hud.show(game).says("SPACEINC MENU"));
    }

    @Test
    void replacingASaveAsksFirstAndEachAnswerIsWhereItIsDrawn() {
        game.saveToOverwrite = "ALPHA";

        hud.show(game);
        assertTrue(hud.says("OVERWRITE THIS SAVE?"));
        assertTrue(hud.says("ALPHA.PB"));
        assertTrue(hud.says("THE EARLIER SAVED GAME WILL BE LOST."));
        assertFalse(hud.says("SAVE FILE NAME:"));
        hud.click(ui, "CANCEL");
        assertNull(game.saveToOverwrite);
        game.saveToOverwrite = "ALPHA";
        hud.click(ui, "OVERWRITE");

        assertTrue(SaveManager.exists("ALPHA"));
        assertFalse(game.pauseMenuOpen);
    }
}
