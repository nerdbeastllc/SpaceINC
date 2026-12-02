package spaceinc.structures;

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

/** The factory's nodes and wires, with FactoryNode and FactoryNodeKind. */
class FactoryGraphTest {
    private FactoryGraph graph;

    @BeforeEach
    void defaultGraph() {
        graph = FactoryGraph.createDefault();
    }

    private List<String> wires() {
        return graph.wires.stream().map(w -> w.fromNodeId + ">" + w.toNodeId + ":" + w.toPort).toList();
    }

    @Test
    void aNewFactoryIsWiredFromTwoInputsToOneOutput() {
        assertEquals(List.of("1>3:0", "2>3:1", "3>4:0"), wires());
        assertEquals(List.of(FactoryNodeKind.INPUT, FactoryNodeKind.INPUT, FactoryNodeKind.ASSEMBLER,
            FactoryNodeKind.OUTPUT), graph.nodes.stream().map(n -> n.kind).toList());
        assertTrue(graph.running);
    }

    @Test
    void addedNodesGetFreshIds() {
        graph.removeNode(4);

        FactoryNode added = graph.addNode(FactoryNodeKind.OUTPUT, 1f, 2f);

        assertEquals(5, added.id);
        assertSame(added, graph.findNode(5));
        assertNull(graph.findNode(4));
    }

    @Test
    void aPortTakesOneWireAndTheLatestWins() {
        assertTrue(graph.addWire(2, 3, 0));

        assertEquals(List.of("2>3:1", "3>4:0", "2>3:0"), wires());
    }

    @Test
    void anAssemblerHasSevenPorts() {
        assertTrue(graph.addWire(1, 3, 6));

        assertFalse(graph.addWire(1, 3, 7));
    }

    @ParameterizedTest
    @CsvSource({"4, 3, 0", "1, 3, -1", "1, 4, 1", "3, 1, 0", "3, 3, 0", "99, 3, 0", "1, 99, 0"})
    void impossibleWiresAreRefused(int from, int to, int port) {
        assertFalse(graph.addWire(from, to, port));

        assertEquals(3, graph.wires.size());
    }

    @Test
    void removingANodeRemovesItsWires() {
        graph.removeNode(3);

        assertTrue(graph.wires.isEmpty());
        assertEquals(3, graph.nodes.size());
    }

    @ParameterizedTest
    @CsvSource({"INPUT, 0, 1", "ASSEMBLER, 7, 1", "OUTPUT, 1, 0"})
    void eachKindHasItsPorts(FactoryNodeKind kind, int left, int right) {
        assertEquals(List.of(left, right), List.of(kind.leftPorts, kind.rightPorts));
    }

    @Test
    void anInputIsNamedForItsMaterial() {
        FactoryNode input = graph.findNode(1);
        assertEquals("ANY MAT", input.getFilterLabel());

        input.filterItemId = "EL_FE";
        assertEquals("IRON", input.getFilterLabel());

        input.filterItemId = "EL_FORGOTTEN";
        assertEquals("EL_FORGOTTEN", input.getFilterLabel());
    }

    @Test
    void anAssemblerIsNamedForItsBlueprint() {
        FactoryNode assembler = graph.findNode(3);

        assertAll(() -> assertEquals("SELECT BLUEPRINT", assembler.getBlueprintLabel()));
        assembler.blueprintId = "BP_HULL_PLATE";
        assertEquals("BP: HULL PLATE", assembler.getBlueprintLabel());
        assembler.blueprintId = "BP_FORGOTTEN";
        assertEquals("BP_FORGOTTEN", assembler.getBlueprintLabel());
    }
}
