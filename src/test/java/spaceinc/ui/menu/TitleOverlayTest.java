package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The main menu as drawn. */
@GraphicsTest
class TitleOverlayTest {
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
    void openTitle() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        TitleMenu.open(game);
        game.statusMsg = "";
    }

    @Test
    void theMenuShowsTheGamesNameAndCopyright() {
        ScreenHud.Label name = hud.show(game).exactly("SPACEINC");

        assertEquals(game.winWidth * 0.5f, name.middleX(), 0.5f);
        assertTrue(name.y() > 0f);
        assertTrue(hud.says(LegalDocuments.COPYRIGHT));
    }

    @ParameterizedTest
    @EnumSource(TitleMenu.Item.class)
    void everyButtonIsDrawnOnItsPlace(TitleMenu.Item item) {
        ScreenHud.Label label = hud.show(game).exactly(item.label);

        assertTrue(TitleMenu.button(game, item).contains(label.middleX(), label.middleY()));
    }

    @Test
    void continueIsGreyedWhenThereIsNothingToContinue() {
        hud.show(game);

        assertTrue(hud.exactly("CONTINUE").color().r < 0.5f);
        assertEquals(HudOverlay.WHITE, hud.exactly("NEW GAME").color());
    }

    @Test
    void continueNamesTheSaveItWillLoad() throws Exception {
        SaveManager.saveGame("VOYAGE", game);
        TitleMenu.open(game);

        ScreenHud.Label save = hud.show(game).exactly("VOYAGE");

        assertEquals(HudOverlay.WHITE, hud.exactly("CONTINUE").color());
        assertTrue(TitleMenu.button(game, TitleMenu.Item.CONTINUE).contains(save.middleX(), save.middleY()));
        hud.click(ui, "CONTINUE");
        assertFalse(game.atTitle);
    }

    @Test
    void theQuitButtonStandsOut() {
        BufferedImage picture = hud.picture(game);
        WindowRect quit = TitleMenu.button(game, TitleMenu.Item.QUIT);

        int fill = ScreenPixels.at(picture, quit.x() + 5f, quit.y() + 20f);

        assertTrue(ScreenPixels.red(fill) > 2 * ScreenPixels.blue(fill));
    }

    @Test
    void aMessageIsShownAboveTheCopyright() {
        game.setStatus("LOAD FAILED: BROKEN");

        assertEquals(game.winHeight - 52f, hud.show(game).exactly("LOAD FAILED: BROKEN").y());
    }

    @Test
    void aScreenOpenedFromTheMenuReplacesItAndDimsThePicture() {
        hud.click(ui, "SETTINGS");
        hud.show(game);

        assertTrue(hud.says("MUSIC VOLUME"));
        assertFalse(hud.says("NEW GAME"));
        assertTrue(hud.fills.stream().anyMatch(f -> f.area().width() == game.winWidth
            && f.area().height() == game.winHeight));
    }

    @ParameterizedTest
    @EnumSource(value = TitleMenu.Item.class, names = { "LOAD", "LICENSE" })
    void theOtherButtonsOpenTheirScreens(TitleMenu.Item item) {
        hud.click(ui, item.label);

        assertTrue(hud.show(game).says(item == TitleMenu.Item.LOAD ? "NO SAVE FILES FOUND" : "THIRD PARTY"));
        assertFalse(ui.quit);
    }

    @Test
    void theQuitButtonQuits() {
        hud.click(ui, "QUIT");

        assertTrue(ui.quit);
    }
}
