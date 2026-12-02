package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.ui.WindowRect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The materials an unfinished structure needs, opened from the MATERIALS button on its info
 * panel. Each part is listed with how many have been delivered against how many it needs, and
 * whether that part is done or how many are still to come. It hangs below the info panel, over
 * the system list, and goes away when the structure is finished or another target is picked.
 */
public final class MaterialsPanel {
    /** Height of the info panel for an unfinished structure, which this panel hangs below. */
    static final float CARD_HEIGHT = 164f;
    private static final float CARD_WIDTH = 590f;
    private static final float CARD_TOP = 18f;
    private static final float MARGIN = 18f;
    private static final float GAP = 8f;
    private static final float HEADER = 30f;
    private static final float ROW_HEIGHT = 22f;
    private static final float PADDING = 10f;
    private static final float CLOSE_SIZE = 20f;
    private static final float BAR_WIDTH = 110f;

    private static final HudOverlay.Rgba BACKGROUND = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 1.0f);
    private static final HudOverlay.Rgba TITLE_BAR = new HudOverlay.Rgba(0.10f, 0.16f, 0.24f, 1.0f);
    private static final HudOverlay.Rgba CLOSE_FILL = new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f);
    private static final HudOverlay.Rgba TRACK = new HudOverlay.Rgba(0.10f, 0.14f, 0.20f, 0.95f);
    private static final HudOverlay.Rgba BUTTON_FILL = new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f);
    private static final HudOverlay.Rgba BUTTON_OPEN = new HudOverlay.Rgba(0.16f, 0.30f, 0.40f, 0.98f);

    /** One part of the build: what it is, how many have arrived, and how many are needed. */
    record Line(String name, int delivered, int required) {
        boolean isDone() {
            return delivered >= required;
        }

        String status() {
            return isDone() ? "DONE" : (required - delivered) + " LEFT";
        }
    }

    private MaterialsPanel() {}

    /** Every part of the structure's build, in the order its cost lists them. */
    static List<Line> lines(PlayerStructure ps) {
        List<Line> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> part : ps.type.cost.entrySet()) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(part.getKey());
            String name = spec != null ? spec.name : part.getKey();
            int required = part.getValue();
            lines.add(new Line(name, Math.min(required, ps.delivered.getOrDefault(part.getKey(), 0)), required));
        }
        return lines;
    }

    /** The unfinished structure whose materials are showing, or null if the panel is closed. */
    static PlayerStructure shown(GameState s) {
        PlayerStructure ps = selectedUnfinished(s);
        return ps != null && ps.id.equals(s.materialsStructureId) ? ps : null;
    }

    /** The selected target if it is a structure still being built, otherwise null. */
    private static PlayerStructure selectedUnfinished(GameState s) {
        TargetInfo sel = s.selectedTarget;
        PlayerStructure ps = sel == null ? null : sel.playerStructure;
        return ps != null && ps.proto ? ps : null;
    }

    private static float cardX(GameState s) {
        return s.winWidth - CARD_WIDTH - MARGIN;
    }

    /** The MATERIALS button on an unfinished structure's info panel. */
    static WindowRect button(GameState s) {
        return new WindowRect(cardX(s) + 446f, CARD_TOP + 120f, 130f, 30f);
    }

    static WindowRect area(GameState s, PlayerStructure ps) {
        float height = HEADER + PADDING + ps.type.cost.size() * ROW_HEIGHT + PADDING;
        return new WindowRect(cardX(s), CARD_TOP + CARD_HEIGHT + GAP, CARD_WIDTH, height);
    }

    private static WindowRect closeCross(WindowRect at) {
        return new WindowRect(at.x() + at.width() - CLOSE_SIZE - 6f, at.y() + 5f, CLOSE_SIZE, CLOSE_SIZE);
    }

    static void drawButton(HudOverlay hud, GameState s) {
        WindowRect b = button(s);
        boolean open = shown(s) != null;
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), open ? BUTTON_OPEN : BUTTON_FILL);
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, HudOverlay.GOLD);
        float labelX = b.x() + (b.width() - HudOverlay.textWidth("MATERIALS", 1.35f)) / 2f;
        hud.drawText(labelX, b.y() + 9f, 1.35f, "MATERIALS", HudOverlay.WHITE);
    }

    static void draw(HudOverlay hud, GameState s) {
        PlayerStructure ps = shown(s);
        if (ps == null) return;
        WindowRect at = area(s, ps);
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), BACKGROUND);
        hud.drawRect(at.x(), at.y(), at.width(), HEADER, TITLE_BAR);
        hud.drawRect(at.x(), at.y(), at.width(), 2f, HudOverlay.GOLD);
        hud.drawText(at.x() + 14f, at.y() + 9f, 1.4f, "MATERIALS: " + ps.type.displayName, HudOverlay.GOLD);
        WindowRect close = closeCross(at);
        hud.drawRect(close.x(), close.y(), close.width(), close.height(), CLOSE_FILL);
        hud.drawText(close.x() + 6f, close.y() + 4f, 1.5f, "X", HudOverlay.WHITE);

        float y = at.y() + HEADER + PADDING;
        for (Line line : lines(ps)) {
            drawLine(hud, new HudOverlay.Pos(at.x(), y), line);
            y += ROW_HEIGHT;
        }
    }

    private static void drawLine(HudOverlay hud, HudOverlay.Pos row, Line line) {
        HudOverlay.Rgba color = line.isDone() ? HudOverlay.GREEN : HudOverlay.GOLD;
        hud.drawTextFitted(new HudOverlay.Pos(row.x + 14f, row.y + 4f), 270f, 1.25f, line.name(),
            line.isDone() ? HudOverlay.MUTED : HudOverlay.WHITE);
        hud.drawText(row.x + 300f, row.y + 4f, 1.25f, line.delivered() + " / " + line.required(), HudOverlay.WHITE);
        float filled = line.required() <= 0 ? 1f : (float) line.delivered() / line.required();
        hud.drawRect(row.x + 380f, row.y + 5f, BAR_WIDTH, 8f, TRACK);
        hud.drawRect(row.x + 380f, row.y + 5f, BAR_WIDTH * filled, 8f, color);
        hud.drawText(row.x + 504f, row.y + 4f, 1.25f, line.status(), color);
    }

    /**
     * Handles a click on the MATERIALS button or on the open panel.
     *
     * @return true if the click was on either, and so needs nothing else
     */
    public static boolean click(GameState s, float cx, float cy) {
        PlayerStructure open = shown(s);
        if (open != null && clickOpenPanel(s, open, cx, cy)) return true;
        PlayerStructure ps = selectedUnfinished(s);
        if (ps == null || !button(s).contains(cx, cy)) return false;
        s.materialsStructureId = open == null ? ps.id : null;
        return true;
    }

    /** A click on the open panel, which only the close cross acts on. */
    private static boolean clickOpenPanel(GameState s, PlayerStructure open, float cx, float cy) {
        WindowRect at = area(s, open);
        if (closeCross(at).contains(cx, cy)) s.materialsStructureId = null;
        return at.contains(cx, cy);
    }
}
