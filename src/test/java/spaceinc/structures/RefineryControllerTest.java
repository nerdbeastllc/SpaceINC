package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefineryControllerTest {
    private static final float CYCLE = 20f;
    private static final int FEE = ItemCatalog.get().economy.refining().feePerOre();
    /** Longer than a cycle, so one step finishes it. */
    private static final float LONG = 30f;
    private static final MineralRegistry.OreType HEMATITE = MineralRegistry.requireOre("HEMATITE");
    private static final MineralRegistry.OreType QUARTZ = MineralRegistry.requireOre("QUARTZ");
    private static final MineralRegistry.OreType BERYL = MineralRegistry.requireOre("BERYL");

    private GameState game;
    private ShipInventory hangar;
    private RefineryGraph graph;
    private RefineryNode input;
    private RefineryNode refinery;
    private int credits;

    @BeforeEach
    void wiredRefinery() {
        game = AutomationKit.game();
        game.credits = 1000;
        credits = game.credits;
        hangar = AutomationKit.roomy(game.getHangarFor(AutomationKit.market(game)));
        graph = wire(game.getRefineryFor(AutomationKit.market(game)));
        input = graph.findNode(1);
        refinery = graph.findNode(2);
    }

    private static RefineryGraph wire(RefineryGraph g) {
        g.addWire(1, 2);
        g.addWire(2, 3);
        return g;
    }

    private void stock(MineralRegistry.OreType ore, int units) {
        TestGames.give(hangar, ore.item.id, units);
    }

    private int stocked(MineralRegistry.OreType ore) {
        return RefineryController.countAvailableOre(hangar, ore);
    }

    private void step(float seconds) {
        RefineryController.updateRefineries(game, seconds);
    }

    private int element(String symbol) {
        return TestGames.count(hangar, "EL_" + symbol);
    }

    @Test
    void startingACycleTakesOneOreAndTheFee() {
        stock(HEMATITE, 3);

        step(0.001f);

        assertAll(
            () -> assertEquals(HEMATITE, refinery.processingOre),
            () -> assertEquals(2, stocked(HEMATITE)),
            () -> assertEquals(credits - FEE, game.credits));
    }

    @Test
    void aCycleTakesTwentySeconds() {
        stock(HEMATITE, 1);

        step(CYCLE * 0.5f);
        assertEquals(0.5f, refinery.progress, 0.001f);
        assertEquals(0, element("FE"));
        step(CYCLE * 0.5f);

        assertNull(refinery.processingOre);
        assertEquals(5, element("FE"));
    }

    @Test
    void theElementsArriveAccordingToTheirRarity() {
        stock(BERYL, 1);

        step(LONG);

        assertAll(
            () -> assertEquals(2, element("BE")),
            () -> assertEquals(5, element("AL")),
            () -> assertEquals(5, element("SI")),
            () -> assertEquals(0f, refinery.progress));
    }

    @Test
    void aBetterRefineryRecoversMore() {
        graph.baseEfficiency = 0.95f;
        stock(HEMATITE, 1);

        step(LONG);

        assertEquals(9, element("FE"));
    }

    private Map<MineralRegistry.OreType, Integer> refine(int cycles) {
        Map<MineralRegistry.OreType, Integer> taken = new HashMap<>();
        for (int i = 0; i < cycles; i++) {
            step(0.001f);
            if (refinery.processingOre != null) taken.merge(refinery.processingOre, 1, Integer::sum);
            step(LONG);
        }
        return taken;
    }

    @Test
    void anyOrePicksEveryKindAboutEquallyOften() {
        stock(HEMATITE, 1000);
        stock(QUARTZ, 400);
        stock(BERYL, 400);

        Map<MineralRegistry.OreType, Integer> taken = refine(300);

        assertEquals(3, taken.size());
        assertTrue(taken.values().stream().allMatch(n -> n > 50 && n < 150), taken.toString());
        assertEquals(credits - 300 * FEE, game.credits);
    }

    @Test
    void anyOreUsesUpExactlyWhatIsThere() {
        stock(HEMATITE, 3);
        stock(QUARTZ, 2);

        Map<MineralRegistry.OreType, Integer> taken = refine(10);

        assertEquals(Map.of(HEMATITE, 3, QUARTZ, 2), taken);
        assertEquals(credits - 5 * FEE, game.credits);
    }

    @Test
    void aFilteredInputTakesOnlyItsOre() {
        input.filterOre = QUARTZ;
        stock(HEMATITE, 5);
        stock(QUARTZ, 2);

        Map<MineralRegistry.OreType, Integer> taken = refine(5);

        assertEquals(Map.of(QUARTZ, 2), taken);
        assertEquals(5, stocked(HEMATITE));
    }

    @Test
    void withoutTheWantedOreNothingIsChargedOrStarted() {
        input.filterOre = QUARTZ;
        stock(HEMATITE, 5);

        step(LONG);

        assertNull(refinery.processingOre);
        assertEquals(credits, game.credits);
    }

    @Test
    void anEmptyHangarCostsNothing() {
        TestGames.give(hangar, "EL_FE", 4);

        step(LONG);

        assertNull(refinery.processingOre);
        assertEquals(credits, game.credits);
    }

    @Test
    void withoutTheFeeTheRefineryWaits() {
        stock(HEMATITE, 1);
        game.credits = 0;

        step(LONG);

        assertEquals(1, stocked(HEMATITE));
        assertNull(refinery.processingOre);
    }

    @Test
    void aStartedCycleFinishesEvenWithoutCredits() {
        stock(HEMATITE, 1);
        game.credits = FEE;
        step(0.001f);

        step(LONG);

        assertEquals(0, game.credits);
        assertEquals(5, element("FE"));
    }

    @Test
    void aPausedRefineryDoesNothing() {
        stock(HEMATITE, 1);
        graph.running = false;

        step(LONG);

        assertEquals(1, stocked(HEMATITE));
        assertEquals(credits, game.credits);
    }

    @Test
    void aRefineryNeedsBothAnInputAndAnOutput() {
        stock(HEMATITE, 1);
        graph.wires.remove(1);

        step(LONG);
        graph.wires.clear();
        graph.addWire(2, 3);
        step(LONG);

        assertEquals(1, stocked(HEMATITE));
    }

    @Test
    void aRefineryIsWiredOnlyWithAnInputBeforeItAndAnOutputAfter() {
        assertTrue(RefineryController.isWired(graph));

        graph.wires.removeLast();
        assertFalse(RefineryController.isWired(graph));

        graph.wires.clear();
        graph.addWire(2, 3);
        assertFalse(RefineryController.isWired(graph));
    }

    @Test
    void wiresToTheWrongKindOrToNothingDoNotCount() {
        RefineryNode other = graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);
        graph.wires.clear();
        graph.wires.add(new RefineryGraph.Wire(99, refinery.id));
        graph.wires.add(new RefineryGraph.Wire(other.id, refinery.id));
        graph.wires.add(new RefineryGraph.Wire(refinery.id, 99));
        graph.wires.add(new RefineryGraph.Wire(refinery.id, other.id));
        stock(HEMATITE, 1);

        step(LONG);

        assertEquals(1, stocked(HEMATITE));
    }

    @Test
    void unwiringPausesACycleAndRewiringResumesIt() {
        stock(HEMATITE, 1);
        step(CYCLE * 0.5f);
        graph.wires.clear();

        step(LONG);
        assertEquals(0.5f, refinery.progress, 0.001f);
        wire(graph);
        step(CYCLE * 0.5f);

        assertEquals(5, element("FE"));
    }

    @Test
    void withNoCapEveryRefineryNodeWorksAtOnce() {
        for (int i = 0; i < 4; i++) {
            RefineryNode extra = graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);
            graph.addWire(input.id, extra.id);
            graph.addWire(extra.id, 3);
        }
        stock(HEMATITE, 10);

        AutomationKit.withRefineryLimit(0, () -> step(0.001f));

        assertEquals(5, stocked(HEMATITE));
        assertEquals(credits - 5 * FEE, game.credits);
    }

    @Test
    void aStationRunsOnlyItsConfiguredThreeRefineries() {
        for (int i = 0; i < 4; i++) {
            RefineryNode extra = graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);
            graph.addWire(input.id, extra.id);
            graph.addWire(extra.id, 3);
        }
        stock(HEMATITE, 10);

        step(0.001f);

        assertEquals(7, stocked(HEMATITE));
        assertEquals(credits - 3 * FEE, game.credits);
    }

    @Test
    void aRefineryWithoutAHangarIsSkipped() {
        game.stationRefineries.put("GONE", wire(RefineryGraph.createDefault()));
        stock(HEMATITE, 1);

        step(0.001f);

        assertEquals(credits - FEE, game.credits);
    }

    private PlayerStructure structureRefinery(boolean proto) {
        PlayerStructure ps = AutomationKit.structure(game, StructureType.PLAYER_STATION, 30f);
        ps.proto = proto;
        TestGames.give(ps.inventory, HEMATITE.item.id, 1);
        game.stationRefineries.put(ps.id, wire(RefineryGraph.createDefault()));
        return ps;
    }

    @Test
    void playerStructuresRefineFreeOfCharge() {
        PlayerStructure ps = structureRefinery(false);
        game.credits = 0;

        step(LONG);

        assertEquals(5, TestGames.count(ps.inventory, "EL_FE"));
        assertEquals(0, game.credits);
    }

    @Test
    void anUnfinishedStructureRefinesNothing() {
        game.playerStructures.add(new PlayerStructure("OTHER", "SOL", StructureType.PLAYER_STATION, new Vector3f()));
        PlayerStructure ps = structureRefinery(true);

        step(LONG);

        assertEquals(1, TestGames.count(ps.inventory, HEMATITE.item.id));
    }

    @Test
    void aStructureWithAStationHangarEntryIsStillFree() {
        PlayerStructure ps = structureRefinery(false);
        ShipInventory entry = new ShipInventory(1000.0, 1000.0, false);
        TestGames.give(entry, QUARTZ.item.id, 1);
        game.stationHangars.put(ps.id, entry);

        step(0.001f);

        assertEquals(credits, game.credits);
        assertEquals(0, TestGames.count(entry, QUARTZ.item.id));
    }

    /** Room for exactly this much more weight in the hangar. */
    private void leaveRoom(double massKg) {
        hangar.maxMassKg = hangar.getUsedMassKg() + massKg;
    }

    @Test
    void aFullHangarHoldsTheFinishedCycleUntilThereIsRoom() {
        stock(HEMATITE, 1);
        step(0.001f);
        leaveRoom(0.0);

        step(LONG);
        assertEquals(1f, refinery.progress);
        assertEquals(HEMATITE, refinery.processingOre);
        hangar.maxMassKg = 1e9;
        step(0.001f);

        assertEquals(5, element("FE"));
        assertNull(refinery.processingOre);
    }

    private void fillEverySlot() {
        List<String> others = ItemCatalog.get().items.keySet().stream()
            .filter(id -> id.startsWith("SUB_") || id.startsWith("MOD_") || id.startsWith("BP_"))
            .limit(ShipInventory.COLS * ShipInventory.ROWS - 1L).collect(Collectors.toList());
        others.forEach(id -> TestGames.give(hangar, id, 1));
        while (hangar.findFirstEmptySlot() != null) {
            int[] slot = hangar.findFirstEmptySlot();
            hangar.items.add(new ShipInventory.CargoItem(AutomationKit.item("SUB_HULL_PLATE"), 1, slot[0], slot[1]));
        }
    }

    @Test
    void aHangarWithoutAFreeSlotAlsoHoldsTheCycle() {
        stock(HEMATITE, 1);
        step(0.001f);
        fillEverySlot();

        step(LONG);

        assertEquals(HEMATITE, refinery.processingOre);
        assertEquals(0, element("FE"));
    }

    @Test
    void aPartlyFittingCycleNeverCreatesExtraMaterial() {
        stock(BERYL, 1);
        step(0.001f);
        // The two beryllium fit, and would fit twice more, but the aluminium after them does not.
        leaveRoom(6 * AutomationKit.item("EL_BE").unitMassKg + 0.1);

        for (int i = 0; i < 50; i++) step(LONG);

        assertTrue(element("BE") <= 2, "beryllium from one ore: " + element("BE"));
    }

    @Test
    void theConfiguredRefineryLimitIsObeyed() {
        RefineryNode extra = graph.addNode(RefineryNodeKind.REFINERY, 0f, 0f);
        graph.addWire(input.id, extra.id);
        graph.addWire(extra.id, 3);
        stock(HEMATITE, 5);

        AutomationKit.withRefineryLimit(1, () -> step(0.001f));

        assertNull(extra.processingOre);
    }

    @Test
    void oreIsCountedByKind() {
        stock(HEMATITE, 3);
        stock(QUARTZ, 2);
        TestGames.give(hangar, "EL_FE", 9);

        assertEquals(5, RefineryController.countAvailableOre(hangar, null));
        assertEquals(2, stocked(QUARTZ));
        assertEquals(0, stocked(BERYL));
    }

    @Test
    void theAvailableOresAreListedOnceInConfigOrder() {
        stock(QUARTZ, 2);
        stock(BERYL, 1);
        stock(HEMATITE, 1);
        TestGames.give(hangar, "EL_FE", 9);

        assertEquals(List.of(BERYL, HEMATITE, QUARTZ), RefineryController.getAvailableOres(hangar));
    }

    /** Stacks that hold no usable ore: used up, or of an ore config no longer has. */
    private void addUselessStacks() {
        hangar.items.add(new ShipInventory.CargoItem(HEMATITE.item, 0, 0, 0));
        ShipInventory.ItemSpec unknown = new ShipInventory.ItemSpec(
            "ORE_FORGOTTEN", "FORGOTTEN ORE", "FOR", "ORE", true, 1.0, 1.0);
        hangar.items.add(new ShipInventory.CargoItem(unknown, 4, 1, 0));
    }

    @Test
    void emptyAndUnknownOreStacksDoNotCount() {
        addUselessStacks();

        step(LONG);

        assertEquals(0, RefineryController.countAvailableOre(hangar, null));
        assertEquals(List.of(), RefineryController.getAvailableOres(hangar));
        assertEquals(credits, game.credits);
    }

    @Test
    void aMissingHangarHasNoOre() {
        assertEquals(0, RefineryController.countAvailableOre(null, null));
        assertEquals(List.of(), RefineryController.getAvailableOres(null));
    }
}
