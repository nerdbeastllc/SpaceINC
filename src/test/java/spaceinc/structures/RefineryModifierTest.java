package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.RefineryModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.save.SaveManager;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.ui.automation.RefineryLayout;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Refinery modifications: the items, the Modifier node and what a fitted mod does. */
class RefineryModifierTest {
    private static final float CYCLE = 20f;
    private static final MineralRegistry.OreType HEMATITE = MineralRegistry.requireOre("HEMATITE");
    private static final int FEE = ItemCatalog.get().economy.refining().feePerOre();

    private GameState game;
    private ShipInventory hangar;
    private RefineryGraph graph;
    private RefineryNode refinery;
    private RefineryNode modifier;
    private int credits;

    @BeforeEach
    void refineryWithAModifier() {
        TestSandbox.empty();
        game = AutomationKit.game();
        game.credits = 1000;
        credits = game.credits;
        game.activeStation = AutomationKit.market(game);
        hangar = AutomationKit.roomy(game.getHangarFor(game.activeStation));
        graph = game.getRefineryFor(game.activeStation);
        graph.addWire(1, 2);
        graph.addWire(2, 3);
        refinery = graph.findNode(2);
        modifier = graph.addNode(RefineryNodeKind.MODIFIER, 360f, 20f);
    }

    private void fit(String modId) {
        modifier.modItemId = modId;
        graph.addWire(modifier.id, refinery.id);
    }

    private void step(float seconds) {
        RefineryController.updateRefineries(game, seconds);
    }

    private int iron() {
        return TestGames.count(hangar, "EL_FE");
    }

    @Test
    void thereAreThreeRefineryModsOnSaleAtTheMarket() {
        List<String> listed = ItemCatalog.get().market.stream().map(m -> m.item.id).toList();

        assertAll(
            () -> assertEquals(List.of("RMOD_SPEED", "RMOD_YIELD", "RMOD_COST"),
                List.copyOf(ItemCatalog.get().refineryMods.keySet())),
            () -> assertTrue(listed.containsAll(ItemCatalog.get().refineryMods.keySet())),
            () -> assertEquals("REFINERY_MOD", ItemCatalog.get().items.get("RMOD_SPEED").kind));
    }

    @ParameterizedTest
    @CsvSource({"RMOD_SPEED, SPEED, 2.0", "RMOD_YIELD, YIELD, 2.0", "RMOD_COST, COST, 0.5"})
    void eachModChangesOneThing(String id, RefineryModSpec.Effect effect, double multiplier) {
        RefineryModSpec mod = ItemCatalog.get().refineryMods.get(id);

        assertAll(
            () -> assertEquals(effect, mod.effect()),
            () -> assertEquals(multiplier, mod.multiplierFor(effect)),
            () -> assertEquals(1.0, mod.multiplierFor(otherThan(effect))));
    }

    private static RefineryModSpec.Effect otherThan(RefineryModSpec.Effect effect) {
        return effect == RefineryModSpec.Effect.SPEED ? RefineryModSpec.Effect.COST : RefineryModSpec.Effect.SPEED;
    }

    @Test
    void aCycleCostsTwoCreditsByDefault() {
        TestGames.give(hangar, HEMATITE.item.id, 1);

        step(0.001f);

        assertEquals(2, FEE);
        assertEquals(credits - 2, game.credits);
    }

    @Test
    void theCostReducerHalvesTheFee() {
        fit("RMOD_COST");
        TestGames.give(hangar, HEMATITE.item.id, 1);

        step(0.001f);

        assertEquals(credits - 1, game.credits);
    }

    @Test
    void theSpeedModDoublesTheSpeed() {
        fit("RMOD_SPEED");
        TestGames.give(hangar, HEMATITE.item.id, 1);

        step(CYCLE * 0.25f);
        assertEquals(0.5f, refinery.progress, 0.001f);
        step(CYCLE * 0.25f);

        assertEquals(5, iron());
    }

    @Test
    void theYieldBoosterDoublesTheElements() {
        fit("RMOD_YIELD");
        TestGames.give(hangar, HEMATITE.item.id, 1);

        step(CYCLE + 1f);

        assertEquals(10, iron());
    }

    @Test
    void aModThatChangesOneThingLeavesTheOthersAlone() {
        fit("RMOD_SPEED");
        TestGames.give(hangar, HEMATITE.item.id, 1);

        step(CYCLE);

        assertAll(
            () -> assertEquals(credits - FEE, game.credits),
            () -> assertEquals(5, iron()));
    }

