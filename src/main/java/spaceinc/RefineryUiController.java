package spaceinc;

/**
 * Handles mouse interactions inside the 80% Refinery Automation window.
 */
public class RefineryUiController {
    private static final float[] TOOL_X = { 14f, 130f, 264f, 386f, 490f, 632f };
    private static final float[] TOOL_W = { 108f, 126f, 114f, 96f, 134f, 104f };

    private static final class Pt {
        final float x, y;
        Pt(float x, float y) { this.x = x; this.y = y; }
    }

    private final GameState s;

    public RefineryUiController(GameState state) {
        this.s = state;
    }

    public boolean handleMouseClick(float cx, float cy) {
        if (!s.refineryOpen || s.activeStation == null) return false;
        float mw = s.winWidth * 0.80f, mh = s.winHeight * 0.80f;
        Pt origin = new Pt((s.winWidth - mw) * 0.5f, (s.winHeight - mh) * 0.5f);
        Pt click = new Pt(cx, cy);
        RefineryGraph graph = s.getRefineryFor(s.activeStation);

        if (InventoryUiController.hitRect(click.x, click.y, origin.x + mw - 28f, origin.y + 7f, 20f, 20f)) {
            closeRefinery();
            return true;
        }
        if (tryDropdownClick(graph, origin, click)) return true;
        if (tryToolbarClick(graph, origin, click)) return true;
        if (tryNodeClick(graph, origin, click)) return true;

        s.wiringFromNodeId = 0;
        return InventoryUiController.hitRect(click.x, click.y, origin.x, origin.y, mw, mh);
    }

    private void closeRefinery() {
        s.refineryOpen = false;
        s.wiringFromNodeId = 0;
        s.draggingRefineryNodeId = 0;
        s.refineryDropdownNodeId = 0;
        s.setStatus("CLOSED REFINERY AUTOMATION");
    }

    private boolean tryDropdownClick(RefineryGraph graph, Pt origin, Pt click) {
        if (s.refineryDropdownNodeId <= 0) return false;
        RefineryNode n = graph.findNode(s.refineryDropdownNodeId);
        s.refineryDropdownNodeId = 0;
        if (n == null || n.kind != RefineryNodeKind.INPUT) return false;

        java.util.List<MineralRegistry.OreType> ores = RefineryController.getAvailableOres(s.getHangarFor(s.activeStation));
        float dx = origin.x + n.x + 10f, dy = origin.y + n.y + 80f, dw = RefineryOverlay.NODE_W - 20f;
        float totalH = (ores.size() + 1) * 24f;
        if (!InventoryUiController.hitRect(click.x, click.y, dx, dy, dw, totalH)) return false;

        int row = (int) ((click.y - dy) / 24f);
        n.filterOre = (row <= 0 || row > ores.size()) ? null : ores.get(row - 1);
        s.setStatus("INPUT #" + n.id + " MATERIAL: " + n.getFilterLabel());
        return true;
    }

    public void handleMouseMove(float xpos, float ypos) {
        if (!isDraggingNode()) return;
        float mw = s.winWidth * 0.80f, mh = s.winHeight * 0.80f;
        float mx = (s.winWidth - mw) * 0.5f, my = (s.winHeight - mh) * 0.5f;
        RefineryNode node = s.getRefineryFor(s.activeStation).findNode(s.draggingRefineryNodeId);
        if (node == null) return;
        node.x = clamp(xpos - mx - s.refineryDragOffX, RefineryLayout.MIN_X, RefineryLayout.maxX(mw));
        node.y = clamp(ypos - my - s.refineryDragOffY, RefineryLayout.MIN_Y, RefineryLayout.maxY(mh));
    }

    private boolean isDraggingNode() {
        return s.refineryOpen && s.activeStation != null && s.draggingRefineryNodeId > 0;
    }

    public void handleMouseRelease() {
        s.draggingRefineryNodeId = 0;
    }

