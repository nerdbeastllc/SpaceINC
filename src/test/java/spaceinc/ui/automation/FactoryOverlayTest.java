package spaceinc.ui.automation;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.BlueprintSpec;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The factory window as drawn: its nodes, ports, wires and lists. */
@GraphicsTest
class FactoryOverlayTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;
    private FactoryGraph graph;
    private ShipInventory hangar;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void openFactory() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        StarSystem.MarketStation yard = ScreenScenes.dockAt(game, ScreenScenes.factoryStation(game));
        game.openFactoryForStation(yard);
        graph = game.getFactoryFor(yard.id);
        hangar = game.activeFactoryHangar;
    }

    private FactoryNode node(FactoryNodeKind kind) {
        return graph.nodes.stream().filter(n -> n.kind == kind).findFirst().orElseThrow();
    }

    private static BlueprintSpec blueprint() {
        return ItemCatalog.get().blueprints.values().iterator().next();
    }

    @Test
    void theFrameNamesTheFactoryAndCountsItsAssemblers() {
        hud.show(game);

        assertTrue(hud.says(game.activeStation.name + " // FACTORY AUTOMATION"));
        assertTrue(hud.says("ASSEMBLERS: 1 / 2"));
    }

    @Test
    void aFactoryWithNoTitleIsJustCalledFactory() {
        game.activeFactoryTitle = null;

        assertTrue(hud.show(game).says("FACTORY // FACTORY AUTOMATION"));
    }

    @ParameterizedTest
    @CsvSource({ "+ INPUT, INPUT", "+ ASSEMBLER, ASSEMBLER", "+ OUTPUT, OUTPUT" })
    void theAddButtonsAreWhereTheyAreDrawn(String label, FactoryNodeKind kind) {
        int before = graph.nodes.size();

        hud.click(ui, label);

        assertEquals(before + 1, graph.nodes.size());
        assertEquals(kind, graph.nodes.get(before).kind);
    }

    @Test
    void theOtherToolButtonsAreWhereTheyAreDrawn() {
        hud.click(ui, "PAUSE");
        assertFalse(graph.running);
        hud.click(ui, "START");
        assertTrue(graph.running);
        hud.click(ui, "CLEAR WIRES");
        assertTrue(graph.wires.isEmpty());
        hud.click(ui, "TIDY UP");

        assertEquals("TIDIED FACTORY NODES", game.statusMsg);
    }

    @Test
    void anAssemblerWithoutABlueprintAsksForOne() {
        hud.show(game);

        assertTrue(hud.says("SELECT BLUEPRINT"));
        assertTrue(hud.says("NO BLUEPRINT"));
        assertTrue(hud.says("-> HANGAR"));
    }

    @Test
    void anAssemblerListsWhatItsBlueprintNeedsAndMakes() {
        BlueprintSpec bp = blueprint();
        node(FactoryNodeKind.ASSEMBLER).blueprintId = bp.blueprintItem().id;

        hud.show(game);

        assertTrue(hud.says(bp.blueprintItem().name));
        assertTrue(hud.says("OUT: " + bp.outputCount() + "X " + bp.outputItem().shortCode));
        for (BlueprintSpec.Ingredient part : bp.inputs()) {
            assertTrue(hud.says(part.count() + "X " + part.item().shortCode + " (" + part.item().name + ")"),
                part.item().name);
        }
    }

    @ParameterizedTest
    @CsvSource({ "0.0", "0.5", "1.0" })
    void theProgressBarFillsAsTheAssemblerWorks(float progress) {
        node(FactoryNodeKind.ASSEMBLER).progress = progress;

        hud.show(game);

        assertTrue(hud.fills.stream().anyMatch(f -> f.color() == HudOverlay.GOLD && f.area().height() == 12f
            && f.area().width() == (FactoryOverlay.NODE_W - 24f) * progress));
    }

    @Test
    void theInputListOpensWhereItIsDrawnAndChoosesAMaterial() {
        TestGames.give(hangar, "EL_H", 5);

        hud.click(ui, "ANY MAT");
        hud.click(ui, "HYDROGEN");

        assertTrue(graph.nodes.stream().anyMatch(n -> "EL_H".equals(n.filterItemId)));
        assertTrue(hud.show(game).says("HYDROGEN"));
    }

    @Test
    void theBlueprintListOpensWhereItIsDrawnAndSetsAndClearsTheBlueprint() {
        ShipInventory.ItemSpec spec = blueprint().blueprintItem();
        TestGames.give(hangar, spec.id, 1);
        FactoryNode assembler = node(FactoryNodeKind.ASSEMBLER);

        hud.click(ui, "SELECT BLUEPRINT");
        hud.click(ui, spec.name);
        assertEquals(spec.id, assembler.blueprintId);

        hud.click(ui, spec.name);
        hud.click(ui, "CLEAR BLUEPRINT");

        assertNull(assembler.blueprintId);
    }

    @Test
    void aStructuresFactoryListsMaterialsFromItsOwnStore() {
        PlayerStructure structure = ScreenScenes.structure(game, StructureType.ORBITAL_FACTORY, true);
        TestGames.give(structure.inventory, "EL_O", 1);
        game.activeStation = null;
        game.openFactoryForStructure(structure);
        game.factoryDropdownNodeId = game.getFactoryFor(structure.id).nodes.get(0).id;

        assertEquals(2, rowsReading("OXYGEN"), "once on the gauges and once in the list");
    }

    @Test
    void withNoStoreNotedTheListComesFromTheStationsHangar() {
        TestGames.give(hangar, "EL_O", 1);
        game.activeFactoryHangar = null;
        game.factoryDropdownNodeId = node(FactoryNodeKind.INPUT).id;

        hud.show(game);

        assertEquals(2, hud.texts().stream().filter(t -> t.equals("OXYGEN")).count(),
            "once on the gauges and once in the list");
    }

    private long rowsReading(String text) {
        return hud.show(game).texts().stream().filter(t -> t.equals(text)).count();
    }

    @ParameterizedTest
    @CsvSource({ "99", "4", "0" })
    void outputsAndMissingNodesHaveNoList(int nodeId) {
        game.factoryDropdownNodeId = nodeId;

        assertEquals(2, rowsReading("ANY MAT"), "just the two input nodes");
        assertEquals(0, rowsReading("CLEAR BLUEPRINT"));
    }

    private HudOverlay.Pos screen(float x, float y) {
        return new HudOverlay.Pos(game.winWidth * 0.1f + x, game.winHeight * 0.1f + y);
    }

    @Test
    void aWireEndsAtThePortItGoesTo() {
        FactoryNode assembler = node(FactoryNodeKind.ASSEMBLER);
        FactoryNode input = node(FactoryNodeKind.INPUT);
        graph.wires.clear();
        BufferedImage apart = hud.picture(game);
        graph.addWire(input.id, assembler.id, 6);

        BufferedImage joined = hud.picture(game);

        HudOverlay.Pos port = screen(assembler.x, FactoryOverlay.leftPortY(assembler, 6));
        WindowRect besidePort = new WindowRect(port.x - 30f, port.y - 4f, 20f, 8f);
        assertTrue(ScreenPixels.changed(apart, joined, besidePort) >= 40);
    }

    @Test
    void aWireToANodeThatIsGoneIsNotDrawn() {
        BufferedImage plain = hud.picture(game);
        graph.wires.add(new FactoryGraph.Wire(1, 99, 0));
        graph.wires.add(new FactoryGraph.Wire(99, 3, 0));
        game.factoryWiringFromNodeId = 99;

        BufferedImage after = hud.picture(game);

        assertEquals(0, ScreenPixels.changed(plain, after, new WindowRect(144f, 90f, 1152f, 720f)));
    }

    @Test
    void aWireBeingLaidFollowsTheMouseFromAWhitePort() {
        FactoryNode input = node(FactoryNodeKind.INPUT);
        game.factoryWiringFromNodeId = input.id;
        HudOverlay.Pos port = screen(input.x + FactoryOverlay.NODE_W, FactoryOverlay.rightPortY(input));
        game.dragMouseX = port.x + 100f;
        game.dragMouseY = port.y + 300f;

        BufferedImage picture = hud.picture(game);

        ScreenPixels.assertColor(0xF2FAFF, ScreenPixels.at(picture, port.x - 4f, port.y - 4f));
        ScreenPixels.assertColor(0x61E6FF, ScreenPixels.at(picture, port.x + 90f, game.dragMouseY));
    }

    @Test
    void anAssemblerShowsSevenPortsOnItsLeft() {
        FactoryNode assembler = node(FactoryNodeKind.ASSEMBLER);
        float left = screen(assembler.x, 0f).x - FactoryOverlay.PORT_R;

        hud.show(game);

        assertEquals(7, hud.fills.stream().filter(f -> f.area().x() == left && f.area().width() == 14f).count());
    }

    @Test
    void theCloseCrossClosesTheFactory() {
        // The window's own cross is above the crosses of its nodes.
        ScreenHud.Label cross = hud.show(game).labels.stream().filter(l -> l.text().equals("X"))
            .min(Comparator.comparingDouble(ScreenHud.Label::y)).orElseThrow();

        ui.click(cross.middleX(), cross.middleY());

        assertFalse(game.factoryOpen);
        assertFalse(hud.show(game).says("// FACTORY AUTOMATION"));
    }

    @Test
    void aFactoryThatWasNeverChosenIsNotDrawn() {
        game.activeFactoryId = null;

        assertFalse(hud.show(game).says("FACTORY AUTOMATION"));
    }
}
