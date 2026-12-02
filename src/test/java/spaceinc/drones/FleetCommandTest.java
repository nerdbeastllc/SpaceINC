package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetCommandTest {
    private GameState game;
    private Drone miner;
    private Drone second;
    private Drone builder;
    private Drone fighter;
    private Drone away;

    @BeforeEach
    void newFleet() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
        second = AutomationKit.drone(game, "MINING");
        builder = AutomationKit.drone(game, "BUILDER");
        fighter = AutomationKit.drone(game, "COMBAT");
        away = new Drone(game.nextDroneId++, DroneType.find("MINING"), "VEGA", new Vector3f());
        game.deployedDrones.add(away);
    }

    private TargetInfo luna() {
        return game.starSystem.describe(TestGames.planet(game, "EARTH").moons.get(0));
    }

    private void select(Drone... drones) {
        game.fleet.select(List.of(drones).stream().map(d -> d.id).toList());
    }

    @Test
    void dronesElsewhereOrRecallingTakeNoOrders() {
        second.state = Drone.State.RECALLING;

        assertEquals(List.of(miner, builder, fighter), FleetCommand.commandable(game));
        assertFalse(FleetCommand.isCommandable(game, away));
    }

    @Test
    void withNothingSelectedEveryDroneHereIsOrdered() {
        assertEquals(List.of(miner, second, builder, fighter), FleetCommand.ordered(game));
        assertEquals(List.of(miner, second), FleetCommand.miners(game));
        assertEquals(List.of(builder), FleetCommand.builders(game));
    }

    @Test
    void withASelectionOnlyThoseDronesAreOrdered() {
        select(second);

        assertEquals(List.of(second), FleetCommand.ordered(game));
        assertEquals(List.of(second), FleetCommand.miners(game));
        assertEquals(List.of(), FleetCommand.builders(game));
    }

    @Test
    void aSelectionOfUnavailableDronesFallsBackToEveryone() {
        select(away);

        assertEquals(List.of(), FleetCommand.selected(game));
        assertEquals(4, FleetCommand.ordered(game).size());
    }

    @Test
    void hasMinersAndBuildersIgnoresTheSelection() {
        select(fighter);

        assertTrue(FleetCommand.hasMiners(game) && FleetCommand.hasBuilders(game));
        game.deployedDrones.clear();
        assertFalse(FleetCommand.hasMiners(game) || FleetCommand.hasBuilders(game));
    }

    @Test
    void aMiningTargetGoesToTheSelectedMiners() {
        select(miner, builder);

        FleetCommand.assignMiningTarget(game, luna());

        assertEquals("LUNA", miner.targetName);
        assertFalse(second.hasJob() || builder.hasJob() || fighter.hasJob());
        assertEquals("ASSIGNED 1 MINING DRONE(S) TO LUNA", game.statusMsg);
    }

    @Test
    void aTargetWithoutOreIsRefused() {
        FleetCommand.assignMiningTarget(game, game.starSystem.describe(AutomationKit.market(game)));
        FleetCommand.assignMiningTarget(game, null);
        FleetCommand.assignMiningTarget(game, AutomationKit.rock("BARE", new Vector3f(), null));

        assertFalse(miner.hasJob());
        assertEquals("", game.statusMsg);
    }

    @Test
    void orderingNoMinersSaysNothing() {
        select(fighter);

        FleetCommand.assignMiningTarget(game, luna());
        FleetCommand.dropOffAtShip(game);
        FleetCommand.dropOffAtStation(game, AutomationKit.market(game));

        assertEquals("", game.statusMsg);
    }

    @Test
    void theDropoffCanBeSetToAStationAndBack() {
        select(miner);
        StarSystem.MarketStation station = AutomationKit.market(game);

        FleetCommand.dropOffAtStation(game, station);
        assertEquals(station.id, miner.depositStationId);
        assertEquals(Drone.DepositMode.PLAYER_SHIP, second.depositMode);

        FleetCommand.dropOffAtShip(game);
        assertEquals(Drone.DepositMode.PLAYER_SHIP, miner.depositMode);
        assertEquals("MINING DRONES (1) DROPOFF SET TO PLAYER CORVETTE", game.statusMsg);
    }

    @Test
    void aMissingStationIsIgnored() {
        FleetCommand.dropOffAtStation(game, null);

        assertEquals(Drone.DepositMode.PLAYER_SHIP, miner.depositMode);
    }

    @Test
    void stopSendsLadenMinersHomeAndTheRestToFollow() {
        FleetCommand.assignMiningTarget(game, luna());
        miner.addOre(MineralRegistry.requireOre("HEMATITE"));

        FleetCommand.stop(game);

        assertAll(
            () -> assertEquals(Drone.State.RETURN_TO_SHIP, miner.state),
            () -> assertEquals(Drone.State.FOLLOW_SHIP, second.state),
            () -> assertFalse(miner.hasJob() || second.hasJob()),
            () -> assertEquals("STOPPED 4 DRONE(S)", game.statusMsg));
    }

    @Test
    void recallBringsBackTheSelectionAndDeselectsIt() {
        select(miner, builder);

        FleetCommand.recall(game);

        assertEquals(Drone.State.RECALLING, miner.state);
        assertEquals(Drone.State.RECALLING, builder.state);
        assertEquals(Drone.State.FOLLOW_SHIP, second.state);
        assertFalse(game.fleet.isSelected(miner.id));
    }

    @Test
    void ordersWithNoDronesSayNothing() {
        game.deployedDrones.clear();

        FleetCommand.stop(game);
        FleetCommand.recall(game);
        FleetCommand.recallAll(game);

        assertEquals("", game.statusMsg);
    }

    @Test
    void oneDroneCanBeRecalled() {
        FleetCommand.recall(game, second);

        assertEquals(Drone.State.RECALLING, second.state);
        assertEquals(Drone.State.FOLLOW_SHIP, miner.state);
        assertEquals("RECALLING MINING DRONE #2", game.statusMsg);
    }

    @Test
    void aDroneElsewhereCannotBeRecalled() {
        FleetCommand.recall(game, away);
        FleetCommand.recall(game, null);

        assertEquals(Drone.State.FOLLOW_SHIP, away.state);
        assertEquals("", game.statusMsg);
    }

    @Test
    void recallAllTakesEveryDroneHereAndNoOther() {
        select(miner);

        FleetCommand.recallAll(game);

        assertTrue(List.of(miner, second, builder, fighter).stream()
            .allMatch(d -> d.state == Drone.State.RECALLING));
        assertEquals(Drone.State.FOLLOW_SHIP, away.state);
        assertEquals("RECALLING 4 DRONE(S) TO SHIP", game.statusMsg);
    }
}