    @Test
    void anEmptySlotOrAnUnwiredModifierChangesNothing() {
        graph.addWire(modifier.id, refinery.id);
        assertEquals(1.0, graph.multiplierFor(refinery, RefineryModSpec.Effect.SPEED));

        modifier.modItemId = "RMOD_SPEED";
        graph.wires.removeIf(w -> w.fromNodeId == modifier.id);

        assertAll(
            () -> assertNull(graph.modFor(refinery)),
            () -> assertEquals(1.0, graph.multiplierFor(refinery, RefineryModSpec.Effect.SPEED)));
    }

    @Test
    void aModNoLongerInConfigChangesNothing() {
        fit("RMOD_GONE");

        assertNull(graph.modFor(refinery));
    }

    @Test
    void theModifierHasNoInputPortAndAnOutputPort() {
        assertAll(
            () -> assertFalse(RefineryNodeKind.MODIFIER.hasInputPort),
            () -> assertTrue(RefineryNodeKind.MODIFIER.hasOutputPort),
            () -> assertTrue(RefineryNodeKind.MODIFIER.hasDropdown));
    }

    @Test
    void aModifierWiresOnlyToARefinery() {
        assertAll(
            () -> assertFalse(graph.addWire(modifier.id, 1)),
            () -> assertFalse(graph.addWire(modifier.id, 3)),
            () -> assertFalse(graph.addWire(modifier.id, modifier.id)),
            () -> assertFalse(graph.addWire(refinery.id, modifier.id)),
            () -> assertFalse(graph.addWire(1, modifier.id)),
            () -> assertTrue(graph.addWire(modifier.id, refinery.id)));
    }

    @Test
    void aModifierServesOneRefineryAndARefineryTakesOneModifier() {
        RefineryNode secondRefinery = graph.addNode(RefineryNodeKind.REFINERY, 360f, 200f);
        RefineryNode secondModifier = graph.addNode(RefineryNodeKind.MODIFIER, 360f, 300f);
        assertTrue(graph.addWire(modifier.id, refinery.id));

        assertAll(
            () -> assertFalse(graph.addWire(modifier.id, secondRefinery.id)),
            () -> assertFalse(graph.addWire(secondModifier.id, refinery.id)),
            () -> assertTrue(graph.addWire(secondModifier.id, secondRefinery.id)));
    }

    @Test
    void aModifierWireDoesNotStandInForAnInput() {
        graph.removeNode(1);
        graph.addWire(modifier.id, refinery.id);
        TestGames.give(hangar, HEMATITE.item.id, 1);

        step(0.001f);

        assertNull(refinery.processingOre);
    }

    @Test
    void theSlotListsModsFromTheHangarAndTheShip() {
        TestGames.give(hangar, "RMOD_SPEED", 1);
        TestGames.give(game.ship.inventory, "RMOD_COST", 1);
        TestGames.give(game.ship.inventory, "RMOD_SPEED", 1);

        List<String> ids = RefineryModSlot.available(game).stream().map(m -> m.item().id).toList();

        assertEquals(List.of("RMOD_SPEED", "RMOD_COST"), ids);
    }

    @Test
    void fittingTakesOneModFromTheHangarFirst() {
        TestGames.give(hangar, "RMOD_SPEED", 2);
        TestGames.give(game.ship.inventory, "RMOD_SPEED", 1);

        RefineryModSlot.fit(game, modifier, ItemCatalog.get().refineryMods.get("RMOD_SPEED"));

        assertAll(
            () -> assertEquals("RMOD_SPEED", modifier.modItemId),
            () -> assertEquals(1, TestGames.count(hangar, "RMOD_SPEED")),
            () -> assertEquals(1, TestGames.count(game.ship.inventory, "RMOD_SPEED")));
    }

    @Test
    void fittingTakesAModFromTheShipWhenTheHangarHasNone() {
        TestGames.give(game.ship.inventory, "RMOD_YIELD", 1);

        RefineryModSlot.fit(game, modifier, ItemCatalog.get().refineryMods.get("RMOD_YIELD"));

        assertAll(
            () -> assertEquals("RMOD_YIELD", modifier.modItemId),
            () -> assertEquals(0, TestGames.count(game.ship.inventory, "RMOD_YIELD")));
    }

    @Test
    void fittingAModThatIsNotOnHandDoesNothing() {
        RefineryModSlot.fit(game, modifier, ItemCatalog.get().refineryMods.get("RMOD_YIELD"));

        assertNull(modifier.modItemId);
    }

