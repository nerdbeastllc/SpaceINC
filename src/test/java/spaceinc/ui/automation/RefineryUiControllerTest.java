package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT;

/** The refinery window under the mouse. */
class RefineryUiControllerTest {
    private static final float HALF_HEIGHT = RefineryOverlay.NODE_H * 0.5f;

    private GameState game;
    private TestUi player;
    private RefineryGraph graph;
    private RefineryNode input;
    private RefineryNode refinery;

    @BeforeEach
    void openRefinery() {
        TestSandbox.empty();
        game = AutomationKit.game();
        player = new TestUi(game);
        game.activeStation = AutomationKit.market(game);
        game.refineryOpen = true;
        graph = game.getRefineryFor(game.activeStation);
        input = graph.findNode(1);
        refinery = graph.findNode(2);
    }

    /** The screen position of a point on a node. */
    private HudOverlay.Pos on(RefineryNode node, float dx, float dy) {
        HudOverlay.Pos origin = RefineryScroll.origin(game);
        return new HudOverlay.Pos(origin.x + node.x + dx, origin.y + node.y + dy);
    }

    private void clickOn(RefineryNode node, float dx, float dy) {
        HudOverlay.Pos at = on(node, dx, dy);
        player.click(at.x, at.y);
    }

    private void dragNode(RefineryNode node, float byX, float byY) {
        HudOverlay.Pos at = on(node, 60f, 12f);
        player.drag(at.x, at.y, at.x + byX, at.y + byY);
    }

    /** Clicks a toolbar button, given how far its left edge is from the window's. */
    private void tool(float left) {
        WindowRect window = RefineryScroll.window(game);
        player.click(window.x() + left + 40f, window.y() + 56f);
    }

    private void wire(RefineryNode from, RefineryNode to) {
        clickOn(from, RefineryOverlay.NODE_W, HALF_HEIGHT);
        clickOn(to, 0f, HALF_HEIGHT);
    }

    private boolean click(float x, float y) {
        return new RefineryUiController(game).handleMouseClick(x, y);
    }

    @Test
    void theCloseButtonClosesTheWindow() {
        WindowRect window = RefineryScroll.window(game);
        game.wiringFromNodeId = 1;
        game.refineryDropdownNodeId = 1;

        player.click(window.x() + window.width() - 18f, window.y() + 17f);

        assertAll(
            () -> assertFalse(game.refineryOpen),
            () -> assertEquals(0, game.wiringFromNodeId),
            () -> assertEquals(0, game.refineryDropdownNodeId),
            () -> assertEquals("CLOSED REFINERY AUTOMATION", game.statusMsg));
    }

    @Test
    void aClosedRefineryTakesNoMouse() {
        game.refineryOpen = false;
        HudOverlay.Pos at = on(input, 60f, 12f);

        assertFalse(click(at.x, at.y));
        assertEquals(0, game.draggingRefineryNodeId);
    }

    @Test
    void aRefineryWithoutAStationTakesNoMouse() {
        game.activeStation = null;

        assertFalse(click(700f, 450f));
        player.ui.handleMouseMove(100f, 100f);
        assertFalse(new RefineryUiController(game)
            .scroll(new HudOverlay.Pos(700f, 450f), new RefineryScroll.Wheel(0, -1)));
    }

    @Test
    void clicksOnTheFrameStayAndClicksOutsidePass() {
        WindowRect window = RefineryScroll.window(game);
        game.wiringFromNodeId = 1;

        assertTrue(click(window.x() + 600f, window.y() + 15f));
        assertFalse(click(10f, 10f));
        assertEquals(0, game.wiringFromNodeId);
    }

