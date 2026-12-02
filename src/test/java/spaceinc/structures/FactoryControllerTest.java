package spaceinc.structures;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactoryControllerTest {
    /** Eight iron and four titanium make four hull plates in ten seconds. */
    private static final String PLATES = "BP_HULL_PLATE";
    private static final float BUILD = 10f;

    private GameState game;
    private ShipInventory hangar;
    private FactoryGraph graph;
    private FactoryNode ironInput;
    private FactoryNode titaniumInput;
    private FactoryNode assembler;

    @BeforeEach
    void plateFactory() {
        game = AutomationKit.game();
        hangar = AutomationKit.roomy(game.getHangarFor(AutomationKit.market(game)));
        graph = game.getFactoryFor(AutomationKit.market(game));
        ironInput = graph.findNode(1);
        titaniumInput = graph.findNode(2);
        assembler = graph.findNode(3);
        assembler.blueprintId = PLATES;
    }

    private void stock(int iron, int titanium) {
        TestGames.give(hangar, "EL_FE", iron);
        TestGames.give(hangar, "EL_TI", titanium);
    }

    private void step(float seconds) {
        FactoryController.updateFactories(game, seconds);
    }

    private int count(String id) {
        return TestGames.count(hangar, id);
    }

    @Test
    void startingAJobTakesTheIngredients() {
        stock(20, 10);

        step(0.001f);

        assertAll(
            () -> assertTrue(assembler.activeJob),
            () -> assertEquals(12, count("EL_FE")),
            () -> assertEquals(6, count("EL_TI")),
            () -> assertEquals(0, count("SUB_HULL_PLATE")));
    }

    @Test
    void theProductArrivesAfterTheBuildTime() {
        stock(8, 4);

        step(BUILD * 0.5f);
        assertEquals(0.5f, assembler.progress, 0.001f);
        step(BUILD * 0.5f);

        assertEquals(4, count("SUB_HULL_PLATE"));
        assertFalse(assembler.activeJob);
        assertEquals(0f, assembler.progress);
    }

    @Test
    void theAssemblerRepeatsWhileThereAreIngredients() {
        stock(17, 9);

        for (int i = 0; i < 6; i++) step(BUILD);

        assertEquals(8, count("SUB_HULL_PLATE"));
        assertEquals(1, count("EL_FE"));
        assertEquals(1, count("EL_TI"));
        assertFalse(assembler.activeJob);
    }

    @Test
    void ingredientsSpreadOverSeveralStacksAreAllUsed() {
        stock(3, 4);
        hangar.items.add(new ShipInventory.CargoItem(AutomationKit.item("EL_FE"), 6, 3, 3));

        step(0.001f);

        assertTrue(assembler.activeJob);
        assertEquals(1, count("EL_FE"));
    }

    @Test
    void aShortSupplyTakesNothingAtAll() {
        stock(20, 3);

        step(BUILD);

        assertFalse(assembler.activeJob);
        assertEquals(20, count("EL_FE"));
        assertEquals(3, count("EL_TI"));
    }

    @Test
    void anUnwiredIngredientIsNotTaken() {
        ironInput.filterItemId = "EL_FE";
        titaniumInput.filterItemId = "EL_AL";
        stock(8, 4);

        step(BUILD);

        assertEquals(8, count("EL_FE"));
        assertEquals(0, count("SUB_HULL_PLATE"));
    }

    @Test
    void filteredInputsThatCoverEveryIngredientSupplyTheJob() {
        ironInput.filterItemId = "EL_FE";
        titaniumInput.filterItemId = "EL_TI";
        stock(8, 4);

        step(BUILD);

        assertEquals(4, count("SUB_HULL_PLATE"));
    }

    @Test
    void oneUnfilteredInputSuppliesEverything() {
        graph.removeNode(titaniumInput.id);
        stock(8, 4);

        step(BUILD);

        assertEquals(4, count("SUB_HULL_PLATE"));
    }

    @Test
    void onlyInputNodesSupplyAnAssembler() {
        FactoryNode other = graph.addNode(FactoryNodeKind.ASSEMBLER, 0f, 0f);
        graph.wires.removeIf(w -> w.toNodeId == assembler.id);
        graph.addWire(other.id, assembler.id, 0);
        graph.wires.add(new FactoryGraph.Wire(99, assembler.id, 1));
        stock(8, 4);

        step(BUILD);

        assertEquals(8, count("EL_FE"));
    }

    @Test
    void anAssemblerWithoutAnOutputDoesNotRun() {
        graph.wires.removeIf(w -> w.fromNodeId == assembler.id);
        FactoryNode other = graph.addNode(FactoryNodeKind.ASSEMBLER, 0f, 0f);
        graph.addWire(assembler.id, other.id, 0);
        graph.wires.add(new FactoryGraph.Wire(assembler.id, 99, 0));
        stock(8, 4);

        step(BUILD);

        assertEquals(8, count("EL_FE"));
    }

    @Test
    void cuttingTheOutputCancelsTheJob() {
        stock(8, 4);
        step(BUILD * 0.5f);
        graph.wires.clear();

        step(BUILD);

        assertFalse(assembler.activeJob);
        assertEquals(0f, assembler.progress);
        assertEquals(0, count("SUB_HULL_PLATE"));
    }

    @Test
    void anAssemblerWithoutAUsableBlueprintDoesNothing() {
        stock(8, 4);
        assembler.blueprintId = null;
        step(BUILD);
        assembler.blueprintId = "BP_FORGOTTEN";
        assembler.activeJob = true;

        step(BUILD);

        assertFalse(assembler.activeJob);
        assertEquals(8, count("EL_FE"));
    }

    @Test
    void aFinishedJobWaitsForRoomAndDeliversOnce() {
        stock(8, 4);
        step(0.001f);
        AutomationKit.fill(hangar);

        for (int i = 0; i < 5; i++) step(BUILD);
        assertEquals(1f, assembler.progress);
        assertEquals(0, count("SUB_HULL_PLATE"));
        hangar.maxMassKg = 1e9;
        step(0.001f);

        assertEquals(4, count("SUB_HULL_PLATE"));
        assertFalse(assembler.activeJob);
    }

    @Test
    void everyAssemblerWorksFromTheSameHangar() {
        FactoryNode second = graph.addNode(FactoryNodeKind.ASSEMBLER, 0f, 0f);
        FactoryNode output = graph.addNode(FactoryNodeKind.OUTPUT, 0f, 0f);
        second.blueprintId = PLATES;
        graph.addWire(ironInput.id, second.id, 0);
        graph.addWire(second.id, output.id, 0);
        stock(12, 12);

        step(0.001f);

        assertTrue(assembler.activeJob ^ second.activeJob);
        assertEquals(4, count("EL_FE"));
    }

    @Test
    void aPausedFactoryDoesNothing() {
        stock(8, 4);
        graph.running = false;

        step(BUILD);

        assertEquals(8, count("EL_FE"));
    }

    @Test
    void aFactoryWithoutAHangarIsSkipped() {
        game.stationFactories.put("GONE", FactoryGraph.createDefault());
        game.stationFactories.get("GONE").findNode(3).blueprintId = PLATES;

        step(BUILD);

        assertFalse(game.stationFactories.get("GONE").findNode(3).activeJob);
    }

    private PlayerStructure structureFactory(boolean proto) {
        PlayerStructure ps = AutomationKit.structure(game, StructureType.ORBITAL_FACTORY, 30f);
        ps.proto = proto;
        TestGames.give(ps.inventory, "EL_FE", 8);
        TestGames.give(ps.inventory, "EL_TI", 4);
        FactoryGraph own = FactoryGraph.createDefault();
        own.findNode(3).blueprintId = PLATES;
        game.stationFactories.put(ps.id, own);
        return ps;
    }

    @Test
    void anOrbitalFactoryWorksFromItsOwnStorage() {
        game.playerStructures.add(new PlayerStructure("OTHER", "SOL", StructureType.ORBITAL_FACTORY, new Vector3f()));
        PlayerStructure ps = structureFactory(false);

        step(BUILD);

        assertEquals(4, TestGames.count(ps.inventory, "SUB_HULL_PLATE"));
        assertEquals(0, count("SUB_HULL_PLATE"));
    }

    @Test
    void anUnfinishedFactoryBuildsNothing() {
        PlayerStructure ps = structureFactory(true);

        step(BUILD);

        assertEquals(8, TestGames.count(ps.inventory, "EL_FE"));
    }

    private static List<String> ids(List<ShipInventory.ItemSpec> specs) {
        return specs.stream().map(spec -> spec.id).toList();
    }

    @Test
    void materialsAreElementsAndSubComponentsListedOnce() {
        TestGames.give(hangar, "ORE_HEMATITE", 2);
        stock(2, 1);
        TestGames.give(hangar, "SUB_HULL_PLATE", 1);
        hangar.items.add(new ShipInventory.CargoItem(AutomationKit.item("EL_FE"), 5, 4, 4));
        hangar.items.add(new ShipInventory.CargoItem(AutomationKit.item("EL_CU"), 0, 5, 5));

        List<String> offered = ids(FactoryController.getAvailableMaterials(hangar));

        assertEquals(List.of("EL_FE", "EL_TI", "SUB_HULL_PLATE"), offered);
    }

    private List<String> blueprints(ShipInventory from) {
        return FactoryController.getAvailableBlueprints(game, from).stream()
            .map(bp -> bp.blueprintItem().id).toList();
    }

    @Test
    void blueprintsAreFoundAboardTheShipAndInTheHangar() {
        ShipInventory cargo = AutomationKit.roomy(game.ship.inventory);
        TestGames.give(cargo, PLATES, 1);
        TestGames.give(hangar, "BP_WIRE_HARNESS", 1);
        TestGames.give(hangar, PLATES, 1);
        TestGames.give(hangar, "EL_FE", 1);
        hangar.items.add(new ShipInventory.CargoItem(AutomationKit.item("BP_STRUCTURAL_BEAM"), 0, 5, 5));

        assertEquals(List.of(PLATES, "BP_WIRE_HARNESS"), blueprints(hangar));
        assertEquals(List.of(PLATES), blueprints(null));
    }

    @Test
    void aMissingHangarHasNoMaterials() {
        assertTrue(FactoryController.getAvailableMaterials(null).isEmpty());
    }

    @Test
    void removingUnitsTakesNoMoreThanAsked() {
        stock(5, 3);
        hangar.items.add(new ShipInventory.CargoItem(AutomationKit.item("EL_FE"), 5, 3, 3));

        FactoryController.removeItemUnits(hangar, "EL_FE", 4);

        assertEquals(6, count("EL_FE"));
        assertEquals(3, count("EL_TI"));
    }
}
