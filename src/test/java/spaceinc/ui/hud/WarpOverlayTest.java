package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The warp button and the purple warning while the drive is on. */
@GraphicsTest
class WarpOverlayTest {
    private static ScreenHud hud;

    private GameState game;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
    }

    @Test
    void theButtonSaysOffWhenWarpIsOff() {
        hud.show(game);

        assertTrue(hud.says("WARP"));
        assertTrue(hud.says("OFF"));
        assertTrue(hud.says("[X]"));
        assertFalse(hud.says("WARP DRIVE ENABLED"));
    }

    @Test
    void theButtonSaysNoXenonWithNone() {
        game.ship.tanks.setLevel(ShipTanks.Tank.XENON, 0.0);
        ScreenScenes.emptied(game.ship.inventory);

        hud.show(game);

        assertTrue(hud.says("NO XE"));
    }

    @Test
    void warpShowsThePurpleBanner() {
        game.ship.setWarping(true);

        hud.show(game);

        assertTrue(hud.says("WARP DRIVE ENABLED"));
        assertTrue(hud.says("[X] DISABLE"));
        assertTrue(hud.says("ON"));
    }

    @Test
    void theBannerMakesRoomForTheLowOxygenWarning() {
        game.ship.setWarping(true);
        ScreenScenes.emptied(game.ship.inventory);

        hud.show(game);

        assertTrue(hud.says("WARNING: LOW OXYGEN"));
        assertTrue(hud.says("WARP DRIVE ENABLED"));
    }

    @Test
    void thePauseMenuHidesTheBanner() {
        game.ship.setWarping(true);
        game.pauseMenuOpen = true;

        hud.show(game);

        assertFalse(hud.says("WARP DRIVE ENABLED"));
    }
}
