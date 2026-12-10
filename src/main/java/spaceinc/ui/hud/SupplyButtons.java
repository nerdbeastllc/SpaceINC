package spaceinc.ui.hud;

import spaceinc.economy.StationSupplies;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.PlayerStructure;
import spaceinc.ui.inventory.InventoryUiController;

/** The row of supply packs on a player base station's card: oxygen, hydrogen and xenon. */
final class SupplyButtons {
    /** A base station's card, with the supply row under its buttons. */
    static final float CARD_HEIGHT = 196f;
    private static final float ROW_Y = 152f;
    private static final float LEFT = 14f;
    private static final float WIDTH = 180f;
    private static final float GAP = 8f;
    private static final String[] NAMES = { "OXYGEN", "HYDROGEN", "XENON" };

    private SupplyButtons() {}

    static void draw(HudOverlay hud, HudOverlay.Pos card, PlayerStructure ps) {
        if (!StationSupplies.sells(ps)) return;
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) {
            String label = NAMES[tank.ordinal()] + " X" + StationSupplies.packUnits(tank) + "  "
                + StationSupplies.packPrice(tank) + " CR";
            StructureCard.button(hud, new HudOverlay.Pos(x(card, tank), card.y + ROW_Y), WIDTH, label, HudOverlay.GOLD);
        }
    }

    /** @return true if the click was on a supply button */
    static boolean click(GameState s, HudOverlay.Pos card, PlayerStructure ps, HudOverlay.Pos at) {
        if (!StationSupplies.sells(ps)) return false;
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) {
            if (InventoryUiController.hitRect(at.x, at.y, x(card, tank), card.y + ROW_Y, WIDTH, StructureCard.BUTTON_H)) {
                StationSupplies.buy(s, ps, tank);
                return true;
            }
        }
        return false;
    }

    private static float x(HudOverlay.Pos card, ShipTanks.Tank tank) {
        return card.x + LEFT + tank.ordinal() * (WIDTH + GAP);
    }
}
