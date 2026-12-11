package spaceinc.structures;

import spaceinc.items.ElementRarity;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.AutomationKit;
import spaceinc.ui.automation.RefineryView;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The refinery's nodes and wires, with RefineryNode, RefineryNodeKind and RefineryView. */
class RefineryGraphTest {
    private RefineryGraph graph;

    @BeforeEach
    void defaultGraph() {
        graph = RefineryGraph.createDefault();
    }

    private List<String> wires() {
        return graph.wires.stream().map(w -> w.fromNodeId + ">" + w.toNodeId).toList();
    }

    @Test
    void aNewRefineryHasOneUnwiredNodeOfEachKind() {
        assertEquals(List.of(RefineryNodeKind.INPUT, RefineryNodeKind.REFINERY, RefineryNodeKind.OUTPUT), graph.nodes.stream().map(n -> n.kind).toList());
        assertTrue(graph.wires.isEmpty());
        assertTrue(graph.running);
    }

    @Test
    void addedNodesGetFreshIds() {
        graph.removeNode(3);

        RefineryNode added = graph.addNode(RefineryNodeKind.OUTPUT, 5f, 6f);

        assertEquals(4, added.id);
        assertSame(added, graph.findNode(4));
        assertNull(graph.findNode(3));
    }

    @Test
    void wiresRunFromOutputPortsToInputPorts() {
        assertTrue(graph.addWire(1, 2));
        assertTrue(graph.addWire(2, 3));

        assertEquals(List.of("1>2", "2>3"), wires());
    }

    @ParameterizedTest
    @CsvSource({"3, 2", "2, 1", "2, 2", "1, 99", "99, 2"})
    void impossibleWiresAreRefused(int from, int to) {
        assertFalse(graph.addWire(from, to));

        assertTrue(graph.wires.isEmpty());
    }

    @Test
    void aWireIsNotLaidTwice() {
        graph.addWire(1, 2);

        assertFalse(graph.addWire(1, 2));

        assertEquals(1, graph.wires.size());
    }

    @Test
    void aNodeCanFeedAndBeFedBySeveral() {
        graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);

        assertTrue(graph.addWire(1, 2) && graph.addWire(1, 4) && graph.addWire(2, 3) && graph.addWire(4, 3));
    }

    @Test
    void removingANodeRemovesItsWires() {
        graph.addWire(1, 2);
        graph.addWire(2, 3);
        graph.addWire(1, 3);

        graph.removeNode(2);

        assertEquals(List.of("1>3"), wires());
        assertEquals(2, graph.nodes.size());
    }

    @ParameterizedTest
    @CsvSource({"0.50, 50, 50", "0.80, 80, 20", "1.00, 95, 5", "0.00, 5, 95", "-1.0, 5, 95"})
    void efficiencyStaysBetweenItsLimits(float base, int percent, int loss) {
        graph.baseEfficiency = base;

        assertEquals(percent, graph.getEfficiencyPercent());
        assertEquals(loss, graph.getLossPercent());
    }

    @ParameterizedTest
    @CsvSource({"0.50, 5, 2, 1", "0.95, 9, 3, 1", "0.80, 8, 3, 1", "0.05, 1, 1, 1"})
    void scarcerElementsYieldLessButNeverNothing(float base, int common, int uncommon, int rare) {
        graph.baseEfficiency = base;

        assertAll(
            () -> assertEquals(common, graph.getYield(ElementRarity.COMMON)),
            () -> assertEquals(uncommon, graph.getYield(ElementRarity.UNCOMMON)),
            () -> assertEquals(rare, graph.getYield(ElementRarity.RARE)));
    }

    @Test
    void refineriesAreCounted() {
        graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);

        assertEquals(2, graph.countRefineries());
    }

    @Test
    void theConfiguredGameRunsThreeRefineriesAtAStation() {
        for (int i = 0; i < 20; i++) graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);

        assertEquals(3, graph.nodes.stream().filter(graph::isWithinLimit)
            .filter(n -> n.kind == RefineryNodeKind.REFINERY).count());
    }

    @Test
    void aConfiguredLimitCoversTheOldestRefineries() {
        RefineryNode second = graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);
        RefineryNode third = graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);

        AutomationKit.withRefineryLimit(2, () -> {
            assertTrue(graph.isWithinLimit(second));
            assertFalse(graph.isWithinLimit(third));
        });
    }

    @Test
    void anInputIsNamedForItsFilter() {
        RefineryNode input = graph.findNode(1);
        assertEquals("ANY ORE", input.getFilterLabel());

        input.filterOre = MineralRegistry.requireOre("WATER_ICE");

        assertEquals("WATER ICE", input.getFilterLabel());
    }

    @ParameterizedTest
    @CsvSource({"INPUT, false, true", "REFINERY, true, true", "OUTPUT, true, false", "MODIFIER, false, true"})
    void eachKindHasItsPorts(RefineryNodeKind kind, boolean in, boolean out) {
        assertEquals(List.of(in, out), List.of(kind.hasInputPort, kind.hasOutputPort));
    }

    @Test
    void resettingTheViewReturnsToTheCornerAndLetsGo() {
        RefineryView view = new RefineryView();
        view.scrollX = 40f;
        view.scrollY = 50f;
        view.drag = RefineryView.Drag.PAN;

        view.reset();

        assertAll(
            () -> assertEquals(0f, view.scrollX),
            () -> assertEquals(0f, view.scrollY),
            () -> assertEquals(RefineryView.Drag.NONE, view.drag));
    }
}
