package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.RefineryModSpec;
import spaceinc.structures.RefineryController;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryLimit;
import spaceinc.structures.RefineryModSlot;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.config.EconomyRules;
import spaceinc.config.ItemCatalog;
import spaceinc.items.ElementRarity;
import spaceinc.items.MineralRegistry;

/**
 * Renders the 80%-screen station Refinery Automation node-and-wire editor.
 */
public final class RefineryOverlay {
    public static final float NODE_W = 220f;
    public static final float NODE_H = 104f;
    public static final float PORT_R = 8f;

    private static final class Pt {
        final float x, y;
        Pt(float x, float y) { this.x = x; this.y = y; }
    }

    private static final class Canvas {
        final HudOverlay hud;
        final float mx, my, mw, mh;
        Canvas(HudOverlay hud, float mx, float my, float mw, float mh) {
            this.hud = hud; this.mx = mx; this.my = my; this.mw = mw; this.mh = mh;
        }
    }

    private RefineryOverlay() {}

    /** Height of a refinery's modifier port: below its input port, on the same edge. */
    static float modPortY(float nodeY) {
        return nodeY + NODE_H * 0.82f;
    }

    /** How many choices a node's list holds after its first row (any ore, or an empty slot). */
    static int dropdownChoices(GameState s, RefineryNode n) {
        return n.kind == RefineryNodeKind.MODIFIER
            ? RefineryModSlot.available(s).size()
            : RefineryController.getAvailableOres(s.getHangarFor(s.activeStation)).size();
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.refineryOpen || s.activeStation == null) return;
        WindowRect window = RefineryScroll.window(s);
        Canvas c = new Canvas(hud, window.x(), window.y(), window.width(), window.height());
        RefineryGraph graph = s.getRefineryFor(s.activeStation);

