package spaceinc.ui.hud;

import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.structures.Goods;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlement;
import spaceinc.structures.SettlementActions;
import spaceinc.structures.Settlements;
import spaceinc.ui.inventory.InventoryUiController;
import spaceinc.ui.inventory.StorageWindow;

import java.util.Locale;
import java.util.Map;

/**
 * The card of a settlement or colony: its mood and store, its next need, and buttons to open its
 * store, deliver what it needs from the hold, and raise it to a colony.
 */
final class SettlementCard {
    static final float DELIVER_X = 136f;
    static final float DELIVER_W = 108f;
    static final float RAISE_X = 252f;
    static final float RAISE_W = 180f;

    private SettlementCard() {}

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos card, PlayerStructure ps) {
        Settlement people = ps.settlement;
        HudOverlay.Rgba moodColour = people.mood < SettlementRules.get().mood().complain() ? HudOverlay.GOLD : HudOverlay.GREEN;
        hud.drawText(card.x + 14f, card.y + 78f, 1.35f, status(ps), ps.offline ? HudOverlay.GOLD : moodColour);
        hud.drawText(card.x + 14f, card.y + 96f, 1.2f, nextNeed(s, people), HudOverlay.MUTED);
        float y = card.y + StructureCard.BUTTON_Y;
        StructureCard.button(hud, new HudOverlay.Pos(card.x + StructureCard.INVENTORY_X, y), StructureCard.INVENTORY_W, "INVENTORY",
            HudOverlay.CYAN);
        StructureCard.button(hud, new HudOverlay.Pos(card.x + DELIVER_X, y), DELIVER_W, "DELIVER", HudOverlay.GREEN);
        if (people.level == SettlementRules.Level.SETTLEMENT) {
            StructureCard.button(hud, new HudOverlay.Pos(card.x + RAISE_X, y), RAISE_W, "RAISE TO COLONY", HudOverlay.GOLD);
        }
    }

    /** "SETTLEMENT · MOOD 64 · STORE 12 / 60 · HULL 100%". */
    static String status(PlayerStructure ps) {
        Settlement people = ps.settlement;
        if (ps.offline) return "STATUS: KNOCKED OUT BY RAIDERS - SEND BUILDERS";
        double hull = ps.hitpoints.hull(ps.capacity()) / ps.capacity().hull() * 100.0;
        return String.format(Locale.ROOT, "%s · MOOD %.0f · STORE %d / %d · HULL %.0f%%", people.level, people.mood,
            Settlements.made(ps), people.rules().store(), hull);
    }

    /** The need that falls due soonest, and how much of it is in store. */
    static String nextNeed(GameState s, Settlement people) {
        Map.Entry<String, Double> next = people.dueAt.entrySet().stream().min(Map.Entry.comparingByValue()).orElse(null);
        if (next == null) return "NEEDS NOTHING";
        SettlementRules.Need need = people.rules().needs().stream().filter(n -> n.item().equals(next.getKey())).findFirst().orElse(null);
        if (need == null) return "NEEDS NOTHING";
        long minutes = Math.max(0L, Math.round((next.getValue() - s.playClock.seconds()) / 60.0));
        return String.format(Locale.ROOT, "NEXT NEED: %d %s IN %dH %02dM", need.count(), Goods.code(need.item()), minutes / 60, minutes % 60);
    }

    /** @return true if the click was on one of the card's buttons */
    static boolean click(GameState s, HudOverlay.Pos card, PlayerStructure ps, HudOverlay.Pos at) {
        float y = card.y + StructureCard.BUTTON_Y;
        if (InventoryUiController.hitRect(at.x, at.y, card.x + StructureCard.INVENTORY_X, y, StructureCard.INVENTORY_W,
            StructureCard.BUTTON_H)) {
            StorageWindow.showStructure(s, ps);
            return true;
        }
        if (InventoryUiController.hitRect(at.x, at.y, card.x + DELIVER_X, y, DELIVER_W, StructureCard.BUTTON_H)) {
            s.setStatus(SettlementActions.deliver(s, ps));
            return true;
        }
        boolean raisable = ps.settlement.level == SettlementRules.Level.SETTLEMENT;
        if (raisable && InventoryUiController.hitRect(at.x, at.y, card.x + RAISE_X, y, RAISE_W, StructureCard.BUTTON_H)) {
            s.setStatus(SettlementActions.raise(s, ps));
            return true;
        }
        return false;
    }
}