    private boolean tryToolbarClick(RefineryGraph graph, Pt origin, Pt click) {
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

    private void applyToolAction(RefineryGraph graph, int idx) {
        if (idx == 0) spawnNode(graph, RefineryNodeKind.INPUT, 60f);
        else if (idx == 1) spawnNode(graph, RefineryNodeKind.REFINERY, 340f);
        else if (idx == 2) spawnNode(graph, RefineryNodeKind.OUTPUT, 620f);
        else if (idx == 3) toggleRun(graph);
        else if (idx == 4) { graph.wires.clear(); s.setStatus("CLEARED REFINERY WIRES"); }
        else tidyUp(graph);
    }

    private void tidyUp(RefineryGraph graph) {
        RefineryLayout.arrange(graph, s.winWidth * 0.80f, s.winHeight * 0.80f);
        s.setStatus("TIDIED REFINERY LAYOUT");
    }

    private void spawnNode(RefineryGraph graph, RefineryNodeKind kind, float baseX) {
        int max = ItemCatalog.get().economy.refining().maxRefineries();
        if (kind == RefineryNodeKind.REFINERY && graph.countRefineries() >= max) {
            s.setStatus("THIS STATION RUNS AT MOST " + max + " REFINERIES");
            return;
        }
        float offsetY = 120f + (graph.nodes.size() % 4) * 32f;
        graph.addNode(kind, baseX + (graph.nodes.size() % 3) * 20f, offsetY);
        s.setStatus("ADDED " + kind.label + " NODE");
    }

    private void toggleRun(RefineryGraph graph) {
        graph.running = !graph.running;
        s.setStatus(graph.running ? "REFINERY STARTED" : "REFINERY PAUSED");
    }

    private boolean tryNodeClick(RefineryGraph graph, Pt origin, Pt click) {
        for (int i = graph.nodes.size() - 1; i >= 0; i--) {
            RefineryNode n = graph.nodes.get(i);
            Pt nodePos = new Pt(origin.x + n.x, origin.y + n.y);
            if (tryPortClick(graph, n, nodePos, click)) return true;
            if (tryDeleteNode(graph, n, nodePos, click)) return true;
            if (tryInputFilterClick(n, nodePos, click)) return true;
            if (tryBeginNodeDrag(n, nodePos, click)) return true;
        }
        return false;
    }

    private boolean tryDeleteNode(RefineryGraph graph, RefineryNode n, Pt nodePos, Pt click) {
        if (!InventoryUiController.hitRect(click.x, click.y, nodePos.x + RefineryOverlay.NODE_W - 20f, nodePos.y + 4f, 16f, 16f)) {
            return false;
        }
        graph.removeNode(n.id);
        s.setStatus("REMOVED " + n.kind.label + " NODE #" + n.id);
        return true;
    }

    private boolean tryBeginNodeDrag(RefineryNode n, Pt nodePos, Pt click) {
        if (!InventoryUiController.hitRect(click.x, click.y, nodePos.x, nodePos.y, RefineryOverlay.NODE_W, RefineryOverlay.NODE_H)) {
            return false;
        }
        s.draggingRefineryNodeId = n.id;
        s.refineryDragOffX = click.x - nodePos.x;
        s.refineryDragOffY = click.y - nodePos.y;
        return true;
    }

    private boolean tryInputFilterClick(RefineryNode n, Pt nodePos, Pt click) {
        if (n.kind != RefineryNodeKind.INPUT) return false;
        if (!InventoryUiController.hitRect(click.x, click.y, nodePos.x + 10f, nodePos.y + 52f, RefineryOverlay.NODE_W - 20f, 28f)) {
            return false;
        }
        s.refineryDropdownNodeId = (s.refineryDropdownNodeId == n.id) ? 0 : n.id;
        return true;
    }

    private boolean tryPortClick(RefineryGraph graph, RefineryNode n, Pt nodePos, Pt click) {
        float py = nodePos.y + RefineryOverlay.NODE_H * 0.5f - 10f;
        if (n.kind.hasOutputPort && hitOutputPort(nodePos, py, click)) {
            s.wiringFromNodeId = n.id;
            s.setStatus("SELECT TARGET INPUT PORT TO WIRE");
            return true;
        }
        if (n.kind.hasInputPort && s.wiringFromNodeId > 0 && hitInputPort(nodePos, py, click)) {
            if (graph.addWire(s.wiringFromNodeId, n.id)) {
                s.setStatus("WIRED NODE #" + s.wiringFromNodeId + " -> #" + n.id);
            }
            s.wiringFromNodeId = 0;
            return true;
        }
        return false;
    }

    private static boolean hitOutputPort(Pt nodePos, float py, Pt click) {
        return InventoryUiController.hitRect(click.x, click.y, nodePos.x + RefineryOverlay.NODE_W - 10f, py, 20f, 20f);
    }

    private static boolean hitInputPort(Pt nodePos, float py, Pt click) {
        return InventoryUiController.hitRect(click.x, click.y, nodePos.x - 10f, py, 20f, 20f);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
