package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryController;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.ui.inventory.InventoryUiController;

import java.util.List;

/**
 * Handles mouse interactions inside the 80% Factory Automation window.
 */
public class FactoryUiController {
    private static final float[] TOOL_X = { 14f, 130f, 272f, 394f, 498f, 640f };
    private static final float[] TOOL_W = { 108f, 134f, 114f, 96f, 134f, 104f };

    private record Pt(float x, float y) {}

    private final GameState s;

    public FactoryUiController(GameState state) {
        this.s = state;
    }

    public boolean handleMouseClick(float cx, float cy) {
        if (!s.factoryOpen || s.activeFactoryId == null) return false;
        float mw = s.winWidth * 0.80f, mh = s.winHeight * 0.80f;
        Pt origin = new Pt((s.winWidth - mw) * 0.5f, (s.winHeight - mh) * 0.5f);
        Pt click = new Pt(cx, cy);
        FactoryGraph graph = s.getFactoryFor(s.activeFactoryId);

        if (InventoryUiController.hitRect(click.x, click.y, origin.x + mw - 28f, origin.y + 7f, 20f, 20f)) {
            closeFactory();
            return true;
        }
        if (tryDropdownClick(graph, origin, click)) return true;
        if (FactorySupplyPanel.tryClick(s, graph, new FactorySupplyPanel.Frame(origin.x, origin.y, mw), cx, cy)) return true;
        if (tryToolbarClick(graph, origin, click)) return true;
        if (tryNodeClick(graph, origin, click)) return true;

        s.factoryWiringFromNodeId = 0;
        return InventoryUiController.hitRect(click.x, click.y, origin.x, origin.y, mw, mh);
    }

    private void closeFactory() {
        s.factoryOpen = false;
        s.factoryWiringFromNodeId = 0;
        s.draggingFactoryNodeId = 0;
        s.factoryDropdownNodeId = 0;
        s.setStatus("CLOSED FACTORY AUTOMATION");
    }

    private boolean tryDropdownClick(FactoryGraph graph, Pt origin, Pt click) {
        if (s.factoryDropdownNodeId <= 0) return false;
        FactoryNode n = graph.findNode(s.factoryDropdownNodeId);
        s.factoryDropdownNodeId = 0;
        if (n == null || n.kind == FactoryNodeKind.OUTPUT) return false;

        ShipInventory hangar = (s.activeFactoryHangar != null) ? s.activeFactoryHangar : s.getHangarFor(s.activeStation);
        if (n.kind == FactoryNodeKind.INPUT) return pickInputMaterial(n, origin, click, hangar);
        return pickAssemblerBlueprint(n, origin, click, hangar);
    }

    private boolean pickInputMaterial(FactoryNode n, Pt origin, Pt click, ShipInventory hangar) {
        List<ShipInventory.ItemSpec> mats = FactoryController.getAvailableMaterials(hangar);
        int row = pickDropdownRow(new Pt(origin.x + n.x + 10f, origin.y + n.y + 72f),
            FactoryOverlay.NODE_W - 20f, mats.size(), click);
        if (row < 0) return false;
        n.filterItemId = (row == 0) ? null : mats.get(row - 1).id;
        s.setStatus("INPUT #" + n.id + " MATERIAL: " + n.getFilterLabel());
        return true;
    }

    private boolean pickAssemblerBlueprint(FactoryNode n, Pt origin, Pt click, ShipInventory hangar) {
        List<BlueprintSpec> bps = FactoryController.getAvailableBlueprints(s, hangar);
        int row = pickDropdownRow(new Pt(origin.x + n.x + 14f, origin.y + n.y + 54f),
            FactoryOverlay.NODE_W - 24f, bps.size(), click);
        if (row < 0) return false;
        n.blueprintId = (row == 0) ? null : bps.get(row - 1).blueprintItem().id;
        n.activeJob = false;
        n.progress = 0f;
        s.setStatus("ASSEMBLER #" + n.id + ": " + n.getBlueprintLabel());
        return true;
    }

    private static int pickDropdownRow(Pt box, float dw, int count, Pt click) {
        if (!InventoryUiController.hitRect(click.x, click.y, box.x, box.y, dw, (count + 1) * 24f)) return -1;
        int row = (int) ((click.y - box.y) / 24f);
        return (row <= 0 || row > count) ? 0 : row;
    }

    public void handleMouseMove(float xpos, float ypos) {
        if (!isDraggingNode()) return;
        float mw = s.winWidth * 0.80f, mh = s.winHeight * 0.80f;
        float mx = (s.winWidth - mw) * 0.5f, my = (s.winHeight - mh) * 0.5f;
        FactoryNode node = s.getFactoryFor(s.activeFactoryId).findNode(s.draggingFactoryNodeId);
        if (node == null) return;
        node.x = Math.max(16f, Math.min(mw - FactoryOverlay.NODE_W - 16f, xpos - mx - s.factoryDragOffX));
        node.y = Math.max(82f, Math.min(mh - FactoryOverlay.nodeHeight(node.kind) - 36f, ypos - my - s.factoryDragOffY));
    }

    private boolean isDraggingNode() {
        return s.factoryOpen && s.activeFactoryId != null && s.draggingFactoryNodeId > 0;
    }

    public void handleMouseRelease() {
        s.draggingFactoryNodeId = 0;
    }

    private boolean tryToolbarClick(FactoryGraph graph, Pt origin, Pt click) {
        float by = origin.y + 42f;
        if (click.y < by || click.y > by + 28f) return false;
        for (int i = 0; i < TOOL_X.length; i++) {
            float bx = origin.x + TOOL_X[i];
            if (click.x >= bx && click.x <= bx + TOOL_W[i]) {
                applyToolAction(graph, i);
                return true;
            }
        }
        return false;
    }

