package spaceinc.ui.automation;

import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The "tidy up" arrangement of a refinery's nodes. */
class RefineryLayoutTest {
    /** The refinery window of a 1440 by 900 game. */
    private static final float WIDTH = 1152f;
    private static final float HEIGHT = 720f;

    private final RefineryGraph graph = new RefineryGraph();

    private RefineryNode input(float y) {
        return graph.addNode(RefineryNodeKind.INPUT, 500f, y);
    }

    private RefineryNode refinery(float y) {
        return graph.addNode(RefineryNodeKind.REFINERY, 20f, y);
    }

    private RefineryNode output(float y) {
        return graph.addNode(RefineryNodeKind.OUTPUT, 200f, y);
    }

    private void chain(RefineryNode in, RefineryNode mid, RefineryNode out) {
        graph.addWire(in.id, mid.id);
        graph.addWire(mid.id, out.id);
    }

    private void tidy() {
        RefineryLayout.arrange(graph, WIDTH, HEIGHT);
    }

    private int overlaps() {
        int count = 0;
        for (RefineryNode a : graph.nodes) {
            for (RefineryNode b : graph.nodes) {
                boolean apart = Math.abs(a.x - b.x) >= RefineryOverlay.NODE_W
                    || Math.abs(a.y - b.y) >= RefineryOverlay.NODE_H;
                if (a.id < b.id && !apart) count++;
            }
        }
        return count;
    }

    private boolean allInView(float width, float height) {
        return graph.nodes.stream().allMatch(n -> n.x >= RefineryLayout.MIN_X && n.y >= RefineryLayout.MIN_Y
            && n.x <= RefineryLayout.maxX(width) + 0.01f && n.y <= RefineryLayout.maxY(height) + 0.01f);
    }

    @Test
    void theViewLimitsLeaveANodeInsideTheWindow() {
        assertEquals(WIDTH - RefineryOverlay.NODE_W - 16f, RefineryLayout.maxX(WIDTH));
        assertEquals(HEIGHT - RefineryOverlay.NODE_H - 62f, RefineryLayout.maxY(HEIGHT));
    }

    @Test
    void aChainIsLaidOutLeftToRightOnOneRowInTheMiddle() {
        RefineryNode in = input(600f), mid = refinery(100f), out = output(300f);
        chain(in, mid, out);

        tidy();

        assertAll(
            () -> assertTrue(in.x < mid.x && mid.x < out.x),
            () -> assertEquals(in.y, mid.y),
            () -> assertEquals(mid.y, out.y),
            () -> assertEquals((RefineryLayout.MIN_Y + RefineryLayout.maxY(HEIGHT)) / 2f, mid.y, 0.01f),
            () -> assertEquals((RefineryLayout.MIN_X + RefineryLayout.maxX(WIDTH)) / 2f, mid.x, 0.01f));
    }

    @Test
    void tidyingKeepsNodesAndWires() {
        RefineryNode in = input(600f), mid = refinery(100f), out = output(300f);
        chain(in, mid, out);

        tidy();

        assertEquals(List.of(in, mid, out), graph.nodes);
        assertEquals(2, graph.wires.size());
    }

