package spaceinc.save;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.game.GameLoader;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSlotType;
import spaceinc.items.ShipInventory;
import spaceinc.ship.Ship;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.testsupport.PersistenceFiles;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import spaceinc.proto.CargoItemState;
import spaceinc.proto.DeployedDroneState;
import spaceinc.proto.FactoryGraphState;
import spaceinc.proto.FactoryNodeState;
import spaceinc.proto.FittedModState;
import spaceinc.proto.InventoryState;
import spaceinc.proto.PlayerStructureState;
import spaceinc.proto.RefineryGraphState;
import spaceinc.proto.RefineryNodeState;
import spaceinc.proto.SaveGame;
import spaceinc.proto.ShipState;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Saves written by earlier versions of the game, or with content that config no longer
 * defines, still load.
 */
class SaveManagerCompatibilityTest {
    @BeforeEach
    void noSaves() {
        TestSandbox.empty();
    }

    private static SaveManager.LoadedState load(SaveGame.Builder save) throws IOException {
        PersistenceFiles.writeProto("OLD", save.build());
        return SaveManager.loadGame("OLD");
    }

    private static Drone loadDrone(DeployedDroneState.Builder drone) throws IOException {
        return load(SaveGame.newBuilder().addDeployedDrones(drone)).deployedDrones.getFirst();
    }

    private static ShipInventory.CargoItem loadItem(CargoItemState.Builder item) throws IOException {
        ShipState.Builder ship = ShipState.newBuilder()
            .setInventory(InventoryState.newBuilder().addItems(item));
        return load(SaveGame.newBuilder().setShip(ship)).shipItems.getFirst();
    }

    @Test
    void aSaveWithNothingInItStartsInSolWithFullTanks() throws IOException {
        SaveManager.LoadedState state = load(SaveGame.newBuilder().setCredits(5));

        assertAll(
            () -> assertEquals(1, state.schemaVersion),
            () -> assertEquals("SOL", state.currentSystemId),
            () -> assertEquals(Ship.arrivalPoint(), state.shipPos),
            () -> assertEquals((float) Math.PI, state.shipYaw),
            () -> assertEquals(List.of(), state.shipItems));
    }

    @Test
    void aSaveFromBeforeTanksOrbitsAndMarketsLoads() throws IOException {
        SaveManager.saveGame("NEW", PersistenceSavedGame.create());
        SaveGame.Builder old = PersistenceFiles.readProto("NEW").toBuilder()
            .clearTanks().clearOrbitSeconds().clearMarketGluts();
        PersistenceFiles.writeProto("OLD", old.build());
        GameState s = PersistenceSavedGame.create();

        GameLoader.load(s, "OLD");

        assertAll(
            () -> assertTrue(s.ship.tanks.isFull(ShipTanks.Tank.OXYGEN)),
            () -> assertTrue(s.ship.tanks.isFull(ShipTanks.Tank.HYDROGEN)),
            () -> assertTrue(s.ship.tanks.isFull(ShipTanks.Tank.XENON)),
            () -> assertEquals(0.0, s.starSystem.orbitSeconds()),
            () -> assertEquals(List.of(), s.marketDemand.snapshot()),
            () -> assertEquals(98765, s.credits));
    }

    @Test
    void fieldsFromANewerVersionAreIgnored() throws IOException {
        byte[] known = SaveGame.newBuilder().setSchemaVersion(7).setCredits(12).build().toByteArray();
        byte[] content = java.util.Arrays.copyOf(known, known.length + 3);
        // Field 100, a number, which this version does not have.
        content[known.length] = (byte) 0xA0;
        content[known.length + 1] = 0x06;
        content[known.length + 2] = 42;
        PersistenceFiles.writeBytes("NEWER", content);

        SaveManager.LoadedState state = SaveManager.loadGame("NEWER");

        assertEquals(List.of(7, 12), List.of(state.schemaVersion, state.credits));
    }

