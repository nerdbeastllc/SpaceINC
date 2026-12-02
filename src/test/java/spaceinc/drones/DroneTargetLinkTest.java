package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How DroneController finds a drone's target again by name, as after a jump or a load,
 * and what it does with drones left in another system.
 */
class DroneTargetLinkTest {
    private GameState game;
    private Drone miner;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        miner = AutomationKit.drone(game, "MINING");
    }

    private void relink(String targetName) {
        miner.targetName = targetName;
        miner.state = Drone.State.TRANSIT_TO_TARGET;
        DroneController.updateDrones(game, AutomationKit.STEP);
    }

    private void assertLinkedTo(Vector3f body, float radius) {
        assertNotNull(miner.targetPosSupplier);
        assertEquals(body, miner.resolveTargetPosition());
        assertEquals(radius, miner.targetRadius);
        assertTrue(!miner.targetDeposits.isEmpty());
    }

    @Test
    void findsAStarAgain() {
        StarSystem.StarBody sun = game.starSystem.stars.get(0);

        relink(sun.name);

        assertLinkedTo(sun.position, sun.starType.radius);
    }

    @Test
    void findsAPlanetAgain() {
        StarSystem.Planet mars = TestGames.planet(game, "MARS");

        relink("MARS");

        assertLinkedTo(mars.position, mars.radius);
    }

    @Test
    void findsAMoonAgain() {
        StarSystem.Moon luna = TestGames.planet(game, "EARTH").moons.get(0);

        relink(luna.name);

        assertLinkedTo(luna.position, luna.radius);
    }

    @Test
    void findsAnAsteroidAgainByItsNumber() {
        TargetInfo asteroid = game.asteroidField.getTargetInfo(11, game.starSystem::orbitTime);

        relink(asteroid.name);

        assertNotNull(miner.targetPosSupplier);
        assertTrue(miner.resolveTargetPosition().distance(asteroid.getPosition()) < 0.01f);
    }

    @ParameterizedTest
    @ValueSource(strings = {"NOWHERE", "ROCK #0", "ROCK #999999", "ROCK #FIRST"})
    void aTargetThatCannotBeFoundStaysUnlinked(String name) {
        relink(name);

        assertNull(miner.targetPosSupplier);
        assertEquals(name, miner.targetName);
    }

    @Test
    void asteroidsCannotBeFoundBeforeTheFieldExists() {
        game.asteroidField = null;

        relink("ROCK #0001");

        assertNull(miner.targetPosSupplier);
    }

    private Drone away(Drone.State state, Drone.DepositMode mode) {
        Drone d = new Drone(9, DroneType.find("MINING"), "VEGA", new Vector3f(1f, 1f, 1f));
        d.state = state;
        d.depositMode = mode;
        game.deployedDrones.add(d);
        return d;
    }

    @Test
    void aDroneBringingOreToAShipThatLeftWaitsForIt() {
        Drone d = away(Drone.State.RETURN_TO_SHIP, Drone.DepositMode.PLAYER_SHIP);

        AutomationKit.fly(game, 2);

        assertEquals(Drone.State.WAITING_FOR_PLAYER, d.state);
        assertEquals(new Vector3f(1f, 1f, 1f), d.position);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ORBIT_MINING", "TRANSIT_TO_TARGET", "RECALLING"})
    void otherDronesLeftBehindStayAsTheyWere(String state) {
        Drone d = away(Drone.State.valueOf(state), Drone.DepositMode.PLAYER_SHIP);

        AutomationKit.fly(game, 2);

        assertEquals(Drone.State.valueOf(state), d.state);
        assertEquals(new Vector3f(1f, 1f, 1f), d.position);
    }

    @Test
    void aStationRunInAnotherSystemIsNotInterrupted() {
        Drone d = away(Drone.State.RETURN_TO_SHIP, Drone.DepositMode.STATION);

        AutomationKit.fly(game, 1);

        assertEquals(Drone.State.RETURN_TO_SHIP, d.state);
    }
}
