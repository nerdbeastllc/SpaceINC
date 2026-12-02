package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.config.ItemCatalog;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryController;

import java.util.List;

/**
 * Renders the 80%-screen Factory Automation node-and-wire editor.
 */
public final class FactoryOverlay {
    public static final float NODE_W = 210f;
    public static final float PORT_R = 7f;

    private record Pt(float x, float y) {}
    private record Canvas(HudOverlay hud, float mx, float my, float mw, float mh) {}

    private FactoryOverlay() {}

    public static float nodeHeight(FactoryNodeKind kind) {
        return (kind == FactoryNodeKind.ASSEMBLER) ? 224f : 98f;
    }

    public static float leftPortY(FactoryNode n, int port) {
        return (n.kind == FactoryNodeKind.ASSEMBLER) ? (n.y + 78f + port * 18f) : (n.y + 49f);
    }

    public static float rightPortY(FactoryNode n) {
        return n.y + nodeHeight(n.kind) * 0.5f;
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.factoryOpen || s.activeFactoryId == null) return;
        float mw = s.winWidth * 0.80f, mh = s.winHeight * 0.80f;
        Canvas c = new Canvas(hud, (s.winWidth - mw) * 0.5f, (s.winHeight - mh) * 0.5f, mw, mh);
        FactoryGraph graph = s.getFactoryFor(s.activeFactoryId);

