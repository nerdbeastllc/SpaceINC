package spaceinc.structures;

import spaceinc.config.LogisticsRules;
import spaceinc.drones.logistics.LogisticsKit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FactoryDemandTest {
    private FactoryGraph graph;
    private FactoryNode assembler;

    @BeforeEach
    void plateLine() {
        graph = FactoryGraph.createDefault();
        assembler = graph.findNode(3);
        assembler.blueprintId = LogisticsKit.PLATES;
    }

    @Test
    void aRunningLineWantsTwoJobsOfEachInput() {
        assertEquals(Map.of("EL_FE", 16, "EL_TI", 8), FactoryDemand.targets(graph));
    }

    @Test
    void aPausedFactoryWantsNothing() {
        graph.running = false;

        assertEquals(Map.of(), FactoryDemand.targets(graph));
    }

    @Test
    void noGraphWantsNothing() {
        assertEquals(Map.of(), FactoryDemand.targets(null));
    }

    @Test
    void anAssemblerWithoutABlueprintWantsNothing() {
        assembler.blueprintId = null;

        assertEquals(Map.of(), FactoryDemand.targets(graph));
    }

    @Test
    void anAssemblerWithNowhereToPutItsWorkWantsNothing() {
        graph.wires.removeIf(w -> w.fromNodeId == assembler.id);

        assertEquals(Map.of(), FactoryDemand.targets(graph));
    }

    @Test
    void onlyInputsThatAreWiredInAreWanted() {
        graph.findNode(1).filterItemId = "EL_FE";
        graph.findNode(2).filterItemId = "EL_CU";

        assertEquals(Map.of("EL_FE", 16), FactoryDemand.targets(graph));
    }

    @Test
    void twoLinesUsingTheSameInputAddUp() {
        FactoryNode second = graph.addNode(FactoryNodeKind.ASSEMBLER, 360f, 400f);
        second.blueprintId = LogisticsKit.PLATES;
        FactoryNode secondOutput = graph.addNode(FactoryNodeKind.OUTPUT, 680f, 400f);
        graph.addWire(1, second.id, 0);
        graph.addWire(2, second.id, 1);
        // Each output port takes one wire, so the second line needs an output of its own.
        graph.addWire(second.id, secondOutput.id, 0);

        assertEquals(Map.of("EL_FE", 32, "EL_TI", 16), FactoryDemand.targets(graph));
    }

    @Test
    void aFactoryMayKeepABiggerBuffer() {
        graph.bufferJobs = 3;

        assertEquals(Map.of("EL_FE", 24, "EL_TI", 12), FactoryDemand.targets(graph));
    }

    @Test
    void anOutOfRangeBufferIsKeptInRange() {
        graph.bufferJobs = 40;

        assertEquals(LogisticsRules.MAX_BUFFER_JOBS, FactoryDemand.bufferJobs(graph));
    }

    @Test
    void withoutItsOwnBufferAFactoryUsesTheDefault() {
        assertEquals(LogisticsRules.get().bufferJobs(), FactoryDemand.bufferJobs(graph));
    }
}
