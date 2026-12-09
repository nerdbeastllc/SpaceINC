package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.RefineryModSpec;
import spaceinc.structures.RefineryController;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryLimit;
import spaceinc.structures.RefineryModSlot;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.inventory.InventoryUiController;

/**
 * Handles mouse interactions inside the 80% Refinery Automation window.
 */
public class RefineryUiController {
    private static final float[] TOOL_X = { 14f, 130f, 264f, 386f, 490f, 632f, 744f };
    private static final float[] TOOL_W = { 108f, 126f, 114f, 96f, 134f, 104f, 138f };

    private static final class Pt {
        final float x, y;
        Pt(float x, float y) { this.x = x; this.y = y; }
    }

    private final GameState s;

    public RefineryUiController(GameState state) {
        this.s = state;
    }

    public boolean handleMouseClick(float cx, float cy) {
        if (!isOpen()) return false;
        WindowRect window = RefineryScroll.window(s);
        Pt click = new Pt(cx, cy);
        RefineryGraph graph = s.getRefineryFor(s.activeStation);

        if (InventoryUiController.hitRect(click.x, click.y, window.x() + window.width() - 28f, window.y() + 7f, 20f, 20f)) {
            closeRefinery();
            return true;
        }
        if (tryDropdownClick(graph, click)) return true;
        if (tryToolbarClick(graph, new Pt(window.x(), window.y()), click)) return true;
        if (RefineryScroll.pressBar(s, graph, new HudOverlay.Pos(cx, cy))) return true;
        if (tryLayoutClick(graph, click)) return true;

        s.wiringFromNodeId = 0;
        return window.contains(cx, cy);
    }

    private boolean isOpen() {
        return s.refineryOpen && s.activeStation != null;
    }

    /** Clicks a node in view, or takes hold of the empty background to drag the layout. */
    private boolean tryLayoutClick(RefineryGraph graph, Pt click) {
        if (!RefineryScroll.area(s).contains(click.x, click.y)) return false;
        HudOverlay.Pos origin = RefineryScroll.origin(s);
        if (tryNodeClick(graph, new Pt(origin.x, origin.y), click)) return true;
        s.wiringFromNodeId = 0;
        RefineryScroll.beginPan(s, graph, new HudOverlay.Pos(click.x, click.y));
        return true;
    }

    /** Scrolls the layout if the mouse is over the window; returns true if it took the wheel. */
    public boolean scroll(HudOverlay.Pos mouse, RefineryScroll.Wheel wheel) {
        if (!isOpen() || !RefineryScroll.window(s).contains(mouse.x, mouse.y)) return false;
        s.refineryDropdownNodeId = 0;
        RefineryScroll.wheel(s, s.getRefineryFor(s.activeStation), wheel);
        // A node being dragged stays under the mouse as the layout moves.
        if (isDraggingNode()) dragNode(s.dragMouseX, s.dragMouseY);
        return true;
    }

    private void closeRefinery() {
        s.refineryOpen = false;
        s.wiringFromNodeId = 0;
        s.draggingRefineryNodeId = 0;
        s.refineryDropdownNodeId = 0;
        s.setStatus("CLOSED REFINERY AUTOMATION");
    }

    private boolean tryDropdownClick(RefineryGraph graph, Pt click) {
        if (s.refineryDropdownNodeId <= 0) return false;
        RefineryNode n = graph.findNode(s.refineryDropdownNodeId);
        s.refineryDropdownNodeId = 0;
        if (n == null || !n.kind.hasDropdown) return false;
        // Clicking the slot that opened the list closes it.
        HudOverlay.Pos at = RefineryScroll.origin(s);
        if (InventoryUiController.hitRect(click.x, click.y, at.x + n.x + 10f, at.y + n.y + 52f,
                RefineryOverlay.NODE_W - 20f, 28f)) {
            return true;
        }

        int choices = RefineryOverlay.dropdownChoices(s, n);
        HudOverlay.Pos origin = RefineryScroll.origin(s);
        float dx = origin.x + n.x + 10f, dy = origin.y + n.y + 80f, dw = RefineryOverlay.NODE_W - 20f;
        float totalH = (choices + 1) * 24f;
        if (!InventoryUiController.hitRect(click.x, click.y, dx, dy, dw, totalH)) return false;

        int row = (int) ((click.y - dy) / 24f);
        if (n.kind == RefineryNodeKind.MODIFIER) chooseMod(n, row);
        else chooseOre(n, row);
        return true;
    }

    private void chooseOre(RefineryNode n, int row) {
        java.util.List<MineralRegistry.OreType> ores = RefineryController.getAvailableOres(s.getHangarFor(s.activeStation));
        n.filterOre = (row <= 0 || row > ores.size()) ? null : ores.get(row - 1);
        s.setStatus("INPUT #" + n.id + " MATERIAL: " + n.getFilterLabel());
    }

    /** The first row empties the slot; the others fit one of the modifications on hand. */
    private void chooseMod(RefineryNode n, int row) {
        java.util.List<RefineryModSpec> mods = RefineryModSlot.available(s);
        if (row <= 0 || row > mods.size()) RefineryModSlot.empty(s, n);
        else RefineryModSlot.fit(s, n, mods.get(row - 1));
    }

