package spaceinc.ui.automation;

import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Node placement in the refinery window, and the "tidy up" arrangement.
 *
 * Tidying puts each node kind in its own column, left to right in
 * {@link RefineryNodeKind} order. Wired-together nodes share a band of rows,
 * ordered to limit wire crossings; unwired nodes go below. Only positions change.
 */
public final class RefineryLayout {
    /** Smallest node position, relative to the window's top-left corner. */
    static final float MIN_X = 16f;
    static final float MIN_Y = 80f;

    private static final float ROW_PITCH = RefineryOverlay.NODE_H + 22f;
    private static final float COLUMN_PITCH = RefineryOverlay.NODE_W + 140f;
    /** The closest tidying packs nodes; a layout that needs more room is scrolled. */
    private static final float MIN_ROW_PITCH = RefineryOverlay.NODE_H + 8f;
    private static final float MIN_COLUMN_PITCH = RefineryOverlay.NODE_W + 40f;
    /** Column reordering passes: the outer columns, the middle, then the outer columns again. */
    private static final RefineryNodeKind[] SWEEP = {
        RefineryNodeKind.INPUT, RefineryNodeKind.OUTPUT, RefineryNodeKind.REFINERY,
        RefineryNodeKind.MODIFIER, RefineryNodeKind.INPUT, RefineryNodeKind.OUTPUT
    };
    private static final Comparator<RefineryNode> TOP_DOWN =
        Comparator.<RefineryNode>comparingDouble(n -> n.y).thenComparingInt(n -> n.id);

    private RefineryLayout() {}

    /** Largest x at which a node is wholly in view in an unscrolled window of this width. */
    static float maxX(float windowW) {
        return windowW - RefineryOverlay.NODE_W - 16f;
    }

    /** Largest y at which a node is wholly in view in an unscrolled window of this height. */
    static float maxY(float windowH) {
        return windowH - RefineryOverlay.NODE_H - 62f;
    }

    public static void arrange(RefineryGraph graph, float windowW, float windowH) {
        Map<RefineryNode, Float> rows = new HashMap<>();
        int totalRows = 0;
        for (List<RefineryNode> group : groups(graph)) {
            int bandRows = tallest(columns(group));
            for (Map.Entry<RefineryNode, Float> e : rowsWithinBand(graph, group).entrySet()) {
                rows.put(e.getKey(), totalRows + e.getValue());
            }
            totalRows += bandRows;
        }
        place(rows, totalRows, new float[]{ maxX(windowW), maxY(windowH) });
    }

    /**
     * Centers the grid in the window, closing up the spacing when it would not fit. Nodes
     * never overlap: a grid still too large starts at the top left and runs past the edge.
     */
    private static void place(Map<RefineryNode, Float> rows, int totalRows, float[] max) {
        int gaps = Math.max(1, totalRows - 1);
        float rowPitch = Math.max(MIN_ROW_PITCH, Math.min(ROW_PITCH, (max[1] - MIN_Y) / gaps));
        float top = MIN_Y + Math.max(0f, max[1] - MIN_Y - rowPitch * (totalRows - 1)) * 0.5f;
        boolean modifiers = rows.keySet().stream().anyMatch(n -> n.kind == RefineryNodeKind.MODIFIER);
        int columnGaps = modifiers ? 3 : 2;
        float columnPitch = Math.max(MIN_COLUMN_PITCH, Math.min(COLUMN_PITCH, (max[0] - MIN_X) / columnGaps));
        float left = MIN_X + Math.max(0f, max[0] - MIN_X - columnPitch * columnGaps) * 0.5f;
        rows.forEach((node, row) -> {
            node.x = left + columnOf(node.kind, modifiers) * columnPitch;
            node.y = top + row * rowPitch;
        });
    }