    @Test
    void fittingASecondModPutsTheFirstBack() {
        modifier.modItemId = "RMOD_SPEED";
        TestGames.give(hangar, "RMOD_COST", 1);

        RefineryModSlot.fit(game, modifier, ItemCatalog.get().refineryMods.get("RMOD_COST"));

        assertAll(
            () -> assertEquals("RMOD_COST", modifier.modItemId),
            () -> assertEquals(1, TestGames.count(hangar, "RMOD_SPEED")),
            () -> assertEquals(0, TestGames.count(hangar, "RMOD_COST")));
    }

    @Test
    void emptyingTheSlotReturnsTheModToTheHangar() {
        modifier.modItemId = "RMOD_SPEED";

        assertTrue(RefineryModSlot.empty(game, modifier));

        assertAll(
            () -> assertNull(modifier.modItemId),
            () -> assertEquals(1, TestGames.count(hangar, "RMOD_SPEED")));
    }

    @Test
    void aFullHangarSendsTheModToTheShip() {
        modifier.modItemId = "RMOD_SPEED";
        AutomationKit.fill(hangar);

        assertTrue(RefineryModSlot.empty(game, modifier));

        assertEquals(1, TestGames.count(game.ship.inventory, "RMOD_SPEED"));
    }

    @Test
    void noRoomAnywhereLeavesTheModInTheSlot() {
        modifier.modItemId = "RMOD_SPEED";
        AutomationKit.fill(hangar);
        AutomationKit.fill(game.ship.inventory);

        assertFalse(RefineryModSlot.empty(game, modifier));

        assertEquals("RMOD_SPEED", modifier.modItemId);
    }

    @Test
    void emptyingAnAlreadyEmptySlotIsFine() {
        assertTrue(RefineryModSlot.empty(game, modifier));
        modifier.modItemId = "RMOD_GONE";
        assertTrue(RefineryModSlot.empty(game, modifier));
        assertNull(modifier.modItemId);
    }

    @Test
    void theSlotSaysWhatIsInIt() {
        assertAll(
            () -> assertEquals("EMPTY SLOT", RefineryModSlot.label(modifier)),
            () -> assertEquals("CLICK SLOT TO FIT A MOD", RefineryModSlot.summary(modifier)));

        modifier.modItemId = "RMOD_SPEED";

        assertAll(
            () -> assertEquals("REFINERY OVERCLOCK", RefineryModSlot.label(modifier)),
            () -> assertEquals("REFINES TWICE AS FAST", RefineryModSlot.summary(modifier)));
    }

    @Test
    void theModifierColumnIsBetweenTheInputAndTheRefinery() {
        graph.addWire(modifier.id, refinery.id);

        RefineryLayout.arrange(graph, 1200f, 700f);

        assertTrue(graph.findNode(1).x < modifier.x);
        assertTrue(modifier.x < refinery.x);
        assertTrue(refinery.x < graph.findNode(3).x);
    }

    @Test
    void withoutAModifierTheLayoutKeepsItsThreeColumns() {
        graph.removeNode(modifier.id);

        RefineryLayout.arrange(graph, 1200f, 700f);

        float gap = refinery.x - graph.findNode(1).x;
        assertEquals(gap, graph.findNode(3).x - refinery.x, 0.01f);
    }

    @Test
    void aFittedModSurvivesSavingAndLoading() throws IOException {
        fit("RMOD_YIELD");

        SaveManager.saveGame("MODS", game);
        RefineryGraph loaded = SaveManager.loadGame("MODS").stationRefineries.get(game.activeStation.id);

        RefineryNode node = loaded.findNode(modifier.id);
        assertAll(
            () -> assertNotNull(node),
            () -> assertEquals(RefineryNodeKind.MODIFIER, node.kind),
            () -> assertEquals("RMOD_YIELD", node.modItemId),
            () -> assertEquals(2.0, loaded.multiplierFor(loaded.findNode(refinery.id), RefineryModSpec.Effect.YIELD)));
    }

    @Test
    void anEmptyModifierSlotSavesAsEmpty() throws IOException {
        SaveManager.saveGame("EMPTYMOD", game);

        RefineryGraph loaded = SaveManager.loadGame("EMPTYMOD").stationRefineries.get(game.activeStation.id);

        assertNull(loaded.findNode(modifier.id).modItemId);
    }
}