    public void handleMouseMove(float xpos, float ypos) {
        if (isDraggingNode()) {
            dragNode(xpos, ypos);
        } else if (isOpen()) {
            RefineryScroll.drag(s, s.getRefineryFor(s.activeStation), new HudOverlay.Pos(xpos, ypos));
        }
    }

    private void dragNode(float xpos, float ypos) {
        RefineryNode node = s.getRefineryFor(s.activeStation).findNode(s.draggingRefineryNodeId);
        if (node == null) return;
        HudOverlay.Pos origin = RefineryScroll.origin(s);
        node.x = clamp(xpos - origin.x - s.refineryDragOffX, RefineryLayout.MIN_X,
            RefineryScroll.LAYOUT_WIDTH - RefineryOverlay.NODE_W);
        node.y = clamp(ypos - origin.y - s.refineryDragOffY, RefineryLayout.MIN_Y,
            RefineryScroll.LAYOUT_HEIGHT - RefineryOverlay.NODE_H);
    }

    private boolean isDraggingNode() {
        return isOpen() && s.draggingRefineryNodeId > 0;
    }

    public void handleMouseRelease() {
        s.draggingRefineryNodeId = 0;
        s.refineryView.drag = RefineryView.Drag.NONE;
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
        else if (idx == 1) addRefinery(graph);
        else if (idx == 2) spawnNode(graph, RefineryNodeKind.OUTPUT, 620f);
        else if (idx == 3) toggleRun(graph);
        else if (idx == 4) { graph.wires.clear(); s.setStatus("CLEARED REFINERY WIRES"); }
        else if (idx == 5) tidyUp(graph);
        else spawnNode(graph, RefineryNodeKind.MODIFIER, 200f);
    }

    /** Adds a refinery node, unless the station already runs as many as it may. */
    private void addRefinery(RefineryGraph graph) {
        if (RefineryLimit.isFull(s, s.activeStation.id, graph)) {
            s.setStatus("THIS STATION RUNS AT MOST " + RefineryLimit.maxFor(s, s.activeStation.id) + " REFINERIES");
            return;
        }
        spawnNode(graph, RefineryNodeKind.REFINERY, 340f);
    }

    private void tidyUp(RefineryGraph graph) {
        RefineryLayout.arrange(graph, s.winWidth * 0.80f, s.winHeight * 0.80f);
        s.refineryView.reset();
        s.setStatus("TIDIED REFINERY LAYOUT");
    }

    /** Adds a node in the part of the layout that is on screen. */
    private void spawnNode(RefineryGraph graph, RefineryNodeKind kind, float baseX) {
        float offsetY = 120f + (graph.nodes.size() % 4) * 32f;
        float x = s.refineryView.scrollX + baseX + (graph.nodes.size() % 3) * 20f;
        graph.addNode(kind, Math.min(x, RefineryScroll.LAYOUT_WIDTH - RefineryOverlay.NODE_W),
            Math.min(s.refineryView.scrollY + offsetY, RefineryScroll.LAYOUT_HEIGHT - RefineryOverlay.NODE_H));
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
        // A modification in the slot goes back to the hangar first, or the node stays.
        if (n.kind == RefineryNodeKind.MODIFIER && n.modItemId != null && !RefineryModSlot.empty(s, n)) return true;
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
        if (!n.kind.hasDropdown) return false;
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
        if (s.wiringFromNodeId > 0 && hitTargetPort(graph, n, nodePos, click)) {
            if (graph.addWire(s.wiringFromNodeId, n.id)) {
                s.setStatus("WIRED NODE #" + s.wiringFromNodeId + " -> #" + n.id);
            } else if (isModifier(graph, s.wiringFromNodeId)) {
                s.setStatus("A MODIFIER WIRES TO ONE REFINERY, AND A REFINERY TAKES ONE MODIFIER");
            }
            s.wiringFromNodeId = 0;
            return true;
        }
        return false;
    }

    private static boolean isModifier(RefineryGraph graph, int nodeId) {
        RefineryNode node = graph.findNode(nodeId);
        return node != null && node.kind == RefineryNodeKind.MODIFIER;
    }

    /** A modifier's wire ends at a refinery's modifier port; any other at its input port. */
    private boolean hitTargetPort(RefineryGraph graph, RefineryNode n, Pt nodePos, Pt click) {
        if (isModifier(graph, s.wiringFromNodeId)) {
            return n.kind == RefineryNodeKind.REFINERY && hitModPort(nodePos, click);
        }
        float py = nodePos.y + RefineryOverlay.NODE_H * 0.5f - 10f;
        return n.kind.hasInputPort && hitInputPort(nodePos, py, click);
    }

    private static boolean hitModPort(Pt nodePos, Pt click) {
        return InventoryUiController.hitRect(click.x, click.y, nodePos.x - 10f,
            RefineryOverlay.modPortY(nodePos.y) - 10f, 20f, 20f);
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
