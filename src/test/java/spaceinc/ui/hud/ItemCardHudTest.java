package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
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

/** The item card is drawn under the world target's card, while a cargo window is open. */
@GraphicsTest
class ItemCardHudTest {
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
    void selectStationAndCargo() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        game.selectedTarget = game.starSystem.describe(ScreenScenes.station(game));
        ShipInventory.CargoItem stack = ScreenScenes.put(ScreenScenes.emptied(game.ship.inventory), "EL_H", 3);
        game.itemCard = TargetInfo.forCargoItem(stack, game.ship);
    }

    @Test
    void bothCardsShowWhileTheHoldIsOpen() {
        game.inventoryOpen = true;

        hud.show(game);

        assertTrue(hud.says("TARGET: " + game.selectedTarget.name), hud.texts().toString());
        assertTrue(hud.says("ITEM: " + game.itemCard.name), hud.texts().toString());
    }

    @Test
    void theItemCardHidesWithTheWindows() {
        game.inventoryOpen = false;

        hud.show(game);

        assertFalse(hud.says("ITEM: " + game.itemCard.name));
        assertTrue(hud.says("TARGET: " + game.selectedTarget.name));
    }
}
