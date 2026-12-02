package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the menu buttons look in each style. */
@GraphicsTest
class MenuButtonTest {
    private static final WindowRect AT = new WindowRect(600f, 300f, 240f, 40f);
    private static ScreenHud hud;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    private static BufferedImage draw(MenuButton.Style style) {
        GameState game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        hud.alsoDraw = () -> MenuButton.draw(hud, AT, "PRESS", style);
        return hud.picture(game);
    }

    @ParameterizedTest
    @CsvSource({ "NORMAL, 0x61E6FF", "QUIT, 0xEA4F52", "DISABLED, 0x29353E" })
    void eachStyleHasItsOwnBorder(MenuButton.Style style, int border) {
        BufferedImage picture = draw(style);

        int actual = ScreenPixels.at(picture, AT.x() + 100f, AT.y());

        assertEquals(ScreenPixels.red(border), ScreenPixels.red(actual), 16);
        assertEquals(ScreenPixels.blue(border), ScreenPixels.blue(actual), 16);
    }

    @Test
    void theLabelIsIndentedAndCentredFromTopToBottom() {
        draw(MenuButton.Style.NORMAL);

        ScreenHud.Label label = hud.exactly("PRESS");

        assertEquals(AT.x() + 20f, label.x());
        assertEquals(AT.y() + 13f, label.y());
    }

    @Test
    void aDisabledButtonsLabelIsDimmer() {
        BufferedImage normal = draw(MenuButton.Style.NORMAL);
        BufferedImage disabled = draw(MenuButton.Style.DISABLED);
        WindowRect label = new WindowRect(AT.x() + 20f, AT.y() + 13f, 60f, 12f);

        assertTrue(ScreenPixels.count(normal, label, c -> ScreenPixels.brightness(c) > 600) > 40);
        assertEquals(0, ScreenPixels.count(disabled, label, c -> ScreenPixels.brightness(c) > 600));
    }
}
