package spaceinc.ui.automation;

import spaceinc.config.LogisticsRules;
import spaceinc.drones.Drone;
import spaceinc.drones.logistics.LogisticsKit;
import spaceinc.drones.logistics.SupplyRequest;
import spaceinc.game.GameState;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.PlayerStructure;
import spaceinc.testsupport.AutomationKit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactorySupplyPanelTest {
    private static final FactorySupplyPanel.Frame FRAME = new FactorySupplyPanel.Frame(100f, 50f, 1100f);
    /** The middle of the [-] and [+] buttons. */
    private static final float MINUS_X = 100f + 752f + 118f + 13f;
    private static final float PLUS_X = MINUS_X + 32f;
    private static final float BUTTON_Y = 50f + 42f + 14f;

    private GameState game;
    private PlayerStructure factory;
    private FactoryGraph graph;

    @BeforeEach
    void plateFactory() {
        game = AutomationKit.game();
        factory = LogisticsKit.plateFactory(game, 20f);
        graph = game.getFactoryFor(factory.id);
    }

    private SupplyRequest ironRequest() {
        return game.logistics.requests(game, LogisticsKit.site(game, factory)).getFirst();
    }

    @Test
    void aShortageWithoutADroneSaysSo() {
        assertEquals("NO DRONE", FactorySupplyPanel.status(game, ironRequest()));
    }

    @Test
    void aShortageNobodyCanFillHasNoSource() {
        LogisticsKit.hauler(game, factory);

        assertEquals("NO SOURCE", FactorySupplyPanel.status(game, ironRequest()));
    }

    @Test
    void theDroneFetchingTheItemIsShown() {
        Drone d = LogisticsKit.hauler(game, factory);
        d.state = Drone.State.TRANSIT_TO_PICKUP;
        d.pickupPlan.put(LogisticsKit.IRON, 4);

        assertEquals("FETCHING", FactorySupplyPanel.status(game, ironRequest()));
        d.pickupPlan.clear();
        d.state = Drone.State.TRANSIT_TO_DROPOFF;
        d.itemCargo.put(LogisticsKit.IRON, 4);
        assertEquals("DELIVERING", FactorySupplyPanel.status(game, ironRequest()));
    }

    @Test
    void theBufferButtonsChangeTheFactorysBuffer() {
        assertTrue(FactorySupplyPanel.tryClick(game, graph, FRAME, PLUS_X, BUTTON_Y));
        assertEquals(3, graph.bufferJobs);
        assertEquals("FACTORY BUFFER: 3 JOBS OF EACH INPUT", game.statusMsg);

        FactorySupplyPanel.tryClick(game, graph, FRAME, MINUS_X, BUTTON_Y);
        FactorySupplyPanel.tryClick(game, graph, FRAME, MINUS_X, BUTTON_Y);
        FactorySupplyPanel.tryClick(game, graph, FRAME, MINUS_X, BUTTON_Y);
        assertEquals(LogisticsRules.MIN_BUFFER_JOBS, graph.bufferJobs);
    }

    @Test
    void clicksElsewhereLeaveTheBufferAlone() {
        assertFalse(FactorySupplyPanel.tryClick(game, graph, FRAME, PLUS_X, BUTTON_Y + 60f));
        assertEquals(0, graph.bufferJobs);
    }
}
