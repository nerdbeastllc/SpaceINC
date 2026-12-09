package spaceinc.ui.inventory;

import spaceinc.economy.RefinedValue;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.ui.hud.HudOverlay;

/**
 * The rows of a station's SELL terminal, showing what the station pays right now.
 */
public final class MarketSellOverlay {
    /** Where the rows go and which of them are in view. */
    public record Rows(float x, float y, float width, int visible, int scroll) {}

    private static final float ROW_HEIGHT = 38f;

    private MarketSellOverlay() {}

    public static void draw(HudOverlay hud, GameState s, Rows rows) {
        ShipInventory hangar = s.getHangarFor(s.activeStation);
        if (hangar.items.isEmpty()) {
            hud.drawText(rows.x() + 20, rows.y() + 16, 1.4f,
                "STATION HANGAR IS EMPTY. TRANSFER ITEMS TO SELL.", HudOverlay.MUTED);
            return;
        }
        float rowY = rows.y();
        int end = Math.min(hangar.items.size(), rows.scroll() + rows.visible());
        for (int i = rows.scroll(); i < end; i++) {
            ShipInventory.CargoItem item = hangar.items.get(i);
            drawName(hud, s, item, new Rows(rows.x() + 16, rowY, 0f, 1, 0));
            drawPrice(hud, s, item.id, new Rows(rows.x() + rows.width() - 290, rowY, 0f, 1, 0));
            drawButtons(hud, rows.x() + rows.width(), rowY);
            rowY += ROW_HEIGHT;
        }
    }

    /** The item and how many; raw ore also shows what one unit is worth refined here. */
    private static void drawName(HudOverlay hud, GameState s, ShipInventory.CargoItem item, Rows at) {
        String name = item.name + " X" + item.count;
        int refined = RefinedValue.perUnit(s, s.activeStation.id, item.id);
        if (refined <= 0) {
            hud.drawText(at.x(), at.y() + 8, 1.35f, name, HudOverlay.WHITE);
            return;
        }
        hud.drawText(at.x(), at.y() + 2, 1.35f, name, HudOverlay.WHITE);
        hud.drawText(at.x(), at.y() + 17, 1.0f, "REFINED: ABOUT " + refined + " CR EACH", HudOverlay.CYAN);
    }

    /** A price below the listed one is highlighted, with the share the station still pays. */
    private static void drawPrice(HudOverlay hud, GameState s, String itemId, Rows at) {
        String stationId = s.activeStation.id;
        String price = s.marketDemand.nextUnitPrice(stationId, itemId) + " CR";
        long percent = Math.round(s.marketDemand.priceShare(stationId, itemId) * 100.0);
        if (percent >= 100) {
            hud.drawText(at.x(), at.y() + 8, 1.35f, price, HudOverlay.GREEN);
            return;
        }
        hud.drawText(at.x(), at.y() + 2, 1.35f, price, HudOverlay.GOLD);
        hud.drawText(at.x(), at.y() + 17, 1.0f, "PAYS " + percent + "%", HudOverlay.MUTED);
    }

    private static void drawButtons(HudOverlay hud, float right, float rowY) {
        HudOverlay.Rgba fill = new HudOverlay.Rgba(0.26f, 0.18f, 0.10f, 0.95f);
        hud.drawRect(right - 200, rowY, 82, 26, fill);
        hud.drawText(right - 190, rowY + 7, 1.3f, "SELL 1", HudOverlay.WHITE);
        hud.drawRect(right - 106, rowY, 88, 26, fill);
        hud.drawText(right - 100, rowY + 7, 1.3f, "SELL ALL", HudOverlay.WHITE);
    }
}
