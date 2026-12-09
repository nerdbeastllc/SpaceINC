package spaceinc.ui.fleet;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.OffscreenRound;
import spaceinc.drones.logistics.LogisticsKit;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.structures.PlayerStructure;
import spaceinc.testsupport.AutomationKit;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetRosterTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
    }

    private List<String> cellsOf(Drone d) {
        return FleetRoster.rows(game).stream().filter(row -> row.drone() == d).findFirst().orElseThrow().cells();
    }

    private Drone away(int id, String system) {
        Drone d = new Drone(id, DroneType.find("MINING"), system, new Vector3f());
        game.deployedDrones.add(d);
        return d;
    }

    @Test
    void dronesHereComeFirstThenBySystemAndNumber() {
        Drone vega = away(1, "VEGA");
        Drone alpha = away(4, "ALPHA_CENTAURI");
        game.nextDroneId = 6;
        Drone later = AutomationKit.drone(game, "MINING");
        game.nextDroneId = 2;
        Drone earlier = AutomationKit.drone(game, "MINING");

        List<Drone> order = FleetRoster.rows(game).stream().map(FleetRoster.Row::drone).toList();

        assertEquals(List.of(earlier, later, alpha, vega), order);
    }

    @Test
    void aRowHasACellForEveryHeading() {
        Drone miner = AutomationKit.drone(game, "MINING");

        assertEquals(FleetRoster.HEADINGS.size(), cellsOf(miner).size());
        assertEquals(List.of("#1 MINING", "IDLE", "-", "SHIP", "0/8", "100%"), cellsOf(miner));
    }

    @Test
    void aWorkingMinerShowsItsTargetDropoffAndCargo() {
        Drone miner = AutomationKit.drone(game, "MINING");
        miner.targetName = "MARS";
        miner.state = Drone.State.ORBIT_MINING;
        miner.assignDepositStation(AutomationKit.market(game));
        miner.addOre(MineralRegistry.requireOre("HEMATITE"));

        assertEquals(List.of("#1 MINING", "MINING", "MARS", AutomationKit.market(game).name, "1/8", "100%"),
            cellsOf(miner));
    }

    @Test
    void aStationDropoffWithoutANameShowsADash() {
        Drone miner = AutomationKit.drone(game, "MINING");
        miner.depositMode = Drone.DepositMode.STATION;

        assertEquals("-", cellsOf(miner).get(3));
    }

    @Test
    void aBuilderShowsItsPartsAndNoDropoff() {
        Drone builder = AutomationKit.drone(game, "BUILDER");
        builder.itemCargo.put("SUB_HULL_PLATE", 4);

        assertEquals(List.of("#1 BUILDER", "IDLE", "-", "-", "4/6", "100%"), cellsOf(builder));
    }

    @Test
    void aFetchingHaulerShowsWhereFromAndHowFullItIs() {
        PlayerStructure factory = LogisticsKit.plateFactory(game, 20f);
        PlayerStructure depot = LogisticsKit.depot(game, 40f, 0, 0);
        Drone hauler = LogisticsKit.hauler(game, factory);
        hauler.state = Drone.State.TRANSIT_TO_PICKUP;
        hauler.pickupSiteId = depot.id;
        hauler.itemCargo.put("SUB_HULL_PLATE", 10);

        assertEquals(List.of("#1 LOGISTICS", "FETCHING", "ORBITAL FACTORY", "FROM ORBITAL STORAGE DEPOT", "35%", "100%"),
            cellsOf(hauler));
    }

    @Test
    void aHaulerHoldingGoodsBesideTheShipHasNoRoom() {
        Drone hauler = AutomationKit.drone(game, "LOGISTICS");
        hauler.itemCargo.put("EL_FE", 3);

        assertEquals("NO ROOM", FleetRoster.status(hauler));
    }

    @Test
    void aCombatDroneShowsItsOrderButNeitherDropoffNorCargo() {
        Drone fighter = AutomationKit.drone(game, "COMBAT");

        assertEquals(List.of("#1 COMBAT", "IDLE", "GUARD SHIP", "-", "-", "100%"), cellsOf(fighter));
    }

    @Test
    void aDroneInAnotherSystemIsMarkedAway() {
        Drone d = away(3, "VEGA");

        FleetRoster.Row row = FleetRoster.rows(game).get(0);

        assertFalse(row.here());
        assertEquals("AWAY", row.cells().get(1));
        assertEquals("IN " + game.galaxyMap.findById("VEGA").name, cellsOf(d).get(2));
    }

    @Test
    void aMinerWorkingInAnotherSystemShowsItsWorkThere() {
        Drone d = away(3, "VEGA");
        d.state = Drone.State.ORBIT_MINING;
        d.targetName = "VEGA II";
        d.offscreen = new OffscreenRound(80f, 0f);
        d.addOre(MineralRegistry.requireOre("HEMATITE"));

        List<String> cells = cellsOf(d);

        assertEquals("MINING", cells.get(1));
        assertEquals("IN " + game.galaxyMap.findById("VEGA").name + " · VEGA II", cells.get(2));
        assertEquals("1/8", cells.get(4));
    }

    @Test
    void aShipBoundMinerAwayWaitsForThePlayer() {
        Drone d = away(3, "VEGA");
        d.state = Drone.State.WAITING_FOR_PLAYER;
        d.targetName = "VEGA II";

        assertEquals("WAITING", cellsOf(d).get(1));
    }

    @Test
    void aBuilderWorkingInAnotherSystemShowsItsWorkThere() {
        Drone d = new Drone(3, DroneType.find("BUILDER"), "VEGA", new Vector3f());
        game.deployedDrones.add(d);
        d.state = Drone.State.ORBIT_BUILDING;
        d.targetName = "ORBITAL STORAGE DEPOT";
        d.offscreen = new OffscreenRound(80f, 0f);

        assertEquals(List.of("BUILDING", "IN " + game.galaxyMap.findById("VEGA").name + " · ORBITAL STORAGE DEPOT"),
            cellsOf(d).subList(1, 3));
    }

    @Test
    void anAwayRepairDroneWithNothingToMendIsMarkedAway() {
        Drone d = new Drone(3, DroneType.find("REPAIR"), "VEGA", new Vector3f());
        game.deployedDrones.add(d);
        d.offscreen = new OffscreenRound(0f, 0f);

        assertEquals("AWAY", cellsOf(d).get(1));
    }

    @Test
    void aDroneThatCannotWorkAwayIsStillMarkedAway() {
        Drone d = away(3, "VEGA");
        d.state = Drone.State.ORBIT_BUILDING;
        d.targetName = "VEGA II";

        assertEquals(List.of("AWAY", "IN " + game.galaxyMap.findById("VEGA").name), cellsOf(d).subList(1, 3));
    }

    @ParameterizedTest
    @CsvSource({
        "FOLLOW_SHIP,    false, ,     IDLE,       true",
        "FOLLOW_SHIP,    true,  ,     NO ROOM,    false",
        "FOLLOW_SHIP,    false, MARS, FOLLOWING,  false",
        "RETURN_TO_SHIP, false, ,     DELIVERING, false",
        "RECALLING,      true,  ,     RECALLING,  false",
        "ORBIT_BUILDING, false, ,     BUILDING,   false",
    })
    void theStatusSaysWhatTheDroneIsDoing(Drone.State state, boolean laden, String target, String status,
                                          boolean idle) {
        Drone d = AutomationKit.drone(game, "MINING");
        d.state = state;
        d.targetName = target;
        if (laden) d.addOre(MineralRegistry.requireOre("HEMATITE"));

        assertEquals(status, FleetRoster.status(d));
        assertEquals(idle, FleetRoster.isIdle(d));
    }

    @Test
    void thereAreNoRowsWithoutDrones() {
        assertTrue(FleetRoster.rows(game).isEmpty());
    }
}
