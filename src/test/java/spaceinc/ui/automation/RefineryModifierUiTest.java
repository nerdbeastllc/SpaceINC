package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Placing, wiring and filling a Modifier node in the refinery window. */
class RefineryModifierUiTest {
    private static final float HALF_HEIGHT = RefineryOverlay.NODE_H * 0.5f;
    /** Where the slot's list starts below a node's top, and the height of each row in it. */
    private static final float LIST_TOP = 80f;
    private static final float ROW = 24f;

    private GameState game;
    private TestUi player;
    private ShipInventory hangar;
    private RefineryGraph graph;
    private RefineryNode refinery;
    private RefineryNode modifier;

    @BeforeEach
    void openRefineryWithAModifier() {
        TestSandbox.empty();
        game = AutomationKit.game();
        player = new TestUi(game);
        game.activeStation = AutomationKit.market(game);
        game.refineryOpen = true;
        hangar = AutomationKit.roomy(game.getHangarFor(game.activeStation));
        graph = game.getRefineryFor(game.activeStation);
        refinery = graph.findNode(2);
        modifier = graph.addNode(RefineryNodeKind.MODIFIER, 60f, 260f);
    }

    private HudOverlay.Pos on(RefineryNode node, float dx, float dy) {
        HudOverlay.Pos origin = RefineryScroll.origin(game);
        return new HudOverlay.Pos(origin.x + node.x + dx, origin.y + node.y + dy);
    }

    private void clickOn(RefineryNode node, float dx, float dy) {
        HudOverlay.Pos at = on(node, dx, dy);
        player.click(at.x, at.y);
    }

    private void openList() {
        clickOn(modifier, 40f, 66f);
    }

    /** Clicks a row of the open list, the first being the empty slot. */
    private void chooseRow(int row) {
        clickOn(modifier, 40f, LIST_TOP + row * ROW + ROW * 0.5f);
    }

    @Test
    void theToolbarAddsAModifierNode() {
        int before = graph.nodes.size();
        WindowRect window = RefineryScroll.window(game);

        player.click(window.x() + 744f + 40f, window.y() + 56f);

        assertAll(
            () -> assertEquals(before + 1, graph.nodes.size()),
            () -> assertEquals(RefineryNodeKind.MODIFIER, graph.nodes.get(graph.nodes.size() - 1).kind));
    }

    @Test
    void clickingTheSlotOpensItsList() {
        openList();

        assertEquals(modifier.id, game.refineryDropdownNodeId);
    }

    @Test
    void choosingAModFitsItAndTakesItFromTheHangar() {
        TestGames.give(hangar, "RMOD_SPEED", 1);
        openList();

        chooseRow(1);

        assertAll(
            () -> assertEquals("RMOD_SPEED", modifier.modItemId),
            () -> assertEquals(0, TestGames.count(hangar, "RMOD_SPEED")),
            () -> assertEquals(0, game.refineryDropdownNodeId));
    }

    @Test
    void theFirstRowTakesTheModBack() {
        modifier.modItemId = "RMOD_COST";
        openList();

        chooseRow(0);

        assertAll(
            () -> assertNull(modifier.modItemId),
            () -> assertEquals(1, TestGames.count(hangar, "RMOD_COST")));
    }

    @Test
    void aClickBelowTheListClosesItAndKeepsTheMod() {
        modifier.modItemId = "RMOD_COST";
        TestGames.give(hangar, "RMOD_SPEED", 1);
        openList();

        chooseRow(2);

        assertEquals("RMOD_COST", modifier.modItemId);
        assertEquals(0, game.refineryDropdownNodeId);
    }

    @Test
    void aModifierWiresToARefinerysModifierPort() {
        clickOn(modifier, RefineryOverlay.NODE_W, HALF_HEIGHT);
        clickOn(refinery, 0f, RefineryOverlay.modPortY(0f));

        assertAll(
            () -> assertTrue(graph.wires.stream().anyMatch(w -> w.fromNodeId == modifier.id && w.toNodeId == refinery.id)),
            () -> assertEquals(0, game.wiringFromNodeId));
    }

    @Test
    void aModifierDoesNotWireToTheInputPort() {
        clickOn(modifier, RefineryOverlay.NODE_W, HALF_HEIGHT);
        clickOn(refinery, 0f, HALF_HEIGHT);

        assertTrue(graph.wires.isEmpty());
    }

    @Test
    void aSecondModifierIsTurnedAwayWithAReason() {
        RefineryNode other = graph.addNode(RefineryNodeKind.MODIFIER, 60f, 380f);
        graph.addWire(modifier.id, refinery.id);

        clickOn(other, RefineryOverlay.NODE_W, HALF_HEIGHT);
        clickOn(refinery, 0f, RefineryOverlay.modPortY(0f));

        assertAll(
            () -> assertFalse(graph.wires.stream().anyMatch(w -> w.fromNodeId == other.id)),
            () -> assertTrue(game.statusMsg.contains("ONE REFINERY")));
    }

    @Test
    void otherNodesStillWireToTheInputPort() {
        clickOn(graph.findNode(1), RefineryOverlay.NODE_W, HALF_HEIGHT);
        clickOn(refinery, 0f, HALF_HEIGHT);

        assertTrue(graph.wires.stream().anyMatch(w -> w.fromNodeId == 1 && w.toNodeId == refinery.id));
    }

    @Test
    void deletingTheModifierReturnsItsMod() {
        modifier.modItemId = "RMOD_YIELD";

        clickOn(modifier, RefineryOverlay.NODE_W - 12f, 12f);

        assertAll(
            () -> assertNull(graph.findNode(modifier.id)),
            () -> assertEquals(1, TestGames.count(hangar, "RMOD_YIELD")));
    }

    @Test
    void theModifierStaysWhenItsModHasNowhereToGo() {
        modifier.modItemId = "RMOD_YIELD";
        AutomationKit.fill(hangar);
        AutomationKit.fill(game.ship.inventory);

        clickOn(modifier, RefineryOverlay.NODE_W - 12f, 12f);

        assertAll(
            () -> assertNotNull(graph.findNode(modifier.id)),
            () -> assertEquals("RMOD_YIELD", modifier.modItemId));
    }

    @Test
    void deletingAnEmptyModifierJustRemovesIt() {
        clickOn(modifier, RefineryOverlay.NODE_W - 12f, 12f);

        assertNull(graph.findNode(modifier.id));
    }
}
