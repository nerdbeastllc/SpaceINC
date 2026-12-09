package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mining drones keep working in a system the player has jumped out of, and rejoin the scene on return. */
class OffscreenDronesTest {
    private static final String AWAY = "ALDEBARAN";

    private GameState game;
    private Drone miner;
    private StarSystem.Planet mars;
    private StarSystem.MarketStation station;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
        mars = TestGames.planet(game, "MARS");
        station = AutomationKit.market(game);
        miner.assignMiningTarget(new TargetInfo("MARS", "PLANET",
            List.of(AutomationKit.deposit("HEMATITE", 100)), "UNCLAIMED", mars.radius, () -> mars.position));
    }

    private void jump(String systemId) {
        game.jumpToSystem(game.galaxyMap.findById(systemId));
    }

    /** Lets the away rounds run, a second at a time, until the condition holds; false if it never does. */
    private boolean secondsUntil(int limit, BooleanSupplier done) {
        for (int i = 0; i < limit && !done.getAsBoolean(); i++) game.offscreenDrones.update(game, 1f);
        return done.getAsBoolean();
    }

    private int hematiteIn(ShipInventory inv) {
        return TestGames.count(inv, "ORE_HEMATITE");
    }

    @Test
    void aMinerLeftBehindStartsARound() {
        jump(AWAY);

        assertNotNull(miner.offscreen);
        assertTrue(miner.offscreen.kmLeft() > 0f);
    }

    @Test
    void aStationBoundMinerDeliversToItsHangarWhileThePlayerIsAway() {
        miner.assignDepositStation(station);
        jump(AWAY);

        boolean delivered = secondsUntil(3600, () -> hematiteIn(game.getHangarFor(station)) > 0);

        assertTrue(delivered);
        assertEquals(miner.cargoCapacity, hematiteIn(game.getHangarFor(station)));
    }

    @Test
    void afterDeliveringTheMinerGoesBackOutForMore() {
        miner.assignDepositStation(station);
        jump(AWAY);
        secondsUntil(3600, () -> hematiteIn(game.getHangarFor(station)) > 0);

        boolean again = secondsUntil(3600, () -> hematiteIn(game.getHangarFor(station)) > miner.cargoCapacity);

        assertTrue(again);
    }

    @Test
    void aShipBoundMinerFillsItsHoldAndWaits() {
        jump(AWAY);

        boolean waiting = secondsUntil(3600, () -> miner.state == Drone.State.WAITING_FOR_PLAYER);

        assertTrue(waiting);
        assertEquals(miner.cargoCapacity, miner.getTotalCargoCount());
    }

    @Test
    void roundsMoveOnOnlyOnceASecond() {
        jump(AWAY);
        float left = miner.offscreen.kmLeft();

        game.offscreenDrones.update(game, 0.5f);
        float afterHalf = miner.offscreen.kmLeft();
        game.offscreenDrones.update(game, 0.5f);

        assertEquals(left, afterHalf);
        assertEquals(left - DroneController.DRONE_SPEED, miner.offscreen.kmLeft(), 1e-3f);
    }

    @Test
    void aMinerAtATargetThatRunsOutStaysPut() {
        miner.takeTargetUnit = () -> true;
        jump(AWAY);

        assertNull(miner.offscreen);
    }

    @Test
    void aDroneWithNoMiningJobStaysPut() {
        miner.clearJob();
        miner.state = Drone.State.FOLLOW_SHIP;
        jump(AWAY);

        assertNull(miner.offscreen);
    }

    @Test
    void comingBackPutsTheMinerBackIntoTheScene() {
        jump(AWAY);
        secondsUntil(3600, () -> miner.state == Drone.State.ORBIT_MINING);

        jump("SOL");

        Vector3f marsNow = TestGames.planet(game, "MARS").position;
        assertNull(miner.offscreen);
        assertNotNull(miner.targetPosSupplier);
        assertEquals(DroneController.orbitRadius(miner), miner.position.distance(marsNow), 0.01f);
    }

    @Test
    void aMinerComingBackFromTheStationIsPartWayThere() {
        miner.assignDepositStation(station);
        jump(AWAY);
        secondsUntil(3600, () -> miner.state == Drone.State.RETURN_TO_SHIP);
        game.offscreenDrones.update(game, 1f);

        jump("SOL");

        Vector3f stationAt = AutomationKit.market(game).position;
        Vector3f marsNow = TestGames.planet(game, "MARS").position;
        float trip = marsNow.distance(stationAt);
        assertTrue(miner.position.distance(stationAt) < trip);
        assertTrue(miner.position.distance(marsNow) < trip);
    }

    @Test
    void theMinerCarriesOnInTheSceneAfterwards() {
        jump(AWAY);
        secondsUntil(3600, () -> miner.state == Drone.State.ORBIT_MINING);
        jump("SOL");
        int before = miner.getTotalCargoCount();

        boolean mined = AutomationKit.flyUntil(game, 30, () -> miner.getTotalCargoCount() > before);

        assertTrue(mined);
    }

    @Test
    void dronesInTheCurrentSystemAreLeftToTheScene() {
        miner.offscreen = new OffscreenRound(100f, 100f);

        game.offscreenDrones.update(game, 5f);

        assertEquals(100f, miner.offscreen.kmLeft());
    }

    @Test
    void oreMinedAwayMatchesTheTargetsMix() {
        miner.targetDeposits = List.of(AutomationKit.deposit("HEMATITE", 50), AutomationKit.deposit("QUARTZ", 50));
        jump(AWAY);

        secondsUntil(3600, () -> miner.state == Drone.State.WAITING_FOR_PLAYER);

        int quartz = miner.cargoHold.getOrDefault(MineralRegistry.requireOre("QUARTZ"), 0);
        assertEquals(miner.cargoCapacity / 2, quartz);
    }
}
