package spaceinc.ui.inventory;

import spaceinc.economy.MarketCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.config.ItemCatalog;
import spaceinc.economy.MarketSales;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The market terminal as drawn: the rows to buy from, and the rows to sell. */
@GraphicsTest
class MarketSellOverlayTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;
    private ShipInventory hangar;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void openTerminal() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        ScreenScenes.dockAt(game, ScreenScenes.station(game));
        hangar = game.getHangarFor(game.activeStation);
        game.marketMode = "SELL";
        game.marketX = -1f;
        game.marketY = -1f;
        game.credits = 100_000;
    }

    private String price(String itemId) {
        return game.marketDemand.nextUnitPrice(game.activeStation.id, itemId) + " CR";
    }

    @Test
    void nothingToSellSaysWhatToDo() {
        ScreenScenes.emptied(game.ship.inventory);

        hud.show(game);

        assertTrue(hud.says(game.activeStation.name + " // SELL TERMINAL"));
        assertTrue(hud.says(MarketSellOverlay.EMPTY));
        assertFalse(hud.says("SELL 1"));
    }

    @Test
    void eachStackIsListedWithItsPriceNow() {
        TestGames.give(hangar, "EL_H", 12);

        hud.show(game);

        assertTrue(hud.says("HYDROGEN X12"));
        assertEquals(HudOverlay.GREEN, hud.exactly(price("EL_H")).color());
        assertFalse(hud.says("PAYS"));
    }

    @Test
    void aFloodedPriceIsHighlightedWithTheShareStillPaid() {
        TestGames.give(hangar, "EL_H", 400);
        MarketSales.sell(game, hangar, ScreenScenes.item(hangar, "EL_H"), 300);
        long percent = Math.round(game.marketDemand.priceShare(game.activeStation.id, "EL_H") * 100.0);

        hud.show(game);

        assertTrue(percent < 100, "the sale should have lowered the price");
        assertEquals(HudOverlay.GOLD, hud.exactly(price("EL_H")).color());
        assertTrue(hud.says("PAYS " + percent + "%"), hud.texts().toString());
    }

    @ParameterizedTest
    @CsvSource({ "SELL 1, 11", "SELL ALL, 0" })
    void theSellButtonsAreWhereTheyAreDrawn(String label, int left) {
        ScreenScenes.emptied(game.ship.inventory);
        TestGames.give(hangar, "EL_H", 12);

        hud.click(ui, label);

        assertEquals(left, TestGames.count(hangar, "EL_H"));
        assertTrue(game.credits > 100_000);
    }

    @Test
    void onlyTheRowsThatFitAreShownFromTheScrollPosition() {
        List<String> ids = ItemCatalog.get().items.keySet().stream()
            .filter(id -> id.startsWith("EL_")).limit(12).toList();
        ids.forEach(id -> TestGames.give(hangar, id, 1));
        game.marketScrollRow = 99;

        hud.show(game);

        assertEquals(7, hud.texts().stream().filter(t -> t.equals("SELL 1")).count());
        assertTrue(hud.says(hangar.items.get(11).name + " X1"));
        assertFalse(hud.says(hangar.items.get(4).name + " X1"));
    }

    @Test
    void theBuyTerminalListsWhatTheStationSells() {
        game.marketMode = "BUY";
        game.marketScrollRow = 2;
        List<MarketCatalog.MarketListing> listings = MarketCatalog.listingsFor(game.activeStation);

        hud.show(game);

        assertTrue(hud.says("// BUY TERMINAL"));
        assertTrue(hud.says(listings.get(2).item.name));
        assertTrue(hud.says(listings.get(2).buyPrice + " CR"));
        assertFalse(hud.texts().contains(listings.get(0).item.name));
        assertEquals(7, hud.texts().stream().filter(t -> t.equals("BUY 5")).count());
    }

    @ParameterizedTest
    @CsvSource({ "BUY 1, 1", "BUY 5, 5" })
    void theBuyButtonsAreWhereTheyAreDrawn(String label, int quantity) {
        game.marketMode = "BUY";
        game.credits = 10_000_000;
        MarketCatalog.MarketListing lowest = MarketCatalog.listingsFor(game.activeStation).get(6);

        int before = TestGames.count(game.ship.inventory, lowest.item.id);

        hud.click(ui, label);

        assertEquals(quantity, TestGames.count(game.ship.inventory, lowest.item.id) - before);
    }

    @Test
    void clickingAnItemForSaleShowsItInTheInfoPanelWithoutBuyingIt() {
        game.marketMode = "BUY";
        MarketCatalog.MarketListing first = MarketCatalog.listingsFor(game.activeStation).get(0);
        int credits = game.credits;

        hud.click(ui, first.item.name);

        assertEquals(first, game.itemCard.marketListing);
        assertEquals(credits, game.credits);
        assertEquals(0, TestGames.count(hangar, first.item.id));
        assertFalse(game.itemCard.isInSpace());
    }

    @Test
    void theCloseCrossIsWhereItIsDrawn() {
        hud.click(ui, "X");

        assertFalse(hud.show(game).says("// SELL TERMINAL"));
    }

    @Test
    void aMovedTerminalIsDrawnWhereItWasPut() {
        game.marketX = 30f;
        game.marketY = 500f;

        ScreenHud.Label title = hud.show(game).label("// SELL TERMINAL");

        assertEquals(44f, title.x());
        assertEquals(508f, title.y());
    }

    @Test
    void aTerminalWithoutAStationIsNotDrawn() {
        game.activeStation = null;

        assertFalse(hud.show(game).says("TERMINAL"));
    }
}