    @Test
    void aShipSavedWithoutCargoHasAnEmptyHold() throws IOException {
        SaveManager.LoadedState state = load(SaveGame.newBuilder().setShip(ShipState.newBuilder().setX(3f)));

        assertEquals(new Vector3f(3f, 0f, 0f), state.shipPos);
        assertEquals(List.of(), state.shipItems);
    }

    @Test
    void aSystemThatNoLongerExistsPutsTheShipInSol() {
        PersistenceFiles.writeProto("GONE", SaveGame.newBuilder().setCurrentSystemId("ATLANTIS").build());
        GameState s = TestGames.in("SIRIUS");

        GameLoader.load(s, "GONE");

        assertEquals("SOL", s.currentSystemId);
    }

    @Test
    void fittingsThatNoLongerExistAreLeftOut() {
        String laser = PersistenceSavedGame.modFor(ModSlotType.WEAPON).item().id;
        ShipState.Builder ship = ShipState.newBuilder()
            .addFittedMods(fit("ENGINE_OF_OLD", 0, laser))
            .addFittedMods(fit("WEAPON", 0, "MOD_THAT_IS_GONE"))
            .addFittedMods(fit("WEAPON", 99, laser))
            .addFittedMods(fit("WEAPON", 2, laser));
        PersistenceFiles.writeProto("MODS", SaveGame.newBuilder().setShip(ship).build());
        GameState s = TestGames.sol();

        GameLoader.load(s, "MODS");

        assertEquals(1, s.ship.fitting.fittedCount(ModSlotType.WEAPON));
        assertEquals(laser, s.ship.fitting.get(ModSlotType.WEAPON, 2).item().id);
    }

    private static FittedModState.Builder fit(String slotType, int slot, String itemId) {
        return FittedModState.newBuilder().setSlotType(slotType).setSlotIndex(slot).setItemId(itemId);
    }

    @Test
    void aKnownItemTakesItsCurrentDefinition() throws IOException {
        ShipInventory.CargoItem item = loadItem(CargoItemState.newBuilder()
            .setId("EL_O").setName("OLD AIR").setUnitMassKg(999.0).setCount(3));

        ShipInventory.ItemSpec current = ItemCatalog.get().items.get("EL_O");
        assertEquals(List.of(current.name, current.unitMassKg, 3),
            List.of(item.name, item.unitMassKg, item.count));
    }

    @Test
    void anUnknownItemKeepsWhatWasSaved() throws IOException {
        ShipInventory.CargoItem item = loadItem(CargoItemState.newBuilder()
            .setId("RELIC").setName("OLD RELIC").setShortCode("REL").setKind("GOODS").setStackable(true)
            .setUnitMassKg(2.5).setUnitVolumeM3(0.5).setCount(4).setGridCol(2).setGridRow(1));

        assertEquals(List.of("RELIC", "OLD RELIC", "REL", "GOODS", true, 2.5, 0.5, 4, 2, 1),
            List.of(item.id, item.name, item.shortCode, item.kind, item.stackable, item.unitMassKg,
                item.unitVolumeM3, item.count, item.gridCol, item.gridRow));
    }

    @Test
    void anItemSavedWithNoDetailsGetsPlaceholders() throws IOException {
        ShipInventory.CargoItem item = loadItem(CargoItemState.newBuilder());

        assertEquals(List.of("UNKNOWN", "UNKNOWN ITEM", "?", "ORE", 1.0, 1.0, 1),
            List.of(item.id, item.name, item.shortCode, item.kind, item.unitMassKg, item.unitVolumeM3, item.count));
    }

