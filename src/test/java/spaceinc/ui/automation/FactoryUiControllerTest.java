package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;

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

/** The factory window under the mouse. */
class FactoryUiControllerTest {
    /** The window of a 1440 by 900 game. */
    private static final float LEFT = 144f;
    private static final float TOP = 90f;
    private static final float WIDTH = 1152f;
    private static final float HEIGHT = 720f;

    private GameState game;
    private TestUi player;
    private FactoryGraph graph;
    private FactoryNode input;
    private FactoryNode assembler;
    private FactoryNode output;

    @BeforeEach
    void openFactory() {
        TestSandbox.empty();
        game = AutomationKit.game();
        player = new TestUi(game);
        game.openFactoryForStation(AutomationKit.market(game));
        graph = game.getFactoryFor(game.activeFactoryId);
        input = graph.findNode(1);
        assembler = graph.findNode(3);
        output = graph.findNode(4);
    }

    private void clickOn(FactoryNode node, float dx, float dy) {
        player.click(LEFT + node.x + dx, TOP + node.y + dy);
    }

    private boolean click(float x, float y) {
        return new FactoryUiController(game).handleMouseClick(x, y);
    }

    private void clickOutPort(FactoryNode node) {
        player.click(LEFT + node.x + FactoryOverlay.NODE_W, TOP + FactoryOverlay.rightPortY(node));
    }

    private void clickInPort(FactoryNode node, int port) {
        player.click(LEFT + node.x, TOP + FactoryOverlay.leftPortY(node, port));
    }

    /** Clicks a toolbar button, given how far its left edge is from the window's. */
    private void tool(float left) {
        player.click(LEFT + left + 40f, TOP + 56f);
    }

    private long count(FactoryNodeKind kind) {
        return graph.nodes.stream().filter(n -> n.kind == kind).count();
    }

    @Test
    void theCloseButtonClosesTheWindow() {
        game.factoryWiringFromNodeId = 1;
        game.factoryDropdownNodeId = 1;

        player.click(LEFT + WIDTH - 18f, TOP + 17f);

        assertAll(
            () -> assertFalse(game.factoryOpen),
            () -> assertEquals(0, game.factoryWiringFromNodeId),
            () -> assertEquals(0, game.factoryDropdownNodeId),
            () -> assertEquals("CLOSED FACTORY AUTOMATION", game.statusMsg));
    }

    @Test
    void aClosedFactoryTakesNoMouse() {
        game.factoryOpen = false;

        assertFalse(click(LEFT + input.x + 60f, TOP + input.y + 12f));
        assertEquals(0, game.draggingFactoryNodeId);
    }

    @Test
    void aWindowWithNoFactoryTakesNoMouse() {
        game.activeFactoryId = null;
        game.draggingFactoryNodeId = 1;

        player.ui.handleMouseMove(500f, 500f);

        assertFalse(click(700f, 450f));
        assertEquals(70f, input.x);
    }

    @Test
    void clicksOnTheFrameStayAndClicksOutsidePass() {
        game.factoryWiringFromNodeId = 1;

        assertTrue(click(LEFT + 600f, TOP + 15f));
        assertFalse(click(10f, 10f));
        assertEquals(0, game.factoryWiringFromNodeId);
    }

    @ParameterizedTest
    @CsvSource({"14, INPUT, 3", "272, OUTPUT, 2"})
    void theToolbarAddsNodes(float left, FactoryNodeKind kind, int expected) {
        tool(left);

        assertEquals(expected, count(kind));
    }

    @Test
    void aStationFactoryTakesTwoAssemblers() {
        tool(130f);
        tool(130f);

        assertEquals(2, count(FactoryNodeKind.ASSEMBLER));
        assertEquals("MAX ASSEMBLERS REACHED (2)", game.statusMsg);
    }

    private void openOrbitalFactory() {
        PlayerStructure ps = AutomationKit.structure(game, StructureType.ORBITAL_FACTORY, 30f);
        ps.proto = false;
        game.openFactoryForStructure(ps);
        graph = game.getFactoryFor(ps.id);
    }

    @Test
    void anOrbitalFactoryTakesSixAssemblers() {
        openOrbitalFactory();

        for (int i = 0; i < 8; i++) tool(130f);

        assertEquals(6, count(FactoryNodeKind.ASSEMBLER));
        assertEquals("MAX ASSEMBLERS REACHED (6)", game.statusMsg);
    }

