package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.config.ItemCatalog;
import spaceinc.items.ShipInventory;
import spaceinc.structures.Settlements;
import spaceinc.structures.StructureType;

import java.util.Map;

/**
 * Renders the [B] Structure Build Menu modal.
 */
public final class BuildOverlay {
    static final float MODAL_W = 600f;
    static final float ROW_H = 70f;
    static final float MODAL_H = 52f + StructureType.values().length * (ROW_H + 8f);

    private BuildOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.buildMenuOpen) return;
        float mx = (s.winWidth - MODAL_W) * 0.5f, my = (s.winHeight - MODAL_H) * 0.5f;

        hud.drawRect(mx, my, MODAL_W, MODAL_H, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        hud.drawRect(mx, my, MODAL_W, 30f, new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.98f));
        hud.drawRect(mx, my, MODAL_W, 2f, HudOverlay.CYAN);
        hud.drawText(mx + 14f, my + 8f, 1.55f, "CONSTRUCTION // SELECT PROTO STRUCTURE OR OUTPOST", HudOverlay.CYAN);
        hud.drawRect(mx + MODAL_W - 26f, my + 5f, 20f, 20f, new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        hud.drawText(mx + MODAL_W - 20f, my + 9f, 1.45f, "X", HudOverlay.WHITE);

        StructureType[] types = StructureType.values();
        float rowY = my + 44f;
        for (StructureType t : types) {
            drawRow(hud, mx + 14f, rowY, MODAL_W - 28f, t);
            rowY += ROW_H + 8f;
        }
    }

    private static void drawRow(HudOverlay hud, float rx, float ry, float rw, StructureType t) {
        hud.drawRect(rx, ry, rw, ROW_H, new HudOverlay.Rgba(0.05f, 0.09f, 0.15f, 0.94f));
        hud.drawRect(rx, ry, rw, 1.5f, new HudOverlay.Rgba(0.18f, 0.45f, 0.65f, 0.85f));
        hud.drawText(rx + 12f, ry + 10f, 1.4f, t.displayName, HudOverlay.WHITE);
        hud.drawText(rx + 12f, ry + 30f, 1.15f, t.description, HudOverlay.MUTED);
        hud.drawTextFitted(new HudOverlay.Pos(rx + 12f, ry + 48f), rw - 140f, 1.1f, formatCost(t), HudOverlay.GOLD);

        hud.drawRect(rx + rw - 116f, ry + 18f, 104f, 32f, new HudOverlay.Rgba(0.10f, 0.26f, 0.34f, 0.95f));
        hud.drawRect(rx + rw - 116f, ry + 18f, 104f, 1.5f, HudOverlay.CYAN);
        hud.drawText(rx + rw - 98f, ry + 27f, 1.25f, t.onSurface() || t.isGate() ? "ON TARGET" : "PLACE", HudOverlay.WHITE);
    }

    private static String formatCost(StructureType t) {
        if (t == StructureType.SETTLEMENT) return "FOUNDING: " + Settlements.costText();
        if (t.isGate()) return spaceinc.ui.company.GateWindow.costText();
        int total = 0;
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : t.cost.entrySet()) {
            total += e.getValue();
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(e.getKey());
            String code = (spec != null) ? spec.shortCode : e.getKey();
            if (sb.length() > 0) sb.append(" ");
            sb.append(e.getValue()).append(" ").append(code);
        }
        return total + " PARTS: " + sb;
    }
}
