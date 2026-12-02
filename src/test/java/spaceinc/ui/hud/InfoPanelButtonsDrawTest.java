package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.WorldGlSupport;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The info panel buttons appear where clicks on them are taken. */
@GraphicsTest
class InfoPanelButtonsDrawTest {
    /** The coloured line along the top of each button. */
    private static final int FIRST_EDGE = 26;
    private static final int SECOND_EDGE = 58;
    /** A column near the left end of a wide button and one in the narrow button. */
    private static final int WIDE = TestGames.WIDTH - 32 - 105;
    private static final int NARROW = TestGames.WIDTH - 32 - 110 - 6 - 50;

    private static HudOverlay hud;

    private GameState game;

    @BeforeAll
    static void createHud() {
        hud = new HudOverlay();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void sol() {
        game = TestGames.sol();
    }

    private TargetInfo planet(String name) {
        return game.starSystem.describe(TestGames.planet(game, name));
    }

    private BufferedImage draw() {
        WorldGlSupport.clearScreen();
        hud.render(game, 60);
        return WorldGlSupport.picture();
    }

    private static boolean isGreen(BufferedImage picture, int x, int y) {
        int rgb = picture.getRGB(x, y);
        int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
        return green > 180 && green - blue > 40 && green - red > 80;
    }

    private static boolean isCyan(BufferedImage picture, int x, int y) {
        int rgb = picture.getRGB(x, y);
        int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
        return green > 180 && blue > 200 && red < 150;
    }

    @Test
    void noButtonsAreDrawnWithNothingToDo() {
        BufferedImage picture = draw();

        assertFalse(isGreen(picture, WIDE, FIRST_EDGE));
        assertFalse(isCyan(picture, WIDE, SECOND_EDGE));
    }

    @Test
    void aTargetGetsAGreenGoToAndACyanLookAt() {
        game.selectedTarget = planet("JUPITER");

        BufferedImage picture = draw();

        assertTrue(isGreen(picture, WIDE, FIRST_EDGE));
        assertTrue(isCyan(picture, WIDE, SECOND_EDGE));
        assertFalse(isCyan(picture, NARROW, SECOND_EDGE));
    }

    @Test
    void lookingAwayAddsASecondButtonOnTheSameRow() {
        game.cameraFocus.lookAt(planet("JUPITER"));
        game.selectedTarget = planet("SATURN");

        BufferedImage picture = draw();

        assertTrue(isCyan(picture, WIDE, SECOND_EDGE));
        assertTrue(isCyan(picture, NARROW, SECOND_EDGE));
    }
}