    @Test
    void theRunButtonPausesAndRestarts() {
        tool(394f);
        assertFalse(graph.running);

        tool(394f);
        assertTrue(graph.running);
    }

    @Test
    void clearWiresRemovesEveryWire() {
        tool(498f);

        assertTrue(graph.wires.isEmpty());
        assertEquals("CLEARED ALL FACTORY WIRES", game.statusMsg);
    }

    private List<Float> columnOf(FactoryNodeKind kind) {
        return graph.nodes.stream().filter(n -> n.kind == kind).map(n -> n.x).distinct().toList();
    }

    @Test
    void tidyUpStacksEachKindInItsColumn() {
        graph.nodes.forEach(n -> n.x = n.y = 300f);
        tool(130f);

        tool(640f);

        assertEquals(List.of(70f), columnOf(FactoryNodeKind.INPUT));
        assertEquals(List.of(360f), columnOf(FactoryNodeKind.ASSEMBLER));
        assertEquals(List.of(680f), columnOf(FactoryNodeKind.OUTPUT));
        assertEquals(5, graph.nodes.stream().map(n -> List.of(n.x, n.y)).distinct().count());
    }

    @Test
    void tidyUpKeepsEveryNodeInsideTheWindow() {
        openOrbitalFactory();
        for (int i = 0; i < 5; i++) tool(130f);

        tool(640f);

        assertTrue(graph.nodes.stream().allMatch(n -> n.y + FactoryOverlay.nodeHeight(n.kind) <= HEIGHT));
    }

    @Test
    void theGapsInTheToolbarDoNothing() {
        assertTrue(click(LEFT + 900f, TOP + 56f));

        assertEquals(4, graph.nodes.size());
        assertTrue(graph.running);
    }

    @Test
    void portsAreClickedInTurnToLayAWire() {
        graph.wires.clear();

        clickOutPort(input);
        assertEquals(input.id, game.factoryWiringFromNodeId);
        clickInPort(assembler, 4);

        assertEquals(0, game.factoryWiringFromNodeId);
        assertEquals(1, graph.wires.size());
        assertEquals(4, graph.wires.get(0).toPort);
    }

    @Test
    void anAssemblerIsWiredToAnOutput() {
        graph.wires.clear();

        clickOutPort(assembler);
        clickInPort(output, 0);

        assertEquals(assembler.id, graph.wires.get(0).fromNodeId);
        assertEquals(output.id, graph.wires.get(0).toNodeId);
    }

    @Test
    void anInputPortWithoutAWireInHandDoesNothing() {
        clickInPort(output, 0);

        assertEquals(0, game.draggingFactoryNodeId);
        assertEquals(3, graph.wires.size());
    }

    @Test
    void clickingTheBackgroundAbandonsAWire() {
        game.factoryWiringFromNodeId = 1;

        player.click(LEFT + 1000f, TOP + 600f);

        assertEquals(0, game.factoryWiringFromNodeId);
    }

    @Test
    void theCrossRemovesANode() {
        clickOn(assembler, FactoryOverlay.NODE_W - 14f, 12f);

        assertNull(graph.findNode(3));
        assertTrue(graph.wires.isEmpty());
    }

    private void dragNode(FactoryNode node, float byX, float byY) {
        float x = LEFT + node.x + 60f, y = TOP + node.y + 12f;
        player.drag(x, y, x + byX, y + byY);
    }

    @Test
    void aNodeIsDraggedByItsBody() {
        dragNode(assembler, 100f, 60f);

        assertEquals(460f, assembler.x, 0.01f);
        assertEquals(200f, assembler.y, 0.01f);
        assertEquals(0, game.draggingFactoryNodeId);
    }

    @Test
    void anOutputIsDraggedFromWhereItsRightPortWouldBe() {
        clickOn(output, FactoryOverlay.NODE_W - 4f, 49f);
        player.press(LEFT + output.x + FactoryOverlay.NODE_W - 4f, TOP + output.y + 49f);

        assertEquals(output.id, game.draggingFactoryNodeId);
    }