        drawFrame(c, s, graph);
        drawToolbar(c, graph, RefineryLimit.isFull(s, s.activeStation.id, graph));
        // The layout is scrolled under the window's frame, so it is cut off at its edges.
        HudOverlay.Pos origin = RefineryScroll.origin(s);
        Canvas layout = new Canvas(hud, origin.x, origin.y, window.width(), window.height());
        hud.clipTo(RefineryScroll.area(s));
        drawWires(layout, s, graph);
        drawNodes(layout, s, graph);
        hud.clearClip();
        drawScrollBar(hud, RefineryScroll.acrossBar(s, graph));
        drawScrollBar(hud, RefineryScroll.downBar(s, graph));
        drawInputDropdown(layout, s, graph);
    }

    private static void drawScrollBar(HudOverlay hud, RefineryScroll.Bar bar) {
        if (bar.limit() <= 0f) return;
        WindowRect track = bar.track(), thumb = bar.thumb();
        hud.drawRect(track.x(), track.y(), track.width(), track.height(),
            new HudOverlay.Rgba(0.07f, 0.10f, 0.15f, 0.95f));
        hud.drawRect(thumb.x(), thumb.y(), thumb.width(), thumb.height(), HudOverlay.CYAN);
    }

    private static void drawFrame(Canvas c, GameState s, RefineryGraph graph) {
        c.hud.drawRect(c.mx, c.my, c.mw, c.mh, new HudOverlay.Rgba(0.02f, 0.04f, 0.08f, 0.96f));
        c.hud.drawRect(c.mx, c.my, c.mw, 34, new HudOverlay.Rgba(0.08f, 0.13f, 0.21f, 0.98f));
        c.hud.drawRect(c.mx, c.my, c.mw, 2, HudOverlay.GOLD);
        c.hud.drawText(c.mx + 14, c.my + 10, 1.55f, s.activeStation.name + " // REFINERY AUTOMATION", HudOverlay.GOLD);

        // Efficiency is not shown: nothing can raise it yet, so it read as an upgrade that does not exist.
        String count = "REFINERIES: " + RefineryLimit.countText(s, s.activeStation.id, graph);
        c.hud.drawText(c.mx + c.mw - 280, c.my + 11, 1.35f, count, HudOverlay.CYAN);

        c.hud.drawRect(c.mx + c.mw - 28, c.my + 7, 20, 20, new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        c.hud.drawText(c.mx + c.mw - 22, c.my + 11, 1.45f, "X", HudOverlay.WHITE);
        EconomyRules.Refining rules = ItemCatalog.get().economy.refining();
        c.hud.drawText(c.mx + 14, c.my + c.mh - 42, 1.2f,
            "UP TO " + RefineryLimit.maxFor(s, s.activeStation.id) + " REFINERIES HERE   COST: " + rules.feePerOre()
                + " CR / CYCLE (FREE AT PLAYER STRUCTURES)   OUTPUT PER ORE BY ELEMENT RARITY", HudOverlay.GOLD);
        c.hud.drawText(c.mx + 14, c.my + c.mh - 24, 1.2f,
            "DRAG NODES TO MOVE   "
                + "CLICK PORT -> PORT TO WIRE   CLICK ORE TO CHOOSE",
            HudOverlay.MUTED);
    }

    private static void drawToolbar(Canvas c, RefineryGraph graph, boolean refineriesFull) {
        float by = c.my + 42f;
        drawToolBtn(c.hud, new Pt(c.mx + 14f, by), 108f, "+ INPUT");
        if (refineriesFull) drawGreyBtn(c.hud, new Pt(c.mx + 130f, by), 126f, "+ REFINERY");
        else drawToolBtn(c.hud, new Pt(c.mx + 130f, by), 126f, "+ REFINERY");
        drawToolBtn(c.hud, new Pt(c.mx + 264f, by), 114f, "+ OUTPUT");
        drawToolBtn(c.hud, new Pt(c.mx + 386f, by), 96f, graph.running ? "PAUSE" : "START");
        drawToolBtn(c.hud, new Pt(c.mx + 490f, by), 134f, "CLEAR WIRES");
        drawToolBtn(c.hud, new Pt(c.mx + 632f, by), 104f, "TIDY UP");
        drawToolBtn(c.hud, new Pt(c.mx + 744f, by), 138f, "+ MODIFIER");
    }

    /** A button that does nothing now, such as + REFINERY at the station's cap. */
    private static void drawGreyBtn(HudOverlay hud, Pt pos, float bw, String label) {
        hud.drawRect(pos.x, pos.y, bw, 28, new HudOverlay.Rgba(0.10f, 0.11f, 0.13f, 0.95f));
        hud.drawText(pos.x + 10, pos.y + 8, 1.25f, label, HudOverlay.MUTED);
    }

    private static void drawToolBtn(HudOverlay hud, Pt pos, float bw, String label) {
        hud.drawRect(pos.x, pos.y, bw, 28, new HudOverlay.Rgba(0.08f, 0.15f, 0.24f, 0.95f));
        hud.drawRect(pos.x, pos.y, bw, 1.5f, HudOverlay.CYAN);
        hud.drawText(pos.x + 10, pos.y + 8, 1.25f, label, HudOverlay.WHITE);
    }

    private static void drawWires(Canvas c, GameState s, RefineryGraph graph) {
        HudOverlay.Rgba wireCol = new HudOverlay.Rgba(0.95f, 0.75f, 0.25f, 0.92f);
        for (RefineryGraph.Wire w : graph.wires) {
            RefineryNode from = graph.findNode(w.fromNodeId);
            RefineryNode to = graph.findNode(w.toNodeId);
            if (from != null && to != null) {
                // A modifier ends at the refinery's modifier port, below its input port.
                float toY = (from.kind == RefineryNodeKind.MODIFIER) ? modPortY(to.y) : to.y + NODE_H * 0.5f;
                drawSteppedWire(c.hud,
                    new Pt(c.mx + from.x + NODE_W, c.my + from.y + NODE_H * 0.5f),
                    new Pt(c.mx + to.x, c.my + toY), wireCol);
            }
        }
        if (s.wiringFromNodeId > 0) {
            RefineryNode from = graph.findNode(s.wiringFromNodeId);
            if (from != null) {
                drawSteppedWire(c.hud,
                    new Pt(c.mx + from.x + NODE_W, c.my + from.y + NODE_H * 0.5f),
                    new Pt(s.dragMouseX, s.dragMouseY), HudOverlay.CYAN);
            }
        }
    }

    private static void drawSteppedWire(HudOverlay hud, Pt p1, Pt p2, HudOverlay.Rgba col) {
        float midX = (p1.x + p2.x) * 0.5f;
        hud.drawRect(Math.min(p1.x, midX), p1.y - 1.5f, Math.abs(midX - p1.x) + 2f, 3f, col);
        hud.drawRect(midX - 1.5f, Math.min(p1.y, p2.y), 3f, Math.abs(p2.y - p1.y) + 2f, col);
        hud.drawRect(Math.min(midX, p2.x), p2.y - 1.5f, Math.abs(p2.x - midX) + 2f, 3f, col);
    }

    private static void drawNodes(Canvas c, GameState s, RefineryGraph graph) {
        for (RefineryNode n : graph.nodes) {
            drawSingleNode(c.hud, s, graph, n, new Pt(c.mx + n.x, c.my + n.y));
        }
    }

    private static void drawSingleNode(HudOverlay hud, GameState s, RefineryGraph graph,
                                       RefineryNode n, Pt pos) {
        float nx = pos.x, ny = pos.y;
        HudOverlay.Rgba accent = new HudOverlay.Rgba(n.kind.accentR, n.kind.accentG, n.kind.accentB, 1.0f);
        hud.drawRect(nx, ny, NODE_W, NODE_H, new HudOverlay.Rgba(0.05f, 0.08f, 0.14f, 0.96f));
        hud.drawRect(nx, ny, NODE_W, 24, new HudOverlay.Rgba(0.10f, 0.16f, 0.25f, 0.98f));
        hud.drawRect(nx, ny, NODE_W, 2, accent);
        hud.drawText(nx + 10, ny + 6, 1.25f, n.kind.label + " #" + n.id, accent);

        hud.drawRect(nx + NODE_W - 20, ny + 4, 16, 16, new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        hud.drawText(nx + NODE_W - 15, ny + 6, 1.15f, "X", HudOverlay.WHITE);

        drawNodeBody(hud, s, graph, n, pos);
        drawNodePorts(hud, n, pos, accent);
    }

    private static void drawNodeBody(HudOverlay hud, GameState s, RefineryGraph graph,
                                     RefineryNode n, Pt pos) {
        float nx = pos.x, ny = pos.y;
        if (n.kind == RefineryNodeKind.MODIFIER) {
            drawModifierBody(hud, n, pos);
        } else if (n.kind == RefineryNodeKind.INPUT) {
            int qty = RefineryController.countAvailableOre(s.getHangarFor(s.activeStation), n.filterOre);
            hud.drawText(nx + 10, ny + 32, 1.15f, "STATION QTY: " + qty, HudOverlay.GOLD);
            hud.drawRect(nx + 10, ny + 52, NODE_W - 20, 28, new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f));
            hud.drawText(nx + 16, ny + 60, 1.10f, n.getFilterLabel(), HudOverlay.WHITE);
            hud.drawText(nx + NODE_W - 24, ny + 60, 1.10f, "V", HudOverlay.CYAN);
        } else if (n.kind == RefineryNodeKind.REFINERY) {
            hud.drawText(nx + 10, ny + 30, 1.15f, refineryStatus(s, n), HudOverlay.WHITE);
            hud.drawText(nx + 10, ny + 47, 1.0f, "OUTPUT PER ORE:", HudOverlay.MUTED);
            hud.drawText(nx + 10, ny + 61, 1.05f, yieldText(graph, n), HudOverlay.GOLD);
            hud.drawRect(nx + 10, ny + 80, NODE_W - 20, 12, new HudOverlay.Rgba(0.09f, 0.12f, 0.18f, 0.95f));
            hud.drawRect(nx + 10, ny + 80, (NODE_W - 20) * n.progress, 12, HudOverlay.GOLD);
        } else {
            hud.drawText(nx + 10, ny + 36, 1.15f, "DEPOSITS ELEMENTS", HudOverlay.MUTED);
            hud.drawText(nx + 10, ny + 56, 1.2f, "-> STATION HANGAR", HudOverlay.GREEN);
        }
    }

    private static void drawModifierBody(HudOverlay hud, RefineryNode n, Pt pos) {
        hud.drawText(pos.x + 10, pos.y + 32, 1.15f, "REFINERY MOD", HudOverlay.GOLD);
        hud.drawRect(pos.x + 10, pos.y + 52, NODE_W - 20, 28, new HudOverlay.Rgba(0.16f, 0.10f, 0.26f, 0.95f));
        hud.drawText(pos.x + 16, pos.y + 60, 1.10f, RefineryModSlot.label(n),
            n.modItemId == null ? HudOverlay.MUTED : HudOverlay.WHITE);
        hud.drawText(pos.x + NODE_W - 24, pos.y + 60, 1.10f, "V", HudOverlay.CYAN);
        hud.drawText(pos.x + 10, pos.y + 88, 1.0f, RefineryModSlot.summary(n), HudOverlay.MUTED);
    }

    /** The ore a refinery is working on, or why it cannot take one. */
    private static String refineryStatus(GameState s, RefineryNode n) {
        if (n.processingOre != null) return "ORE: " + n.processingOre.displayName;
        RefineryGraph graph = s.getRefineryFor(s.activeStation);
        int fee = RefineryController.cycleFee(s, graph, n, s.activeStation.id);
        return s.credits >= fee ? "ORE: IDLE" : "CANNOT PAY FEE";
    }

    private static String yieldText(RefineryGraph graph, RefineryNode refinery) {
        double boost = graph.multiplierFor(refinery, RefineryModSpec.Effect.YIELD);
        return "COM:" + Math.round(graph.getYield(ElementRarity.COMMON) * boost)
            + "  UNC:" + Math.round(graph.getYield(ElementRarity.UNCOMMON) * boost)
            + "  RAR:" + Math.round(graph.getYield(ElementRarity.RARE) * boost);
    }

    private static void drawNodePorts(HudOverlay hud, RefineryNode n, Pt pos, HudOverlay.Rgba accent) {
        float py = pos.y + NODE_H * 0.5f - PORT_R;
        if (n.kind.hasInputPort) hud.drawRect(pos.x - PORT_R, py, PORT_R * 2f, PORT_R * 2f, accent);
        if (n.kind == RefineryNodeKind.REFINERY) {
            HudOverlay.Rgba modAccent = new HudOverlay.Rgba(
                RefineryNodeKind.MODIFIER.accentR, RefineryNodeKind.MODIFIER.accentG, RefineryNodeKind.MODIFIER.accentB, 1f);
            hud.drawRect(pos.x - PORT_R, modPortY(pos.y) - PORT_R, PORT_R * 2f, PORT_R * 2f, modAccent);
        }
        if (n.kind.hasOutputPort) hud.drawRect(pos.x + NODE_W - PORT_R, py, PORT_R * 2f, PORT_R * 2f, accent);
    }

    private static void drawInputDropdown(Canvas c, GameState s, RefineryGraph graph) {
        if (s.refineryDropdownNodeId <= 0) return;
        RefineryNode n = graph.findNode(s.refineryDropdownNodeId);
        if (n == null || !n.kind.hasDropdown) return;

        float dx = c.mx + n.x + 10f;
        float dy = c.my + n.y + 80f;
        float dw = NODE_W - 20f;
        float dh = (dropdownChoices(s, n) + 1) * 24f;

        c.hud.drawRect(dx, dy, dw, dh, new HudOverlay.Rgba(0.04f, 0.08f, 0.14f, 0.98f));
        c.hud.drawRect(dx, dy, dw, 1.5f, HudOverlay.CYAN);
        if (n.kind == RefineryNodeKind.MODIFIER) drawModChoices(c, s, n, new Pt(dx, dy));
        else drawOreChoices(c, s, n, new Pt(dx, dy));
    }

    private static void drawOreChoices(Canvas c, GameState s, RefineryNode n, Pt top) {
        java.util.List<MineralRegistry.OreType> ores = RefineryController.getAvailableOres(s.getHangarFor(s.activeStation));
        float dw = NODE_W - 20f;
        drawDropdownRow(c.hud, top, dw, "ANY ORE", n.filterOre == null);
        for (int i = 0; i < ores.size(); i++) {
            MineralRegistry.OreType ore = ores.get(i);
            drawDropdownRow(c.hud, new Pt(top.x, top.y + (i + 1) * 24f), dw, ore.displayName, ore == n.filterOre);
        }
    }

    private static void drawModChoices(Canvas c, GameState s, RefineryNode n, Pt top) {
        float dw = NODE_W - 20f;
        drawDropdownRow(c.hud, top, dw, "EMPTY SLOT", n.modItemId == null);
        java.util.List<RefineryModSpec> mods = RefineryModSlot.available(s);
        for (int i = 0; i < mods.size(); i++) {
            RefineryModSpec mod = mods.get(i);
            drawDropdownRow(c.hud, new Pt(top.x, top.y + (i + 1) * 24f), dw, mod.item().name,
                mod.item().id.equals(n.modItemId));
        }
    }

    private static void drawDropdownRow(HudOverlay hud, Pt pos, float dw, String label, boolean selected) {
        if (selected) hud.drawRect(pos.x + 1, pos.y + 1, dw - 2, 22, new HudOverlay.Rgba(0.10f, 0.24f, 0.34f, 0.95f));
        hud.drawText(pos.x + 6, pos.y + 6, 1.10f, label, selected ? HudOverlay.GOLD : HudOverlay.WHITE);
    }
}
