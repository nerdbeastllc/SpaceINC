package spaceinc.ui.inventory;

import spaceinc.economy.MarketCatalog;
import spaceinc.economy.MarketSales;
import spaceinc.economy.StationTrade;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.List;

/** Clicks on the rows of a station's BUY and SELL terminals. */
public final class MarketTerminal {
    private static final float ROW_STEP = 38f;
    private static final float BUTTON_HEIGHT = 26f;
    private static final float LEFT_WIDTH = 82f;
    private static final float BUY_RIGHT_WIDTH = 82f;
    private static final float SELL_RIGHT_WIDTH = 88f;

    /** Where the rows start and which are shown. */
    public record Frame(float x, float rowY, float width, int visible, int scroll) {}

    private MarketTerminal() {}

    /** BUY 1, BUY 5, or a click on the row's name to show the item. */
    public static void clickBuy(GameState s, Frame f, float x, float y) {
        List<MarketCatalog.MarketListing> listings = MarketCatalog.listingsFor(s, s.activeStation);
        int row = rowAt(f, y, listings.size());
        if (row < 0) return;
        MarketCatalog.MarketListing listing = listings.get(row);
        int quantity = buttonAt(f, x, new Buttons(1, 5, BUY_RIGHT_WIDTH));
        if (quantity > 0) buy(s, listing, quantity);
        else show(s, listing);
    }

    /** SELL 1 or SELL ALL on a row of the hangar or the hold. */
    public static void clickSell(GameState s, Frame f, float x, float y) {
        List<SellRows.Row> rows = SellRows.of(s);
        int row = rowAt(f, y, rows.size());
        if (row < 0) return;
        SellRows.Row r = rows.get(row);
        int quantity = buttonAt(f, x, new Buttons(1, r.item().count, SELL_RIGHT_WIDTH));
        if (quantity > 0) MarketSales.sell(s, r.from(), r.item(), quantity);
    }

    /** The row whose buttons are at this height, or -1. */
    private static int rowAt(Frame f, float y, int rows) {
        int end = Math.min(rows, f.scroll() + f.visible());
        for (int i = f.scroll(); i < end; i++) {
            float top = f.rowY() + (i - f.scroll()) * ROW_STEP;
            if (y >= top && y <= top + BUTTON_HEIGHT) return i;
        }
        return -1;
    }

    /** What a row's two buttons sell or buy, and how wide the right one is. */
    private record Buttons(int left, int right, float rightWidth) {}

    /** The left button's quantity, the right one's, or 0 off both. */
    private static int buttonAt(Frame f, float x, Buttons b) {
        float edge = f.x() + f.width();
        if (x >= edge - 200f && x <= edge - 200f + LEFT_WIDTH) return b.left();
        if (x >= edge - 106f && x <= edge - 106f + b.rightWidth()) return b.right();
        return 0;
    }

    /** Puts an item the station sells in the item card. */
    private static void show(GameState s, MarketCatalog.MarketListing listing) {
        s.itemCard = TargetInfo.forMarketListing(listing, s.activeStation);
        s.setStatus("INSPECTING: " + listing.item.name);
    }

    private static void buy(GameState s, MarketCatalog.MarketListing listing, int quantity) {
        int cost = listing.buyPrice * quantity;
        if (s.credits < cost) {
            s.setStatus("INSUFFICIENT CREDITS (NEED " + cost + " CR)");
            return;
        }
        ShipInventory into = MarketDelivery.destination(s);
        if (!into.addOrStack(listing.item, quantity)) {
            s.setStatus(into == s.ship.inventory ? "YOUR HOLD IS FULL: SET DELIVER TO HANGAR" : "STATION HANGAR FULL");
            return;
        }
        s.credits -= cost;
        String where = into == s.ship.inventory ? "YOUR HOLD" : "STATION HANGAR";
        s.setStatus("BOUGHT " + quantity + "X " + listing.item.name + " INTO " + where);
        StoryEvents.raise(s, StoryEvent.ITEM_BOUGHT);
        StationTrade.bought(s, s.activeStation, listing.item);
    }
}
