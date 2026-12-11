package spaceinc.ui.fleet;

import spaceinc.drones.Drone;
import spaceinc.drones.logistics.LogisticsKit;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.AutomationKit;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetChoicesTest {
    private GameState game;
    private Drone miner;
    private Drone builder;

    @BeforeEach
    void newFleet() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
        builder = AutomationKit.drone(game, "BUILDER");
    }

    private List<String> labels(FleetState.Page page) {
        game.fleet.show(page);
        return FleetChoices.of(game).stream().map(FleetChoices.Choice::label).toList();
    }

    private FleetChoices.Choice choice(FleetState.Page page, String label) {
        game.fleet.show(page);
        return FleetChoices.of(game).stream().filter(c -> c.label().equals(label)).findFirst()
            .orElseThrow(() -> new AssertionError("Not offered: " + label));
    }

    private TargetInfo lockedRock() {
        TargetInfo rock = AutomationKit.rock("ROCK #1", new Vector3f(), List.of(
            AutomationKit.deposit("HEMATITE", 60), AutomationKit.deposit("QUARTZ", 40)));
        game.selectedTarget = rock;
        return rock;
    }

    @Test
    void haulersAreOfferedTheFactoriesAndDepotsHere() {
        Drone hauler = AutomationKit.drone(game, "LOGISTICS");
        game.fleet.toggleSelected(hauler.id);
        PlayerStructure factory = LogisticsKit.plateFactory(game, 20f);
        LogisticsKit.depot(game, 40f, 0, 0);

        FleetChoices.Choice choice = choice(FleetState.Page.TARGETS, "ORBITAL FACTORY");
        List<String> offered = labels(FleetState.Page.TARGETS);

        assertEquals("SUPPLY - 2 REQUEST(S)", choice.detail());
        assertTrue(offered.contains("SOL FABRICATION YARD"));
        assertTrue(offered.contains("ORBITAL STORAGE DEPOT"));
        assertFalse(offered.contains("MARS"));
        choice.order().run();
        assertEquals(factory.id, hauler.logisticsSiteId);
    }

    @Test
    void theDroneListOffersNoChoices() {
        assertEquals(List.of(), labels(FleetState.Page.ROSTER));
    }

    @Test
    void minersAreOfferedSalvageThenEveryBodyWithOre() {
        game.fleet.toggleSelected(miner.id);

        List<String> offered = labels(FleetState.Page.TARGETS);

        assertEquals("SALVAGE WRECKS", offered.get(0));
        assertEquals(game.starSystem.stars.get(0).name, offered.get(1));
        assertTrue(offered.containsAll(List.of("MARS", "EARTH", "LUNA")));
        assertFalse(offered.contains(AutomationKit.market(game).name));
    }

    @Test
    void salvageWrecksSetsTheMinersSalvaging() {
        game.fleet.toggleSelected(miner.id);

        FleetChoices.Choice salvage = choice(FleetState.Page.TARGETS, "SALVAGE WRECKS");
        salvage.order().run();

        assertEquals("NEAREST WRECK, THEN THE NEXT - NONE YET", salvage.detail());
        assertTrue(miner.salvaging);
    }

    @Test
    void theLockedTargetComesFirstWithItsOre() {
        TargetInfo rock = lockedRock();

        FleetChoices.Choice first = choice(FleetState.Page.TARGETS, "LOCKED: ROCK #1");
        first.order().run();

        assertEquals(first.label(), FleetChoices.of(game).get(0).label());
        assertEquals("HEMATITE, QUARTZ", first.detail());
        assertEquals(rock.name, miner.targetName);
    }

    @Test
    void aLockedTargetWithoutOreIsNotOffered() {
        game.selectedTarget = game.starSystem.describe(AutomationKit.market(game));

        assertTrue(labels(FleetState.Page.TARGETS).stream().noneMatch(l -> l.startsWith("LOCKED")));
    }

    @Test
    void choosingABodyAssignsIt() {
        choice(FleetState.Page.TARGETS, "MARS").order().run();

        assertEquals("MARS", miner.targetName);
    }

    @Test
    void buildersAreOfferedOnlyTheirConstructionSites() {
        PlayerStructure depot = AutomationKit.structure(game, StructureType.STORAGE_DEPOT, 30f);
        AutomationKit.structure(game, StructureType.ORBITAL_FACTORY, 60f).proto = false;
        game.playerStructures.add(new PlayerStructure("P", "VEGA", StructureType.SHIELD_ARRAY, new Vector3f()));
        depot.deliver("SUB_STRUCTURAL_BEAM", 45);
        lockedRock();
        game.fleet.toggleSelected(builder.id);

        List<String> offered = labels(FleetState.Page.TARGETS);

        assertEquals(List.of("ORBITAL STORAGE DEPOT"), offered);
        assertEquals("BUILD - 25% DONE", FleetChoices.of(game).get(0).detail());
    }

    @Test
    void choosingAConstructionSiteAssignsTheBuilders() {
        PlayerStructure depot = AutomationKit.structure(game, StructureType.STORAGE_DEPOT, 30f);

        choice(FleetState.Page.TARGETS, "ORBITAL STORAGE DEPOT").order().run();

        assertEquals(depot.id, builder.buildStructureId);
    }

    @Test
    void dropoffsAreTheShipAndEveryStation() {
        List<String> expected = new java.util.ArrayList<>(List.of("PLAYER CORVETTE"));
        game.starSystem.marketStations.forEach(station -> expected.add(station.name));

        assertEquals(expected, labels(FleetState.Page.DROPOFFS));
    }

    @Test
    void choosingADropoffSetsIt() {
        StarSystem.MarketStation station = AutomationKit.market(game);

        choice(FleetState.Page.DROPOFFS, station.name).order().run();
        assertEquals(station.id, miner.depositStationId);

        choice(FleetState.Page.DROPOFFS, "PLAYER CORVETTE").order().run();
        assertEquals(Drone.DepositMode.PLAYER_SHIP, miner.depositMode);
    }
}
