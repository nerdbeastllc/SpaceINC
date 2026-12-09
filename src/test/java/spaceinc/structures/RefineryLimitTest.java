package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An NPC station runs three refineries at once; the player's own structures run more. */
class RefineryLimitTest {
    private static final String NPC_STATION = "SOL_MARKET";

    private static RefineryGraph withRefineries(int count) {
        RefineryGraph graph = new RefineryGraph();
        for (int i = 0; i < count; i++) graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);
        return graph;
    }

    @Test
    void theConfigCapsNpcStationsAtThreeAndPlayerStructuresAtEight() {
        assertEquals(3, ItemCatalog.get().economy.refining().maxRefineries());
        assertEquals(8, ItemCatalog.get().economy.refining().playerMaxRefineries());
    }

    @Test
    void anNpcStationIsFullAtThree() {
        GameState s = TestGames.sol();

        assertFalse(RefineryLimit.isFull(s, NPC_STATION, withRefineries(2)));
        assertTrue(RefineryLimit.isFull(s, NPC_STATION, withRefineries(3)));
        assertEquals("2 / 3", RefineryLimit.countText(s, NPC_STATION, withRefineries(2)));
    }

    @Test
    void aPlayerStructureRunsUpToEight() {
        GameState s = TestGames.sol();
        PlayerStructure own = AutomationKit.structure(s, StructureType.STORAGE_DEPOT, 100f);

        assertEquals(8, RefineryLimit.maxFor(s, own.id));
        assertFalse(RefineryLimit.isFull(s, own.id, withRefineries(3)));
        assertTrue(RefineryLimit.isFull(s, own.id, withRefineries(8)));
    }

    @Test
    void onlyTheFirstThreeNodesAtAnNpcStationRun() {
        GameState s = TestGames.sol();
        RefineryGraph graph = withRefineries(5);
        int max = RefineryLimit.maxFor(s, NPC_STATION);

        long running = graph.nodes.stream().filter(n -> graph.isWithinLimit(n, max)).count();

        assertEquals(3, running);
    }
}