    @ParameterizedTest
    @CsvSource({"1", "3", "4"})
    void nodesStayInsideTheWindow(int id) {
        FactoryNode node = graph.findNode(id);

        dragNode(node, -5000f, -5000f);
        assertEquals(16f, node.x);
        assertEquals(82f, node.y);
        dragNode(node, 5000f, 5000f);

        assertEquals(WIDTH - FactoryOverlay.NODE_W - 16f, node.x, 0.01f);
        assertEquals(HEIGHT - FactoryOverlay.nodeHeight(node.kind) - 36f, node.y, 0.01f);
    }

    @Test
    void aNodeRemovedMidDragIsLetBe() {
        player.press(LEFT + assembler.x + 60f, TOP + assembler.y + 12f);
        graph.removeNode(assembler.id);

        player.ui.handleMouseMove(800f, 500f);

        assertEquals(360f, assembler.x);
    }

    /** Opens the list of an input node, with iron and titanium in the hangar. */
    private void openMaterialList() {
        ShipInventory hangar = game.activeFactoryHangar;
        TestGames.give(hangar, "EL_FE", 1);
        TestGames.give(hangar, "EL_TI", 1);
        clickOn(input, 60f, 56f);
        assertEquals(input.id, game.factoryDropdownNodeId);
    }

    private void clickMaterialRow(int row) {
        clickOn(input, 60f, 72f + row * 24f + 12f);
    }

    @ParameterizedTest
    @CsvSource({"1, EL_FE", "2, EL_TI"})
    void aMaterialIsChosenFromTheList(int row, String itemId) {
        openMaterialList();

        clickMaterialRow(row);

        assertEquals(itemId, input.filterItemId);
        assertEquals(0, game.factoryDropdownNodeId);
        assertTrue(game.statusMsg.startsWith("INPUT #1 MATERIAL: "));
    }

    @Test
    void theFirstRowOfTheListAllowsAnyMaterial() {
        input.filterItemId = "EL_TI";
        openMaterialList();

        clickMaterialRow(0);

        assertNull(input.filterItemId);
    }

    @Test
    void theListClosesWhenClickedBeside() {
        openMaterialList();

        player.click(LEFT + 1000f, TOP + 600f);

        assertEquals(0, game.factoryDropdownNodeId);
        assertNull(input.filterItemId);
    }

    @Test
    void withoutAChosenHangarTheStationsIsListed() {
        TestGames.give(game.activeFactoryHangar, "EL_FE", 1);
        game.activeFactoryHangar = null;
        clickOn(input, 60f, 56f);

        clickMaterialRow(1);

        assertEquals("EL_FE", input.filterItemId);
    }

    /** Opens the blueprint list of the assembler, with one blueprint aboard the ship. */
    private void openBlueprintList() {
        TestGames.give(AutomationKit.roomy(game.ship.inventory), "BP_HULL_PLATE", 1);
        clickOn(assembler, 60f, 40f);
        assertEquals(assembler.id, game.factoryDropdownNodeId);
    }

    private void clickBlueprintRow(int row) {
        clickOn(assembler, 60f, 54f + row * 24f + 12f);
    }

    @Test
    void aBlueprintIsChosenFromTheList() {
        openBlueprintList();

        clickBlueprintRow(1);

        assertEquals("BP_HULL_PLATE", assembler.blueprintId);
        assertEquals("ASSEMBLER #3: BP: HULL PLATE", game.statusMsg);
    }

    @Test
    void theFirstRowClearsTheBlueprintAndStopsTheJob() {
        assembler.blueprintId = "BP_HULL_PLATE";
        assembler.activeJob = true;
        assembler.progress = 0.7f;
        openBlueprintList();

        clickBlueprintRow(0);

        assertNull(assembler.blueprintId);
        assertFalse(assembler.activeJob);
        assertEquals(0f, assembler.progress);
    }

    @Test
    void theBlueprintListClosesWhenClickedBeside() {
        openBlueprintList();

        player.click(LEFT + 1000f, TOP + 600f);

        assertEquals(0, game.factoryDropdownNodeId);
        assertNull(assembler.blueprintId);
    }

    @ParameterizedTest
    @CsvSource({"4", "99"})
    void aListLeftOpenForNoListingNodeIsDropped(int nodeId) {
        game.factoryDropdownNodeId = nodeId;

        tool(394f);

        assertEquals(0, game.factoryDropdownNodeId);
        assertFalse(graph.running);
    }
}
