package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.items.ElementRarity;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;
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
import spaceinc.config.ItemCatalog;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The refinery window as drawn: its nodes, wires, scroll bars and ore list. */
@GraphicsTest
class RefineryOverlayTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;
    private RefineryGraph graph;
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
    void openRefinery() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        ScreenScenes.dockAt(game, ScreenScenes.station(game));
        game.refineryOpen = true;
        graph = game.getRefineryFor(game.activeStation);
        hangar = game.getHangarFor(game.activeStation);
    }

    private RefineryNode node(RefineryNodeKind kind) {
        return graph.nodes.stream().filter(n -> n.kind == kind).findFirst().orElseThrow();
    }

    /** Where a node's top left corner is on screen. */
    private HudOverlay.Pos corner(RefineryNode n) {
        HudOverlay.Pos origin = RefineryScroll.origin(game);
        return new HudOverlay.Pos(origin.x + n.x, origin.y + n.y);
    }

    private static MineralRegistry.OreType ore(int index) {
        return List.copyOf(MineralRegistry.ores()).get(index);
    }

    private void stock(int index, int count) {
        TestGames.give(hangar, ore(index).item.id, count);
    }

    @Test
    void theFrameNamesTheStationItsRefineriesAndTheFee() {
        hud.show(game);

        assertTrue(hud.says(game.activeStation.name + " // REFINERY AUTOMATION"));
        assertTrue(hud.says("REFINERIES: 1 / 3"));
        assertTrue(hud.says("UP TO 3 REFINERIES HERE"));
        assertTrue(hud.says("COST: " + ItemCatalog.get().economy.refining().feePerOre() + " CR / CYCLE"));
    }

    @ParameterizedTest
    @CsvSource({ "+ INPUT, INPUT", "+ REFINERY, REFINERY", "+ OUTPUT, OUTPUT" })
    void theAddButtonsAreWhereTheyAreDrawn(String label, RefineryNodeKind kind) {
        int before = graph.nodes.size();

        hud.click(ui, label);

        assertEquals(before + 1, graph.nodes.size());
        assertEquals(kind, graph.nodes.get(before).kind);
        assertTrue(hud.show(game).says(kind.label + " #" + graph.nodes.get(before).id));
    }

    @Test
    void theRunButtonNamesWhatItWillDo() {
        hud.click(ui, "PAUSE");
        assertFalse(graph.running);

        hud.click(ui, "START");

        assertTrue(graph.running);
        assertTrue(hud.show(game).texts().contains("PAUSE"));
    }

    @Test
    void theClearAndTidyButtonsAreWhereTheyAreDrawn() {
        graph.addWire(node(RefineryNodeKind.INPUT).id, node(RefineryNodeKind.REFINERY).id);
        node(RefineryNodeKind.INPUT).x = 900f;

        hud.click(ui, "CLEAR WIRES");
        assertTrue(graph.wires.isEmpty());
        hud.click(ui, "TIDY UP");

        assertEquals("TIDIED REFINERY LAYOUT", game.statusMsg);
    }

    @Test
    void theCloseCrossIsWhereItIsDrawn() {
        // The window's own cross is above the crosses of its nodes.
        ScreenHud.Label cross = hud.show(game).labels.stream().filter(l -> l.text().equals("X"))
            .min(Comparator.comparingDouble(ScreenHud.Label::y)).orElseThrow();

        ui.click(cross.middleX(), cross.middleY());

        assertFalse(game.refineryOpen);
        assertFalse(hud.show(game).says("// REFINERY AUTOMATION"));
    }

    @Test
    void anInputNodeShowsHowMuchOreTheStationHolds() {
        stock(0, 3);
        stock(1, 4);

        assertTrue(hud.show(game).says("STATION QTY: 7"));
        node(RefineryNodeKind.INPUT).filterOre = ore(1);
        hud.show(game);

        assertTrue(hud.says("STATION QTY: 4"));
        assertTrue(hud.says(ore(1).displayName));
        assertFalse(hud.says("ANY ORE"));
    }

    @Test
    void theOreListOpensWhereItIsDrawnAndChoosesTheFilter() {
        stock(0, 1);
        stock(1, 1);

        hud.click(ui, "ANY ORE");
        hud.show(game);
        assertTrue(hud.texts().contains(ore(0).displayName));
        hud.click(ui, ore(1).displayName);

        assertEquals(ore(1), node(RefineryNodeKind.INPUT).filterOre);
        assertEquals(0, game.refineryDropdownNodeId);
    }

    private HudOverlay.Rgba colorOfLast(String text) {
        return hud.labels.stream().filter(l -> l.text().equals(text)).reduce((a, b) -> b).orElseThrow().color();
    }

    @Test
    void theOreListHighlightsTheChosenOre() {
        stock(0, 1);
        stock(1, 1);
        RefineryNode input = node(RefineryNodeKind.INPUT);
        game.refineryDropdownNodeId = input.id;

        hud.show(game);
        assertEquals(HudOverlay.GOLD, colorOfLast("ANY ORE"));
        input.filterOre = ore(1);
        hud.show(game);

        assertEquals(HudOverlay.GOLD, colorOfLast(ore(1).displayName));
        assertEquals(HudOverlay.WHITE, colorOfLast("ANY ORE"));
    }

    @ParameterizedTest
    @CsvSource({ "2", "99" })
    void onlyAnInputNodeHasAnOreList(int nodeId) {
        stock(0, 1);
        game.refineryDropdownNodeId = nodeId;

        hud.show(game);

        assertEquals(1, hud.texts().stream().filter(t -> t.equals("ANY ORE")).count());
    }

    @ParameterizedTest
    @CsvSource({ "1000000, ORE: IDLE", "0, CANNOT PAY FEE" })
    void anIdleRefinerySaysWhetherItCanPay(int credits, String status) {
        game.credits = credits;

        assertTrue(hud.show(game).says(status));
    }

    @Test
    void aWorkingRefineryNamesItsOreAndShowsProgress() {
        RefineryNode refinery = node(RefineryNodeKind.REFINERY);
        refinery.processingOre = ore(2);
        refinery.progress = 0.25f;

        hud.show(game);

        assertTrue(hud.says("ORE: " + ore(2).displayName));
        assertTrue(hud.fills.stream().anyMatch(f -> f.color() == HudOverlay.GOLD && f.area().height() == 12f
            && f.area().width() == (RefineryOverlay.NODE_W - 20f) * 0.25f));
    }

    @Test
    void aRefinerySaysWhatEachRarityYields() {
        hud.show(game);

        assertTrue(hud.says("COM:" + graph.getYield(ElementRarity.COMMON) + "  UNC:"
            + graph.getYield(ElementRarity.UNCOMMON) + "  RAR:" + graph.getYield(ElementRarity.RARE)));
        assertTrue(hud.says("-> STATION HANGAR"));
    }

    /** The picture around the middle of the gap between the first two nodes, at port height. */
    private WindowRect gap() {
        HudOverlay.Pos input = corner(node(RefineryNodeKind.INPUT));
        return new WindowRect(input.x + RefineryOverlay.NODE_W + 12f, input.y + 40f, 45f, 24f);
    }

    @Test
    void aWireIsDrawnBetweenTheNodesItJoins() {
        BufferedImage apart = hud.picture(game);
        graph.addWire(node(RefineryNodeKind.INPUT).id, node(RefineryNodeKind.REFINERY).id);

        BufferedImage joined = hud.picture(game);

        assertTrue(ScreenPixels.changed(apart, joined, gap()) > 100);
    }

    @Test
    void aWireToANodeThatIsGoneIsNotDrawn() {
        BufferedImage plain = hud.picture(game);
        graph.wires.add(new RefineryGraph.Wire(node(RefineryNodeKind.INPUT).id, 99));
        graph.wires.add(new RefineryGraph.Wire(99, node(RefineryNodeKind.REFINERY).id));
        game.wiringFromNodeId = 99;

        BufferedImage after = hud.picture(game);

        assertEquals(0, ScreenPixels.changed(plain, after, RefineryScroll.area(game)));
    }

    @Test
    void aWireBeingLaidFollowsTheMouse() {
        HudOverlay.Pos input = corner(node(RefineryNodeKind.INPUT));
        game.wiringFromNodeId = node(RefineryNodeKind.INPUT).id;
        game.dragMouseX = input.x + 300f;
        game.dragMouseY = input.y + 250f;

        BufferedImage picture = hud.picture(game);

        ScreenPixels.assertColor(0x61E6FF, ScreenPixels.at(picture, input.x + 290f, game.dragMouseY));
    }

    @Test
    void nodesScrolledPastTheEdgeAreCutOffUnderTheToolbar() {
        RefineryNode input = node(RefineryNodeKind.INPUT);
        game.refineryView.scrollY = input.y - 40f;
        WindowRect window = RefineryScroll.window(game);
        WindowRect aboveTheArea = new WindowRect(window.x() + 2f, window.y() + 2f, window.width() - 4f, 73f);
        BufferedImage scrolled = hud.picture(game);
        graph.nodes.forEach(n -> n.y += 100_000f);

        BufferedImage bare = hud.picture(game);

        assertEquals(0, ScreenPixels.changed(bare, scrolled, aboveTheArea));
        assertTrue(ScreenPixels.changed(bare, scrolled, RefineryScroll.area(game)) > 1000);
    }

    /** How many rectangles are drawn exactly over the track of either scroll bar, or on it. */
    private long scrollBarParts() {
        WindowRect across = RefineryScroll.acrossBar(game, graph).track();
        WindowRect down = RefineryScroll.downBar(game, graph).track();
        return hud.show(game).fills.stream()
            .filter(f -> isWithin(f.area(), across) || isWithin(f.area(), down))
            .count();
    }

    private static boolean isWithin(WindowRect part, WindowRect track) {
        return part.overlap(track).equals(part) && (part.width() == 8f || part.height() == 8f);
    }

    @Test
    void scrollBarsAppearOnlyWhenThereIsSomewhereToScroll() {
        graph.nodes.clear();
        assertEquals(0, scrollBarParts());

        graph.addNode(RefineryNodeKind.OUTPUT, 2000f, 1500f);

        assertEquals(4, scrollBarParts());
    }

    @Test
    void theNodeCrossRemovesItsNode() {
        RefineryNode output = node(RefineryNodeKind.OUTPUT);
        HudOverlay.Pos at = corner(output);
        assertTrue(hud.show(game).labels.stream().anyMatch(l -> l.text().equals("X")
            && l.x() == at.x + RefineryOverlay.NODE_W - 15f));

        ui.click(at.x + RefineryOverlay.NODE_W - 12f, at.y + 12f);

        assertFalse(graph.nodes.contains(output));
    }

    @Test
    void eachNodeShowsOnlyThePortsItsKindHas() {
        hud.show(game);

        assertAll(java.util.stream.Stream.of(RefineryNodeKind.INPUT, RefineryNodeKind.REFINERY, RefineryNodeKind.OUTPUT).map(kind -> () -> {
            HudOverlay.Pos at = corner(node(kind));
            long ports = hud.fills.stream().filter(f -> f.area().width() == 16f && f.area().height() == 16f
                && f.area().y() == at.y + 44f
                && (f.area().x() == at.x - 8f || f.area().x() == at.x + RefineryOverlay.NODE_W - 8f)).count();
            assertEquals((kind.hasInputPort ? 1 : 0) + (kind.hasOutputPort ? 1 : 0), ports, kind.label);
        }));
    }

    @Test
    void withoutAStationThereIsNoWindow() {
        game.activeStation = null;

        assertFalse(hud.show(game).says("REFINERY AUTOMATION"));
    }
}