        drawFrame(c, s, graph);
        drawToolbar(c, graph);
        drawWires(c, s, graph);
        drawNodes(c, s, graph);
        FactorySupplyPanel.draw(hud, s, graph, new FactorySupplyPanel.Frame(c.mx, c.my, c.mw));
        drawDropdown(c, s, graph);
    }

    private static void drawFrame(Canvas c, GameState s, FactoryGraph graph) {
        c.hud.drawRect(c.mx, c.my, c.mw, c.mh, new HudOverlay.Rgba(0.02f, 0.04f, 0.08f, 0.96f));
        c.hud.drawRect(c.mx, c.my, c.mw, 34, new HudOverlay.Rgba(0.08f, 0.13f, 0.21f, 0.98f));
        c.hud.drawRect(c.mx, c.my, c.mw, 2, HudOverlay.CYAN);
        String title = (s.activeFactoryTitle != null ? s.activeFactoryTitle : "FACTORY") + " // FACTORY AUTOMATION";
        c.hud.drawText(c.mx + 14, c.my + 10, 1.55f, title, HudOverlay.CYAN);
        long asmCount = graph.nodes.stream().filter(n -> n.kind == FactoryNodeKind.ASSEMBLER).count();
        c.hud.drawText(c.mx + c.mw - 310, c.my + 11, 1.35f,
            "ASSEMBLERS: " + asmCount + " / " + s.activeFactoryMaxAssemblers, HudOverlay.GOLD);
        c.hud.drawRect(c.mx + c.mw - 28, c.my + 7, 20, 20, new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f));
        c.hud.drawText(c.mx + c.mw - 22, c.my + 11, 1.45f, "X", HudOverlay.WHITE);
        c.hud.drawText(c.mx + 14, c.my + c.mh - 24, 1.2f,
            "DRAG NODES   WIRE RIGHT PORT -> ANY OF 7 ASSEMBLER LEFT PORTS   CLICK INPUT/BLUEPRINT TO SELECT",
            HudOverlay.MUTED);
    }

    private static void drawToolbar(Canvas c, FactoryGraph graph) {
        float by = c.my + 42f;
        drawToolBtn(c.hud, new Pt(c.mx + 14f, by), 108f, "+ INPUT");
        drawToolBtn(c.hud, new Pt(c.mx + 130f, by), 134f, "+ ASSEMBLER");
        drawToolBtn(c.hud, new Pt(c.mx + 272f, by), 114f, "+ OUTPUT");
        drawToolBtn(c.hud, new Pt(c.mx + 394f, by), 96f, graph.running ? "PAUSE" : "START");
        drawToolBtn(c.hud, new Pt(c.mx + 498f, by), 134f, "CLEAR WIRES");
        drawToolBtn(c.hud, new Pt(c.mx + 640f, by), 104f, "TIDY UP");
    }

    private static void drawToolBtn(HudOverlay hud, Pt pos, float bw, String label) {
        hud.drawRect(pos.x, pos.y, bw, 28, new HudOverlay.Rgba(0.08f, 0.15f, 0.24f, 0.95f));
        hud.drawRect(pos.x, pos.y, bw, 1.5f, HudOverlay.CYAN);
        hud.drawText(pos.x + 10, pos.y + 8, 1.25f, label, HudOverlay.WHITE);
    }

    private static void drawWires(Canvas c, GameState s, FactoryGraph graph) {
        HudOverlay.Rgba wireCol = new HudOverlay.Rgba(0.95f, 0.75f, 0.25f, 0.92f);
        for (FactoryGraph.Wire w : graph.wires) {
            FactoryNode from = graph.findNode(w.fromNodeId);
            FactoryNode to = graph.findNode(w.toNodeId);
            if (from != null && to != null) {
                drawSteppedWire(c.hud,
                    new Pt(c.mx + from.x + NODE_W, c.my + rightPortY(from)),
                    new Pt(c.mx + to.x, c.my + leftPortY(to, w.toPort)), wireCol);
            }
        }
        if (s.factoryWiringFromNodeId > 0) {
            FactoryNode from = graph.findNode(s.factoryWiringFromNodeId);
            if (from != null) {
                drawSteppedWire(c.hud,
                    new Pt(c.mx + from.x + NODE_W, c.my + rightPortY(from)),
                    new Pt(s.dragMouseX, s.dragMouseY), HudOverlay.CYAN);
            }
        }
    }

    private static void drawNodes(Canvas c, GameState s, FactoryGraph graph) {
        for (FactoryNode n : graph.nodes) {
            float nx = c.mx + n.x, ny = c.my + n.y, nh = nodeHeight(n.kind);
            HudOverlay.Rgba accent = new HudOverlay.Rgba(n.kind.accentR, n.kind.accentG, n.kind.accentB, 1.0f);
            c.hud.drawRect(nx, ny, NODE_W, nh, new HudOverlay.Rgba(0.05f, 0.08f, 0.14f, 0.95f));
            c.hud.drawRect(nx, ny, NODE_W, 24, new HudOverlay.Rgba(0.09f, 0.14f, 0.22f, 0.98f));
            c.hud.drawRect(nx, ny, NODE_W, 2, accent);
            c.hud.drawText(nx + 12, ny + 6, 1.3f, n.kind.label + " #" + n.id, accent);
            c.hud.drawRect(nx + NODE_W - 22, ny + 4, 16, 16, new HudOverlay.Rgba(0.32f, 0.08f, 0.10f, 0.92f));
            c.hud.drawText(nx + NODE_W - 18, ny + 6, 1.2f, "X", HudOverlay.WHITE);
            drawNodeBody(c.hud, n, nx, ny);
            drawNodePorts(c.hud, s, n, nx, c.my, accent);
        }
    }

    private static void drawNodeBody(HudOverlay hud, FactoryNode n, float nx, float ny) {
        if (n.kind == FactoryNodeKind.INPUT) {
            hud.drawRect(nx + 10, ny + 44, NODE_W - 20, 26, new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.95f));
            hud.drawText(nx + 16, ny + 51, 1.15f, n.getFilterLabel(), HudOverlay.WHITE);
        } else if (n.kind == FactoryNodeKind.ASSEMBLER) {
            hud.drawRect(nx + 14, ny + 28, NODE_W - 24, 24, new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.95f));
            hud.drawText(nx + 18, ny + 34, 1.1f, n.getBlueprintLabel(), HudOverlay.WHITE);
            BlueprintSpec bp = (n.blueprintId != null) ? ItemCatalog.get().blueprints.get(n.blueprintId) : null;
            String info = (bp != null) ? ("OUT: " + bp.outputCount() + "X " + bp.outputItem().shortCode) : "NO BLUEPRINT";
            hud.drawText(nx + 16, ny + 56, 1.05f, info, HudOverlay.CYAN);
            drawAssemblerPortLabels(hud, n, nx, ny, bp);
            hud.drawRect(nx + 14, ny + 204, NODE_W - 24, 12, new HudOverlay.Rgba(0.08f, 0.10f, 0.14f, 0.95f));
            hud.drawRect(nx + 14, ny + 204, (NODE_W - 24) * n.progress, 12, HudOverlay.GOLD);
        } else {
            hud.drawText(nx + 18, ny + 48, 1.2f, "-> HANGAR", HudOverlay.GREEN);
        }
    }

    private static void drawAssemblerPortLabels(HudOverlay hud, FactoryNode n, float nx, float ny, BlueprintSpec bp) {
        if (bp == null) return;
        for (int p = 0; p < bp.inputs().size() && p < 7; p++) {
            BlueprintSpec.Ingredient ing = bp.inputs().get(p);
            float py = ny + 74f + p * 18f;
            hud.drawText(nx + 14, py, 1.0f, ing.count() + "X " + ing.item().shortCode + " (" + ing.item().name + ")",
                HudOverlay.WHITE);
        }
    }

    private static void drawNodePorts(HudOverlay hud, GameState s, FactoryNode n, float nx, float my,
                                      HudOverlay.Rgba accent) {
        for (int p = 0; p < n.kind.leftPorts; p++) {
            float py = my + leftPortY(n, p);
            hud.drawRect(nx - PORT_R, py - PORT_R, PORT_R * 2, PORT_R * 2, accent);
        }
        if (n.kind.rightPorts > 0) {
            float py = my + rightPortY(n);
            HudOverlay.Rgba col = (s.factoryWiringFromNodeId == n.id) ? HudOverlay.WHITE : accent;
            hud.drawRect(nx + NODE_W - PORT_R, py - PORT_R, PORT_R * 2, PORT_R * 2, col);
        }
    }

    private static void drawDropdown(Canvas c, GameState s, FactoryGraph graph) {
        if (s.factoryDropdownNodeId <= 0) return;
        FactoryNode n = graph.findNode(s.factoryDropdownNodeId);
        if (n == null || n.kind == FactoryNodeKind.OUTPUT) return;

        ShipInventory hangar = (s.activeFactoryHangar != null) ? s.activeFactoryHangar : s.getHangarFor(s.activeStation);
        if (n.kind == FactoryNodeKind.INPUT) {
            List<ShipInventory.ItemSpec> mats = FactoryController.getAvailableMaterials(hangar);
            drawDropdownRows(c.hud, c.mx + n.x + 10f, c.my + n.y + 72f, NODE_W - 20f,
                "ANY MAT", mats.stream().map(m -> m.name).toList());
        } else {
            List<BlueprintSpec> bps = FactoryController.getAvailableBlueprints(s, hangar);
            drawDropdownRows(c.hud, c.mx + n.x + 14f, c.my + n.y + 54f, NODE_W - 24f,
                "CLEAR BLUEPRINT", bps.stream().map(b -> b.blueprintItem().name).toList());
        }
    }

    private static void drawDropdownRows(HudOverlay hud, float dx, float dy, float dw, String firstLabel,
                                         List<String> labels) {
        float totalH = (labels.size() + 1) * 24f;
        hud.drawRect(dx, dy, dw, totalH, new HudOverlay.Rgba(0.04f, 0.07f, 0.13f, 0.98f));
        hud.drawRect(dx, dy, dw, 1.5f, HudOverlay.CYAN);
        hud.drawText(dx + 8, dy + 6, 1.15f, firstLabel, HudOverlay.GOLD);
        for (int i = 0; i < labels.size(); i++) {
            hud.drawText(dx + 8, dy + 30 + i * 24f, 1.15f, labels.get(i), HudOverlay.WHITE);
        }
    }

    private static void drawSteppedWire(HudOverlay hud, Pt a, Pt b, HudOverlay.Rgba col) {
        float midX = (a.x + b.x) * 0.5f;
        hud.drawRect(Math.min(a.x, midX), a.y - 1.5f, Math.abs(midX - a.x) + 2f, 3f, col);
        hud.drawRect(midX - 1.5f, Math.min(a.y, b.y), 3f, Math.abs(b.y - a.y) + 2f, col);
        hud.drawRect(Math.min(midX, b.x), b.y - 1.5f, Math.abs(b.x - midX) + 2f, 3f, col);
    }
}