    private void applyToolAction(FactoryGraph graph, int idx) {
        if (idx == 0) graph.addNode(FactoryNodeKind.INPUT, 70f, 120f + (graph.nodes.size() % 4) * 110f);
        else if (idx == 1) addAssemblerIfAllowed(graph);
        else if (idx == 2) graph.addNode(FactoryNodeKind.OUTPUT, 680f, 140f + (graph.nodes.size() % 4) * 110f);
        else if (idx == 3) graph.running = !graph.running;
        else if (idx == 4) { graph.wires.clear(); s.setStatus("CLEARED ALL FACTORY WIRES"); }
        else { tidyNodes(graph, s.winHeight * 0.80f); s.setStatus("TIDIED FACTORY NODES"); }
    }

    private void addAssemblerIfAllowed(FactoryGraph graph) {
        long count = graph.nodes.stream().filter(n -> n.kind == FactoryNodeKind.ASSEMBLER).count();
        if (count >= s.activeFactoryMaxAssemblers) {
            s.setStatus("MAX ASSEMBLERS REACHED (" + s.activeFactoryMaxAssemblers + ")");
            return;
        }
        graph.addNode(FactoryNodeKind.ASSEMBLER, 360f, 110f + (graph.nodes.size() % 2) * 230f);
    }

    private static final float TIDY_TOP = 100f;
    /** Room kept below the lowest node, as when a node is dragged to the bottom. */
    private static final float TIDY_BOTTOM_MARGIN = 36f;

    private static void tidyNodes(FactoryGraph g, float windowH) {
        tidyColumn(g, FactoryNodeKind.INPUT, 70f, 115f, windowH);
        tidyColumn(g, FactoryNodeKind.ASSEMBLER, 360f, 170f, windowH);
        tidyColumn(g, FactoryNodeKind.OUTPUT, 680f, 115f, windowH);
    }

    /** Stacks a kind of node down a column, packed closer if it would go past the window. */
    private static void tidyColumn(FactoryGraph g, FactoryNodeKind kind, float x, float pitch, float windowH) {
        List<FactoryNode> column = g.nodes.stream().filter(n -> n.kind == kind).toList();
        float lowest = windowH - TIDY_BOTTOM_MARGIN - FactoryOverlay.nodeHeight(kind);
        float step = column.size() > 1 ? Math.min(pitch, (lowest - TIDY_TOP) / (column.size() - 1)) : pitch;
        float y = TIDY_TOP;
        for (FactoryNode n : column) {
            n.x = x;
            n.y = Math.max(TIDY_TOP, y);
            y += step;
        }
    }

    private boolean tryNodeClick(FactoryGraph graph, Pt origin, Pt click) {
        for (int i = graph.nodes.size() - 1; i >= 0; i--) {
            FactoryNode n = graph.nodes.get(i);
            if (tryPortsClick(graph, n, origin, click)) return true;
            if (tryNodeBodyClick(graph, n, origin, click)) return true;
        }
        return false;
    }

    private boolean tryPortsClick(FactoryGraph graph, FactoryNode n, Pt origin, Pt click) {
        float nx = origin.x + n.x;
        if (tryLeftPortsClick(graph, n, origin, click, nx)) return true;
        if (n.kind.rightPorts <= 0) return false;
        float py = origin.y + FactoryOverlay.rightPortY(n);
        if (!InventoryUiController.hitRect(click.x, click.y, nx + FactoryOverlay.NODE_W - 12f, py - 12f, 24f, 24f)) {
            return false;
        }
        s.factoryWiringFromNodeId = n.id;
        return true;
    }

    private boolean tryLeftPortsClick(FactoryGraph graph, FactoryNode n, Pt origin, Pt click, float nx) {
        for (int p = 0; p < n.kind.leftPorts; p++) {
            float py = origin.y + FactoryOverlay.leftPortY(n, p);
            if (!InventoryUiController.hitRect(click.x, click.y, nx - 12f, py - 9f, 24f, 18f)) continue;
            if (s.factoryWiringFromNodeId > 0) {
                graph.addWire(s.factoryWiringFromNodeId, n.id, p);
                s.factoryWiringFromNodeId = 0;
            }
            return true;
        }
        return false;
    }

    private boolean tryNodeBodyClick(FactoryGraph graph, FactoryNode n, Pt origin, Pt click) {
        float nx = origin.x + n.x, ny = origin.y + n.y, nh = FactoryOverlay.nodeHeight(n.kind);
        if (!InventoryUiController.hitRect(click.x, click.y, nx, ny, FactoryOverlay.NODE_W, nh)) return false;

        if (InventoryUiController.hitRect(click.x, click.y, nx + FactoryOverlay.NODE_W - 22f, ny + 4f, 16f, 16f)) {
            graph.removeNode(n.id);
            return true;
        }
        if (n.kind == FactoryNodeKind.INPUT && InventoryUiController.hitRect(click.x, click.y, nx + 10f, ny + 44f, FactoryOverlay.NODE_W - 20f, 26f)) {
            s.factoryDropdownNodeId = n.id;
            return true;
        }
        if (n.kind == FactoryNodeKind.ASSEMBLER && InventoryUiController.hitRect(click.x, click.y, nx + 14f, ny + 28f, FactoryOverlay.NODE_W - 24f, 24f)) {
            s.factoryDropdownNodeId = n.id;
            return true;
        }
        s.draggingFactoryNodeId = n.id;
        s.factoryDragOffX = click.x - nx;
        s.factoryDragOffY = click.y - ny;
        return true;
    }
}