    private List<RefineryNode[]> chains(int count) {
        List<RefineryNode[]> chains = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RefineryNode[] c = {input(100f + i * 50f), refinery(500f - i * 50f), output(300f)};
            chain(c[0], c[1], c[2]);
            chains.add(c);
        }
        return chains;
    }

    @Test
    void separateChainsEachGetTheirOwnRow() {
        List<RefineryNode[]> chains = chains(3);

        tidy();

        assertTrue(chains.stream().allMatch(c -> c[0].y == c[1].y && c[1].y == c[2].y));
        assertEquals(3, chains.stream().map(c -> c[0].y).distinct().count());
        assertEquals(0, overlaps());
    }

    @Test
    void wiresAreUncrossed() {
        RefineryNode topIn = input(100f), bottomIn = input(400f);
        RefineryNode first = refinery(100f), second = refinery(400f);
        RefineryNode shared = output(250f);
        graph.addWire(topIn.id, second.id);
        graph.addWire(bottomIn.id, first.id);
        graph.addWire(first.id, shared.id);
        graph.addWire(second.id, shared.id);

        tidy();

        assertEquals(topIn.y < bottomIn.y, second.y < first.y);
        assertEquals(0, overlaps());
    }

    @Test
    void aShorterColumnIsCentredBesideATallerOne() {
        RefineryNode in = input(100f);
        RefineryNode a = refinery(100f), b = refinery(300f), c = refinery(500f);
        for (RefineryNode mid : List.of(a, b, c)) graph.addWire(in.id, mid.id);

        tidy();

        assertEquals(b.y, in.y, 0.01f);
        assertTrue(a.y < b.y && b.y < c.y);
    }

    @Test
    void unwiredNodesGoBelowTheWiredOnes() {
        RefineryNode lonely = input(80f), spare = output(90f);
        RefineryNode in = input(600f), mid = refinery(600f), out = output(600f);
        chain(in, mid, out);

        tidy();

        assertTrue(lonely.y > in.y && spare.y > out.y);
        assertTrue(lonely.x < spare.x);
        assertEquals(0, overlaps());
    }

    @Test
    void aWireBetweenTwoRefineriesKeepsThemInOneColumn() {
        RefineryNode a = refinery(100f), b = refinery(300f);
        graph.addWire(a.id, b.id);

        tidy();

        assertEquals(a.x, b.x);
        assertTrue(a.y < b.y);
    }

    @Test
    void wiresToMissingNodesAreIgnored() {
        RefineryNode in = input(100f), mid = refinery(200f);
        graph.wires.add(new RefineryGraph.Wire(in.id, 99));
        graph.wires.add(new RefineryGraph.Wire(99, mid.id));

        tidy();

        assertEquals(0, overlaps());
        assertTrue(in.x < mid.x);
    }

    @Test
    void anEmptyLayoutStaysEmpty() {
        tidy();

        assertTrue(graph.nodes.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"640, 480", "1152, 720", "2048, 1152"})
    void aDefaultRefineryFitsInViewWithoutOverlap(float width, float height) {
        chains(2);

        RefineryLayout.arrange(graph, width, height);

        assertEquals(0, overlaps());
        assertTrue(width < 800f || allInView(width, height));
    }

    @Test
    void rowsCloseUpToFitTheWindow() {
        chains(5);

        tidy();

        assertTrue(allInView(WIDTH, HEIGHT));
        assertEquals(0, overlaps());
    }

    @Test
    void aCrowdedLayoutRunsPastTheEdgeRatherThanOverlap() {
        chains(14);

        tidy();

        assertEquals(0, overlaps());
        assertEquals(RefineryLayout.MIN_Y, graph.nodes.stream().map(n -> n.y).min(Float::compare).orElseThrow());
        assertTrue(graph.nodes.stream().anyMatch(n -> n.y > RefineryLayout.maxY(HEIGHT)));
    }

    @Test
    void aNarrowWindowKeepsAGapBetweenColumns() {
        List<RefineryNode[]> chains = chains(1);

        RefineryLayout.arrange(graph, 300f, HEIGHT);

        RefineryNode[] c = chains.get(0);
        assertEquals(RefineryLayout.MIN_X, c[0].x);
        assertEquals(RefineryOverlay.NODE_W + 40f, c[1].x - c[0].x, 0.01f);
    }

    @Test
    void tidyingTwiceChangesNothing() {
        chains(4);
        input(10f);
        tidy();
        Map<Integer, List<Float>> first = positions();

        tidy();

        assertEquals(first, positions());
    }

    private Map<Integer, List<Float>> positions() {
        return graph.nodes.stream().sorted(Comparator.comparingInt(n -> n.id))
            .collect(Collectors.toMap(n -> n.id, n -> List.of(n.x, n.y)));
    }
}
