package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.economy.MarketCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.ui.menu.LegalDocuments;
import spaceinc.items.RefineryModSpec;

import java.util.List;

/**
 * The part of the info panel shown for an item: one in a cargo hold, or one a station
 * sells. It gives the item's size, what it is worth, where a mod fits, and the item's
 * description when config/items.yaml has one.
 */
final class ItemInfoCard {
    /** Height of the card with no description. */
    private static final float BASE_HEIGHT = 156f;
    private static final float DESCRIPTION_TOP = 146f;
    private static final float LINE_HEIGHT = 18f;
    private static final float TEXT_SCALE = 1.35f;
    private static final float DESCRIPTION_SCALE = 1.25f;
    /** Characters of description text on one line of the card. */
    private static final int LINE_LENGTH = 70;

    private ItemInfoCard() {}

    /** The item card shows while a window that holds or sells items is open. */
    static boolean isShown(GameState s) {
        return s.itemCard != null && (s.inventoryOpen || StorageWindow.isOpen(s) || s.marketMode != null);
    }

    /** The item card's body, under its title. */
    static void drawBody(HudOverlay hud, HudOverlay.Pos panel, TargetInfo item) {
        if (item.cargoItem != null) drawCargo(hud, panel, item.cargoItem);
        else drawListing(hud, panel, item.marketListing);
    }

    /** How tall the info panel is for a selected item, in a hold or for sale. */
    static float height(TargetInfo sel) {
        return height(sel.cargoItem != null ? sel.cargoItem.spec : sel.marketListing.item);
    }

    /** How tall the info panel is for this item. */
    static float height(ShipInventory.ItemSpec item) {
        int lines = descriptionLines(item.id).size();
        return lines == 0 ? BASE_HEIGHT : DESCRIPTION_TOP + lines * LINE_HEIGHT + 10f;
    }

    /** An item in a hold: its size, the size of the whole stack, and what it is. */
    static void drawCargo(HudOverlay hud, HudOverlay.Pos panel, ShipInventory.CargoItem item) {
        drawUnit(hud, panel, item.spec);
        hud.drawText(panel.x + 14, panel.y + 98, TEXT_SCALE,
            String.format("TOTAL:  %.1f KG / %.1f M3   QTY: %d",
                item.getTotalMassKg(), item.getTotalVolumeM3(), item.count), HudOverlay.CYAN);
        hud.drawText(panel.x + 14, panel.y + 120, TEXT_SCALE, describe(item.spec), HudOverlay.GREEN);
        drawDescription(hud, panel, item.id);
    }

    /** An item on a station's BUY terminal: its size, what it costs and what it does. */
    static void drawListing(HudOverlay hud, HudOverlay.Pos panel, MarketCatalog.MarketListing listing) {
        drawUnit(hud, panel, listing.item);
        hud.drawText(panel.x + 14, panel.y + 98, TEXT_SCALE,
            String.format("PRICE:  %d CR / UNIT   STATIONS PAY: %d CR", listing.buyPrice, listing.sellPrice),
            HudOverlay.GOLD);
        hud.drawText(panel.x + 14, panel.y + 120, TEXT_SCALE, describe(listing.item), HudOverlay.GREEN);
        drawDescription(hud, panel, listing.item.id);
    }

    private static void drawUnit(HudOverlay hud, HudOverlay.Pos panel, ShipInventory.ItemSpec item) {
        hud.drawText(panel.x + 14, panel.y + 78, TEXT_SCALE,
            String.format("UNIT:   %.2f KG / %.2f M3   STACKABLE: %s",
                item.unitMassKg, item.unitVolumeM3, item.stackable ? "YES" : "NO"), HudOverlay.WHITE);
    }

    private static void drawDescription(HudOverlay hud, HudOverlay.Pos panel, String itemId) {
        float y = panel.y + DESCRIPTION_TOP;
        for (String line : descriptionLines(itemId)) {
            hud.drawText(panel.x + 14, y, DESCRIPTION_SCALE, line, HudOverlay.MUTED);
            y += LINE_HEIGHT;
        }
    }

    /** The item's description, broken into lines that fit the card; none if it has none. */
    static List<String> descriptionLines(String itemId) {
        String text = ItemCatalog.get().descriptions.get(itemId);
        return text == null ? List.of() : LegalDocuments.wrap(text, LINE_LENGTH);
    }

    /** One line saying what the item is: where a mod fits, what an ore refines into, or its value. */
    static String describe(ShipInventory.ItemSpec item) {
        ModSpec mod = ItemCatalog.get().mods.get(item.id);
        if (mod != null) return "FITS: " + mod.slotType() + " SLOT // " + mod.summary();
        RefineryModSpec refineryMod = ItemCatalog.get().refineryMods.get(item.id);
        if (refineryMod != null) return "FITS: REFINERY MODIFIER NODE // " + refineryMod.summary();
        return describeOther(item);
    }

    private static String describeOther(ShipInventory.ItemSpec item) {
        if ("ORE".equals(item.kind)) {
            MineralRegistry.OreType ore = MineralRegistry.oreForItem(item.id);
            if (ore != null) return "REFINES INTO: " + ore.elementListText;
        }
        MarketCatalog.MarketListing ml = MarketCatalog.findById(item.id);
        if (ml != null) return "MARKET VALUE: " + ml.sellPrice + " CR / UNIT";
        if ("DRONE".equals(item.kind)) return "ROLE: AUTONOMOUS " + item.name + " UNIT";
        return "CODE: " + item.shortCode + " (" + item.kind + ")";
    }
}