    /** Left to right: inputs, modifiers (only if there are any), refineries, outputs. */
    private static int columnOf(RefineryNodeKind kind, boolean modifiers) {
        int shift = modifiers ? 1 : 0;
        return switch (kind) {
            case INPUT -> 0;
            case MODIFIER -> 1;
            case REFINERY -> 1 + shift;
            case OUTPUT -> 2 + shift;
        };
    }

    /** Sets of wired-together nodes from the top down, then all unwired nodes as one set. */
    private static List<List<RefineryNode>> groups(RefineryGraph graph) {
        List<List<RefineryNode>> result = new ArrayList<>();
        List<RefineryNode> unwired = new ArrayList<>();
        Set<RefineryNode> seen = new HashSet<>();
        for (RefineryNode node : graph.nodes.stream().sorted(TOP_DOWN).toList()) {
            if (!seen.add(node)) continue;
            List<RefineryNode> group = collectGroup(graph, node, seen);
            if (group.size() > 1) result.add(group);
            else unwired.add(node);
        }
        if (!unwired.isEmpty()) result.add(unwired);
        return result;
    }

    private static List<RefineryNode> collectGroup(RefineryGraph graph, RefineryNode start, Set<RefineryNode> seen) {
        List<RefineryNode> group = new ArrayList<>();
        Deque<RefineryNode> pending = new ArrayDeque<>(List.of(start));
        while (!pending.isEmpty()) {
            RefineryNode node = pending.pop();
            group.add(node);
            for (RefineryNode next : neighbours(graph, node)) {
                if (seen.add(next)) pending.push(next);
            }
        }
        return group;
    }

    private static List<RefineryNode> neighbours(RefineryGraph graph, RefineryNode node) {
        List<RefineryNode> result = new ArrayList<>();
        for (RefineryGraph.Wire w : graph.wires) {
            if (w.fromNodeId == node.id) result.add(graph.findNode(w.toNodeId));
            if (w.toNodeId == node.id) result.add(graph.findNode(w.fromNodeId));
        }
        result.removeIf(Objects::isNull);
        return result;
    }

    /** The group's nodes split by kind, each column in its current top-down order. */
    private static List<List<RefineryNode>> columns(List<RefineryNode> group) {
        List<List<RefineryNode>> columns = new ArrayList<>();
        for (RefineryNodeKind kind : RefineryNodeKind.values()) {
            columns.add(new ArrayList<>(group.stream().filter(n -> n.kind == kind).sorted(TOP_DOWN).toList()));
        }
        return columns;
    }

    private static int tallest(List<List<RefineryNode>> columns) {
        return columns.stream().mapToInt(List::size).max().orElse(0);
    }

    /** Row of each node counted from the top of its band; shorter columns are centered. */
    private static Map<RefineryNode, Float> rowsWithinBand(RefineryGraph graph, List<RefineryNode> group) {
        List<List<RefineryNode>> columns = columns(group);
        int bandRows = tallest(columns);
        Map<RefineryNode, Float> rows = new HashMap<>();
        for (List<RefineryNode> column : columns) stack(column, bandRows, rows);
        for (RefineryNodeKind kind : SWEEP) {
            List<RefineryNode> column = columns.get(kind.ordinal());
            column.sort(Comparator.comparingDouble(n -> wiredRow(graph, n, rows)));
            stack(column, bandRows, rows);
        }
        return rows;
    }

    private static void stack(List<RefineryNode> column, int bandRows, Map<RefineryNode, Float> rows) {
        float first = (bandRows - column.size()) * 0.5f;
        for (int i = 0; i < column.size(); i++) rows.put(column.get(i), first + i);
    }

    /** Average row of the nodes wired to this one from other columns. */
    private static double wiredRow(RefineryGraph graph, RefineryNode node, Map<RefineryNode, Float> rows) {
        return neighbours(graph, node).stream()
            .filter(other -> other.kind != node.kind)
            .mapToDouble(rows::get)
            .average()
            .orElse(rows.get(node));
    }
}
