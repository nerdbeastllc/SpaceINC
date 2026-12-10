package spaceinc.ui;

import spaceinc.economy.MarketCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.inventory.SellRows;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Trading straight from and into the ship's hold while in range of a station. */
class MarketHoldTest {
    private GameState game;
    private TestUi ui;
    private StarSystem.MarketStation station;
    private ShipInventory hangar;
    private ShipInventory hold;

    @BeforeEach
    void dock() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
        station = ScreenScenes.dockAt(game, ScreenScenes.station(game));
        hangar = ScreenScenes.emptied(game.getHangarFor(station));
        hold = ScreenScenes.emptied(game.ship.inventory);
        game.credits = 1_000_000;
        game.marketX = -1f;
        game.marketY = -1f;
    }

    private float left() {
        return (game.winWidth - game.marketW) * 0.5f;
    }

    private float top() {
        return (game.winHeight - game.marketH) * 0.5f;
    }

    private void clickRow(int row, float fromRight) {
        ui.click(left() + game.marketW - fromRight, top() + 44f + row * 38f + 13f);
    }

    private void flyAway() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
    }

    @Test
    void inRangeTheSellTerminalListsTheHoldAfterTheHangar() {
        TestGames.give(hangar, "EL_O", 2);
        TestGames.give(hold, "EL_H", 6);

        assertEquals(2, SellRows.of(game).size());
        assertFalse(SellRows.of(game).get(0).inHold());
        assertTrue(SellRows.of(game).get(1).inHold());
    }

    @Test
    void outOfRangeTheHoldIsNotListed() {
        TestGames.give(hold, "EL_H", 6);
        flyAway();

        assertTrue(SellRows.of(game).isEmpty());
    }

    @Test
    void sellAllOnAHoldRowSellsFromTheShip() {
        TestGames.give(hold, "EL_H", 6);
        game.credits = 0;
        game.marketMode = "SELL";

        clickRow(0, 60f);

        assertEquals(0, TestGames.count(hold, "EL_H"));
        assertTrue(game.credits > 0);
        assertTrue(game.statusMsg.startsWith("SOLD 6X"), game.statusMsg);
    }

    @Test
    void inRangeBuyingLoadsTheHold() {
        game.marketMode = "BUY";
        MarketCatalog.MarketListing first = MarketCatalog.listingsFor(station).get(0);

        clickRow(0, 160f);

        assertEquals(1, TestGames.count(hold, first.item.id));
        assertTrue(hangar.items.isEmpty());
        assertEquals("BOUGHT 1X " + first.item.name + " INTO YOUR HOLD", game.statusMsg);
    }

    @Test
    void outOfRangeBuyingStillUsesTheHangar() {
        game.marketMode = "BUY";
        MarketCatalog.MarketListing first = MarketCatalog.listingsFor(station).get(0);
        flyAway();

        clickRow(0, 160f);

        assertEquals(1, TestGames.count(hangar, first.item.id));
        assertTrue(hold.items.isEmpty());
    }

    @Test
    void theTitleBarSwitchSendsPurchasesToTheHangar() {
        game.marketMode = "BUY";
        assertTrue(game.buyToHold);

        ui.click(left() + game.marketW - 34f - 95f, top() + 12f);

        assertFalse(game.buyToHold);
        assertEquals("BUY", game.marketMode);
        assertEquals("PURCHASES GO TO THE STATION HANGAR", game.statusMsg);
    }

    @Test
    void aFullHoldRefusesThePurchaseAndCostsNothing() {
        game.marketMode = "BUY";
        hold.maxMassKg = 0.0;

        clickRow(0, 160f);

        assertEquals(1_000_000, game.credits);
        assertEquals("YOUR HOLD IS FULL: SET DELIVER TO HANGAR", game.statusMsg);
    }
}