    @Test
    void aDroneSavedWithNoDetailsIsAMinerFollowingTheShip() throws IOException {
        Drone d = loadDrone(DeployedDroneState.newBuilder());

        assertAll(
            () -> assertEquals("MINING", d.type.key),
            () -> assertEquals("SOL", d.systemId),
            () -> assertEquals(1, d.id),
            () -> assertEquals(Drone.State.FOLLOW_SHIP, d.state),
            () -> assertEquals(Drone.DepositMode.PLAYER_SHIP, d.depositMode),
            () -> assertEquals(1.0f, d.targetRadius),
            () -> assertEquals(false, d.hasJob()),
            () -> assertEquals(null, d.depositStationId));
    }

    @Test
    void aDroneTypeThatNoLongerExistsIsDropped() throws IOException {
        SaveManager.LoadedState state = load(SaveGame.newBuilder()
            .addDeployedDrones(DeployedDroneState.newBuilder().setType("SALVAGE").setId(1))
            .addDeployedDrones(DeployedDroneState.newBuilder().setType("COMBAT").setId(2)));

        assertEquals(List.of(2), state.deployedDrones.stream().map(d -> d.id).toList());
    }

    @Test
    void oreFromTheOldSingleCargoFieldsIsKept() throws IOException {
        Drone d = loadDrone(DeployedDroneState.newBuilder().setCargoOre("QUARTZ").setCargoCount(6));

        assertEquals(Map.of(MineralRegistry.requireOre("QUARTZ"), 6), d.cargoHold);
    }

    @Test
    void theCargoHoldWinsOverTheOldSingleCargoFields() throws IOException {
        Drone d = loadDrone(DeployedDroneState.newBuilder()
            .putCargoHold("HEMATITE", 2).setCargoOre("QUARTZ").setCargoCount(6));

        assertEquals(Map.of(MineralRegistry.requireOre("HEMATITE"), 2), d.cargoHold);
    }

    @Test
    void oreThatNoLongerExistsOrIsNegativeIsNotCarried() throws IOException {
        Drone d = loadDrone(DeployedDroneState.newBuilder()
            .putCargoHold("UNOBTANIUM", 5).putCargoHold("HEMATITE", -4));

        assertEquals(0, d.getTotalCargoCount());
        assertEquals(1, d.cargoHold.size());
    }

    @Test
    void aRefinerySavedWithNoDetailsUsesTheDefaults() throws IOException {
        RefineryGraphState.Builder saved = RefineryGraphState.newBuilder().addNodes(RefineryNodeState.newBuilder());

        RefineryGraph g = load(SaveGame.newBuilder().putStationRefineries("ST", saved.build()))
            .stationRefineries.get("ST");
        RefineryNode node = g.nodes.getFirst();

        assertEquals(List.of(0.5f, 1, 1, RefineryNodeKind.REFINERY),
            List.of(g.baseEfficiency, g.nextNodeId, node.id, node.kind));
        assertTrue(node.filterOre == null && node.processingOre == null);
    }

    @Test
    void aFactorySavedWithNoDetailsUsesTheDefaults() throws IOException {
        FactoryGraphState.Builder saved = FactoryGraphState.newBuilder().addNodes(FactoryNodeState.newBuilder());

        FactoryGraph g = load(SaveGame.newBuilder().putStationFactories("ST", saved.build()))
            .stationFactories.get("ST");
        FactoryNode node = g.nodes.getFirst();

        assertEquals(List.of(1, 1, FactoryNodeKind.ASSEMBLER), List.of(g.nextNodeId, node.id, node.kind));
        assertTrue(node.filterItemId == null && node.blueprintId == null);
    }

    @Test
    void aStructureSavedWithoutStorageIsEmptyAndNeverOwesMaterial() throws IOException {
        PlayerStructureState.Builder saved = PlayerStructureState.newBuilder()
            .setId("PSTRUCT_1").setType("STORAGE_DEPOT").putDelivered("SUB_HULL_PLATE", -3);

        PlayerStructure ps = load(SaveGame.newBuilder().addPlayerStructures(saved)).playerStructures.getFirst();

        assertEquals(List.of(), ps.inventory.items);
        assertEquals(Map.of("SUB_HULL_PLATE", 0), ps.delivered);
    }
}