    @ParameterizedTest
    @CsvSource({"14, INPUT", "130, REFINERY", "264, OUTPUT"})
    void theToolbarAddsNodes(float left, RefineryNodeKind kind) {
        tool(left);

        RefineryNode added = graph.nodes.get(graph.nodes.size() - 1);
        assertEquals(4, graph.nodes.size());
        assertEquals(kind, added.kind);
        assertEquals("ADDED " + kind.label + " NODE", game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({"14", "130", "264"})
    void aNewNodeAppearsInTheScrolledView(float left) {
        game.refineryView.scrollX = 1500f;
        game.refineryView.scrollY = 900f;

        tool(left);

        HudOverlay.Pos at = on(graph.nodes.get(3), 0f, 0f);
        WindowRect area = RefineryScroll.area(game);
        assertTrue(area.contains(at.x, at.y));
        assertTrue(area.contains(at.x + RefineryOverlay.NODE_W, at.y + RefineryOverlay.NODE_H));
    }

    @Test
    void aNewNodeStaysWithinTheLargestLayout() {
        game.refineryView.scrollX = RefineryScroll.LAYOUT_WIDTH - RefineryOverlay.NODE_W - RefineryLayout.MIN_X;

        tool(264f);

        assertTrue(graph.nodes.get(3).x <= RefineryScroll.LAYOUT_WIDTH - RefineryOverlay.NODE_W);
    }

    @Test
    void theRunButtonPausesAndRestarts() {
        tool(386f);
        assertFalse(graph.running);
        assertEquals("REFINERY PAUSED", game.statusMsg);

        tool(386f);
        assertTrue(graph.running);
        assertEquals("REFINERY STARTED", game.statusMsg);
    }

    @Test
    void clearWiresRemovesEveryWire() {
        graph.addWire(1, 2);
        graph.addWire(2, 3);

        tool(490f);

        assertTrue(graph.wires.isEmpty());
        assertEquals(3, graph.nodes.size());
    }

    @Test
    void tidyUpArrangesTheNodesAndReturnsToTheCorner() {
        input.x = 900f;
        game.refineryView.scrollX = 300f;

        tool(632f);

        assertEquals(0f, game.refineryView.scrollX);
        assertTrue(input.x < refinery.x);
        assertEquals("TIDIED REFINERY LAYOUT", game.statusMsg);
    }

    @Test
    void theGapsInTheToolbarDoNothing() {
        WindowRect window = RefineryScroll.window(game);

        assertTrue(click(window.x() + 900f, window.y() + 56f));

        assertEquals(3, graph.nodes.size());
        assertTrue(graph.running);
    }

    @Test
    void portsAreClickedInTurnToLayAWire() {
        wire(input, refinery);

        assertEquals(1, graph.wires.size());
        assertEquals(0, game.wiringFromNodeId);
        assertEquals("WIRED NODE #1 -> #2", game.statusMsg);
    }

    @Test
    void anOutputPortStartsAWire() {
        clickOn(input, RefineryOverlay.NODE_W, HALF_HEIGHT);

        assertEquals(input.id, game.wiringFromNodeId);
        assertEquals("SELECT TARGET INPUT PORT TO WIRE", game.statusMsg);
    }

    @Test
    void aRefusedWireEndsTheAttempt() {
        wire(refinery, refinery);

        assertTrue(graph.wires.isEmpty());
        assertEquals(0, game.wiringFromNodeId);
    }

    @Test
    void clickingTheBackgroundAbandonsAWire() {
        game.wiringFromNodeId = 1;

        player.click(700f, 700f);

        assertEquals(0, game.wiringFromNodeId);
    }

    @Test
    void anInputPortWithoutAWireInHandOnlyGrabsTheNode() {
        clickOn(refinery, 4f, HALF_HEIGHT);

        assertTrue(graph.wires.isEmpty());
        assertEquals(0, game.wiringFromNodeId);
    }

    @Test
    void theCrossRemovesANode() {
        graph.addWire(1, 2);

        clickOn(refinery, RefineryOverlay.NODE_W - 12f, 12f);

        assertEquals(List.of(1, 3), graph.nodes.stream().map(n -> n.id).toList());
        assertTrue(graph.wires.isEmpty());
        assertEquals("REMOVED REFINERY NODE #2", game.statusMsg);
    }

    @Test
    void theTopmostOfTwoNodesTakesTheClick() {
        refinery.x = input.x;
        refinery.y = input.y;
        HudOverlay.Pos at = on(input, 60f, 12f);

        player.press(at.x, at.y);

        assertEquals(refinery.id, game.draggingRefineryNodeId);
    }

    @Test
    void aNodeIsDraggedByItsBody() {
        dragNode(refinery, 100f, 60f);

        assertEquals(460f, refinery.x, 0.01f);
        assertEquals(210f, refinery.y, 0.01f);
        assertEquals(0, game.draggingRefineryNodeId);
    }

    @ParameterizedTest
    @CsvSource({"-9000, -9000, 16, 80", "90000, 90000, 3780, 2896"})
    void aNodeCannotLeaveTheLayout(float byX, float byY, float x, float y) {
        dragNode(refinery, byX, byY);

        assertEquals(x, refinery.x, 0.01f);
        assertEquals(y, refinery.y, 0.01f);
    }

    @Test
    void aNodeRemovedMidDragIsLetBe() {
        HudOverlay.Pos at = on(refinery, 60f, 12f);
        player.press(at.x, at.y);
        graph.removeNode(refinery.id);

        player.ui.handleMouseMove(at.x + 50f, at.y);

        assertEquals(360f, refinery.x);
    }

    @Test
    void theWheelCarriesAHeldNodeWithTheLayout() {
        HudOverlay.Pos at = on(refinery, 60f, 12f);
        player.press(at.x, at.y);

        player.ui.handleSidewaysScroll(-2, at.x, at.y);

        assertEquals(456f, refinery.x, 0.01f);
        assertEquals(96f, game.refineryView.scrollX);
    }

    @ParameterizedTest
    @CsvSource({"0", "" + GLFW_KEY_LEFT_SHIFT, "" + GLFW_KEY_RIGHT_SHIFT})
    void shiftTurnsTheWheelSideways(int held) {
        player.held.add(held);

        player.ui.handleScroll(-1, 700f, 450f);

        boolean sideways = held != 0;
        assertEquals(sideways ? 48f : 0f, game.refineryView.scrollX);
        assertEquals(sideways ? 0f : 48f, game.refineryView.scrollY);
    }

    @Test
    void theWheelScrollsTheWindowAndNotTheCamera() {
        float zoom = game.camera.getZoom();

        player.ui.handleScroll(-1, 700f, 450f);

        assertEquals(48f, game.refineryView.scrollY);
        assertEquals(zoom, game.camera.getZoom());
    }

    @Test
    void outsideTheWindowTheWheelZoomsTheCamera() {
        float zoom = game.camera.getZoom();

        player.ui.handleScroll(-1, 20f, 450f);

        assertEquals(0f, game.refineryView.scrollY);
        assertTrue(game.camera.getZoom() != zoom);
    }

    @Test
    void thePauseMenuKeepsTheWheel() {
        game.pauseMenuOpen = true;

        player.ui.handleScroll(-1, 700f, 450f);
        player.ui.handleSidewaysScroll(-1, 700f, 450f);

        assertEquals(0f, game.refineryView.scrollX);
        assertEquals(0f, game.refineryView.scrollY);
    }

    @Test
    void theBackgroundDragsTheLayout() {
        player.press(900f, 700f);
        player.ui.handleMouseMove(700f, 660f);
        player.release(700f, 660f);
        player.ui.handleMouseMove(600f, 600f);

        assertEquals(200f, game.refineryView.scrollX);
        assertEquals(40f, game.refineryView.scrollY);
        assertEquals(RefineryView.Drag.NONE, game.refineryView.drag);
    }

    @Test
    void aScrollBarIsDraggedThroughTheWindow() {
        WindowRect track = RefineryScroll.acrossBar(game, graph).track();

        player.drag(track.x() + 5f, track.y() + 4f, track.x() + 3000f, track.y() + 4f);

        assertEquals(634f, game.refineryView.scrollX, 0.01f);
    }

    @Test
    void nodesScrolledOutOfSightCannotBeClicked() {
        input.x = 20f;
        input.y = 90f;
        game.refineryView.scrollY = 80f;

        clickOn(input, RefineryOverlay.NODE_W - 12f, 12f);
        clickOn(input, 150f, 20f);

        assertEquals(3, graph.nodes.size());
        assertEquals(0, game.draggingRefineryNodeId);
    }

    /** Opens the ore list of the input node, with two kinds of ore in the hangar. */
    private void openOreList() {
        ShipInventory hangar = game.getHangarFor(game.activeStation);
        TestGames.give(hangar, "ORE_HEMATITE", 1);
        TestGames.give(hangar, "ORE_QUARTZ", 1);
        clickOn(input, 60f, 66f);
        assertEquals(input.id, game.refineryDropdownNodeId);
    }

    private void clickListRow(int row) {
        clickOn(input, 60f, 80f + row * 24f + 12f);
    }

    @ParameterizedTest
    @CsvSource({"1, HEMATITE", "2, QUARTZ"})
    void anOreIsChosenFromTheList(int row, String ore) {
        openOreList();

        clickListRow(row);

        assertEquals(MineralRegistry.requireOre(ore), input.filterOre);
        assertEquals(0, game.refineryDropdownNodeId);
        assertTrue(game.statusMsg.startsWith("INPUT #1 MATERIAL: "));
    }

    @Test
    void theFirstRowOfTheListAllowsAnyOre() {
        input.filterOre = MineralRegistry.requireOre("QUARTZ");
        openOreList();

        clickListRow(0);

        assertNull(input.filterOre);
    }

    @Test
    void theListClosesWhenClickedBeside() {
        openOreList();

        player.click(1000f, 700f);

        assertEquals(0, game.refineryDropdownNodeId);
        assertNull(input.filterOre);
    }

    @Test
    void aSecondClickOnTheMaterialBoxClosesTheList() {
        openOreList();

        clickOn(input, 60f, 66f);

        assertEquals(0, game.refineryDropdownNodeId);
    }

    @Test
    void scrollingClosesTheList() {
        openOreList();

        player.ui.handleScroll(-1, 700f, 450f);

        assertEquals(0, game.refineryDropdownNodeId);
    }

    @ParameterizedTest
    @CsvSource({"2", "99"})
    void aListLeftOpenForNoInputIsDropped(int nodeId) {
        game.refineryDropdownNodeId = nodeId;

        tool(386f);

        assertEquals(0, game.refineryDropdownNodeId);
        assertFalse(graph.running);
    }
}
