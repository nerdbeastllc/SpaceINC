package spaceinc.ui;

import spaceinc.economy.MarketCatalog;
import spaceinc.game.GameState;
import spaceinc.game.PlayerSettings;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A station's market terminal: buying, selling, moving, resizing and scrolling it. */
class UiControllerMarketTest {
    /** Distances from the right edge of the window to the middle of its two buttons. */
    private static final float ONE = 160f;
    private static final float MANY = 66f;

    private GameState game;
    private TestUi ui;
    private StarSystem.MarketStation station;
    private ShipInventory hangar;

    @BeforeEach
    void openMarket() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
        station = ScreenScenes.dockAt(game, ScreenScenes.station(game));
        hangar = game.getHangarFor(station);
        game.marketMode = "BUY";
        game.credits = 1_000_000;
        // These tests are about the hangar; MarketDeliveryTest covers buying into the hold.
        game.buyToHold = false;
        // Where a market that has never been moved is shown.
        game.marketX = -1f;
        game.marketY = -1f;
    }

    private float left() {
        return (game.marketX >= 0f) ? game.marketX : (game.winWidth - game.marketW) * 0.5f;
    }

    private float top() {
        return (game.marketY >= 0f) ? game.marketY : (game.winHeight - game.marketH) * 0.5f;
    }

    /** Clicks a button in a row of the terminal, counted from the first row shown. */
    private void clickRow(int row, float fromRight) {
        ui.click(left() + game.marketW - fromRight, top() + 44f + row * 38f + 13f);
    }

    private MarketCatalog.MarketListing listing(int index) {
        return MarketCatalog.listingsFor(station).get(index);
    }

    @ParameterizedTest
    @CsvSource({ ONE + ", 1, 0", MANY + ", 5, 0", ONE + ", 1, 2", MANY + ", 5, 6" })
    void buyingPutsTheGoodsInTheHangarAndTakesThePrice(float button, int quantity, int row) {
        MarketCatalog.MarketListing bought = listing(row);

        clickRow(row, button);

        assertEquals(quantity, TestGames.count(hangar, bought.item.id));
        assertEquals(1_000_000 - quantity * bought.buyPrice, game.credits);
        assertEquals("BOUGHT " + quantity + "X " + bought.item.name + " INTO STATION HANGAR", game.statusMsg);
    }

    @Test
    void buyingAfterScrollingBuysWhatIsShown() {
        game.marketScrollRow = 3;
        MarketCatalog.MarketListing shownFirst = listing(3);

        clickRow(0, ONE);

        assertEquals(1, TestGames.count(hangar, shownFirst.item.id));
    }

    @Test
    void buyingWithoutTheMoneyIsRefused() {
        game.credits = 1;

        clickRow(0, MANY);

        assertTrue(hangar.items.isEmpty());
        assertEquals(1, game.credits);
        assertTrue(game.statusMsg.startsWith("INSUFFICIENT CREDITS"), game.statusMsg);
    }

    @Test
    void buyingIntoAFullHangarCostsNothing() {
        hangar.maxMassKg = 0.0;

        clickRow(0, ONE);

        assertTrue(hangar.items.isEmpty());
        assertEquals(1_000_000, game.credits);
        assertEquals("STATION HANGAR FULL", game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({ "0, 15", "7, 66" })
    void clicksInsideTheTerminalButOffItsButtonsBuyNothing(int row, float fromRight) {
        clickRow(row, fromRight);

        assertTrue(hangar.items.isEmpty());
        assertEquals("BUY", game.marketMode);
        assertNull(game.itemCard);
    }

    @Test
    void clickingARowOffItsButtonsShowsTheItemWithoutBuyingIt() {
        clickRow(0, 400);

        assertTrue(hangar.items.isEmpty());
        assertEquals(1_000_000, game.credits);
        assertEquals("BUY", game.marketMode);
        assertEquals(listing(0), game.itemCard.marketListing);
        assertEquals("INSPECTING: " + listing(0).item.name, game.statusMsg);
    }

    private void sellMode() {
        game.marketMode = "SELL";
        ScreenScenes.emptied(game.ship.inventory);
        TestGames.give(hangar, "EL_H", 10);
        TestGames.give(hangar, "EL_O", 4);
        game.credits = 0;
    }

    @Test
    void sellOneSellsOneUnitOfThatRow() {
        sellMode();

        clickRow(1, ONE);

        assertEquals(3, TestGames.count(hangar, "EL_O"));
        assertEquals(10, TestGames.count(hangar, "EL_H"));
        assertTrue(game.credits > 0);
    }

    @Test
    void sellAllEmptiesTheRow() {
        sellMode();

        clickRow(0, MANY);

        assertEquals(0, TestGames.count(hangar, "EL_H"));
        assertEquals(4, TestGames.count(hangar, "EL_O"));
        assertTrue(game.credits > 0);
    }

    @ParameterizedTest
    @CsvSource({ "0, 400", "3, 66" })
    void clicksOffTheSellButtonsSellNothing(int row, float fromRight) {
        sellMode();

        clickRow(row, fromRight);

        assertEquals(14, TestGames.count(hangar, "EL_H") + TestGames.count(hangar, "EL_O"));
        assertEquals(0, game.credits);
    }

    @Test
    void theCloseButtonClosesTheTerminal() {
        ui.click(left() + game.marketW - 16f, top() + 14f);

        assertNull(game.marketMode);
        assertEquals("CLOSED MARKET TERMINAL", game.statusMsg);
    }

    @Test
    void theTitleBarDragsTheTerminalAndItStaysInTheWindow() {
        float x = left(), y = top();

        ui.drag(x + 100f, y + 10f, x + 150f, y - 40f);
        assertAll(() -> assertEquals(x + 50f, game.marketX), () -> assertEquals(y - 50f, game.marketY));
        ui.drag(game.marketX + 100f, game.marketY + 10f, 5000f, 5000f);

        assertEquals(game.winWidth - game.marketW, game.marketX);
        assertEquals(game.winHeight - game.marketH, game.marketY);
        assertFalse(game.draggingMarket);
    }

    @Test
    void aMovedTerminalIsRememberedForNextTime() {
        ui.drag(left() + 100f, top() + 10f, left() + 130f, top() + 40f);

        WindowRect saved = PlayerSettings.load(PlayerSettings.FILE).windowLayout("market").orElseThrow();

        assertEquals(game.marketX, saved.x());
        assertEquals(game.marketY, saved.y());
    }

    @ParameterizedTest
    @CsvSource({ "700, 450, 700, 450", "10, 10, 540, 220", "5000, 5000, 1424, 884" })
    void theCornerResizesTheTerminalWithinLimits(float toX, float toY, float width, float height) {
        game.marketX = 0f;
        game.marketY = 0f;

        ui.drag(game.marketW - 8f, game.marketH - 8f, toX, toY);

        assertEquals(width, game.marketW);
        assertEquals(height, game.marketH);
        assertFalse(game.resizingMarket);
    }

    private int rowsBelowTheView() {
        return MarketCatalog.listingsFor(station).size() - (int) ((game.marketH - 64f) / 38f);
    }

    @Test
    void theScrollBarJumpsAndDragsThroughTheListings() {
        float trackX = left() + game.marketW - 12f;

        ui.press(trackX, top() + 44f + game.marketH - 65f);
        assertEquals(rowsBelowTheView(), game.marketScrollRow, 1);
        ui.ui.handleMouseMove(trackX, 0f);
        assertEquals(0, game.marketScrollRow);
        ui.ui.handleMouseMove(trackX, 5000f);
        assertEquals(rowsBelowTheView(), game.marketScrollRow);
        ui.release(trackX, 5000f);

        assertFalse(game.draggingMarketScroll);
    }

    @Test
    void theWheelScrollsTheListingsWithinTheirEnds() {
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(-1, 720f, 450f);
        assertEquals(1, game.marketScrollRow);
        ui.ui.handleScroll(1, 720f, 450f);
        ui.ui.handleScroll(1, 720f, 450f);
        assertEquals(0, game.marketScrollRow);
        for (int i = 0; i < 500; i++) ui.ui.handleScroll(-1, 720f, 450f);

        assertEquals(rowsBelowTheView(), game.marketScrollRow);
        assertEquals(zoom, game.camera.getZoom());
    }

    @Test
    void theSellListScrollsByTheHangarsContents() {
        sellMode();

        ui.ui.handleScroll(-1, 720f, 450f);

        assertEquals(0, game.marketScrollRow);
    }

    @Test
    void aTallerTerminalPullsTheScrollBack() {
        game.marketX = 0f;
        game.marketY = 0f;
        game.marketScrollRow = rowsBelowTheView();

        ui.drag(game.marketW - 8f, game.marketH - 8f, 600f, 600f);

        assertEquals(rowsBelowTheView(), game.marketScrollRow);
    }

    @Test
    void theWheelOutsideTheTerminalStillZooms() {
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(1, 20f, 800f);

        assertTrue(game.camera.getZoom() < zoom);
        assertEquals(0, game.marketScrollRow);
    }

    @Test
    void aTerminalWithNoStationIsNotThere() {
        game.activeStation = null;
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(1, 720f, 450f);
        clickRow(0, ONE);

        assertTrue(game.camera.getZoom() < zoom);
        assertEquals(1_000_000, game.credits);
    }

    @Test
    void clicksOutsideTheTerminalReachWhatIsBehindIt() {
        game.ship.position.set(ScreenScenes.EMPTY_SPACE);
        ScreenScenes.aim(game, game.ship.position);
        game.marketX = 0f;
        game.marketY = 500f;

        ui.click(720f, 450f);

        assertTrue(game.selectedTarget.isPlayerShip);
        assertEquals("BUY", game.marketMode);
    }

    /** The split dialog is drawn over the terminal, in the middle of the window. */
    private void splitHydrogenWithTheMarketOpen() {
        ShipInventory.CargoItem stack = ScreenScenes.put(ScreenScenes.emptied(game.ship.inventory), "EL_H", 10);
        game.inventoryOpen = true;
        game.splitDialogTarget = stack;
        game.splitDialogInventory = game.ship.inventory;
        game.splitDialogAmount = 4;
    }

    @Test
    void cancellingASplitOverTheMarketBuysNothing() {
        splitHydrogenWithTheMarketOpen();

        // The CANCEL button of the split dialog.
        ui.click((game.winWidth - 340f) * 0.5f + 252f, (game.winHeight - 160f) * 0.5f + 130f);

        assertEquals(1_000_000, game.credits);
        assertNull(game.splitDialogTarget);
    }

    @Test
    void splittingAStackWorksWithTheMarketOpen() {
        splitHydrogenWithTheMarketOpen();

        // The SPLIT button of the split dialog.
        ui.click((game.winWidth - 340f) * 0.5f + 88f, (game.winHeight - 160f) * 0.5f + 130f);

        assertEquals(2, game.ship.inventory.items.size());
    }
}
