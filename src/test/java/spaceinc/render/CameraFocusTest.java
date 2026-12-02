package spaceinc.render;

import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

class CameraFocusTest {
    private GameState game;
    private IsometricCamera camera;
    private CameraFocus focus;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        camera = game.camera;
        focus = game.cameraFocus;
    }

    private TargetInfo describe(String planet) {
        return game.starSystem.describe(TestGames.planet(game, planet));
    }

    private static Drone drone() {
        return new Drone(4, DroneType.fromItemId("DRONE_MINING"), "SOL", new Vector3f(3f, 0f, 4f));
    }

    /** The names seen while stepping through the focus one way for this many steps. */
    private List<String> cycle(int direction, int steps) {
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            focus.cycle(game.starSystem, direction);
            seen.add(focus.name());
        }
        return seen;
    }

    @Test
    void theCameraStartsOnTheShip() {
        assertTrue(focus.isOnShip());
        assertEquals("PLAYER CORVETTE", focus.name());
        assertEquals(game.ship.position, focus.position(game.ship));
        assertFalse(focus.isViewing(game.ship.position));
    }

    @Test
    void lookingAtAnObjectCentresAndZoomsOnIt() {
        TargetInfo jupiter = describe("JUPITER");

        focus.lookAt(jupiter);

        assertFalse(focus.isOnShip());
        assertEquals("JUPITER", focus.name());
        assertEquals(jupiter.getPosition(), focus.position(game.ship));
        assertTrue(focus.isViewing(new Vector3f(jupiter.getPosition())));
        assertEquals(jupiter.radius * 5f, camera.getZoom(), 0.001f);
    }

    @Test
    void onlyTheObjectInViewCountsAsViewed() {
        focus.lookAt(describe("JUPITER"));

        assertFalse(focus.isViewing(TestGames.planet(game, "SATURN").position));
    }

    @Test
    void goingBackToTheShipRestoresItsZoomEvenAfterSeveralObjects() {
        camera.zoom(3f);
        float shipZoom = camera.getZoom();
        focus.lookAt(describe("JUPITER"));
        focus.lookAt(describe("EARTH"));
        camera.zoom(-4f);

        focus.returnToShip();

        assertTrue(focus.isOnShip());
        assertEquals(shipZoom, camera.getZoom(), 0.001f);
    }

    @Test
    void returningToTheShipWhenAlreadyThereKeepsTheZoom() {
        camera.zoom(3f);
        float zoom = camera.getZoom();

        focus.returnToShip();

        assertEquals(zoom, camera.getZoom());
    }

    @Test
    void theCameraFollowsAMovingObject() {
        focus.lookAt(describe("EARTH"));

        game.starSystem.update(500f);

        assertEquals(TestGames.planet(game, "EARTH").position, focus.position(game.ship));
    }

    @Test
    void losingTheFollowedDroneBringsTheCameraHome() {
        Drone followed = drone();
        focus.lookAt(TargetInfo.forDrone(followed));

        focus.release(followed);

        assertTrue(focus.isOnShip());
    }

    @Test
    void losingAnotherDroneChangesNothing() {
        focus.lookAt(TargetInfo.forDrone(drone()));

        focus.release(drone());

        assertFalse(focus.isOnShip());
    }

    @Test
    void releasingADroneWhileOnTheShipChangesNothing() {
        focus.release(drone());

        assertTrue(focus.isOnShip());
    }

    @Test
    void cyclingStepsThroughTheShipStarsAndPlanetsAndRound() {
        List<String> seen = cycle(1, 11);

        assertEquals(List.of("SOL SYSTEM", "MERCURY", "VENUS", "EARTH", "MARS", "JUPITER", "SATURN", "URANUS",
            "NEPTUNE", "PLUTO & CHARON", "PLAYER CORVETTE"), seen);
    }

    @Test
    void cyclingBackwardsStartsAtTheOutermostPlanet() {
        assertEquals(List.of("PLUTO & CHARON", "NEPTUNE", "URANUS"), cycle(-1, 3));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CENTAURI", "RIGEL", "SIRIUS"})
    void everyStarOfASystemIsAStop(String id) {
        game = TestGames.in(id);
        focus = game.cameraFocus;
        List<String> stars = game.starSystem.stars.stream().map(star -> star.name).toList();

        assertEquals(stars, cycle(1, stars.size()));
    }

    @Test
    void cyclingFromSomethingNotInTheListStartsOver() {
        focus.lookAt(game.starSystem.describe(game.starSystem.marketStations.get(0)));

        assertEquals(List.of("SOL SYSTEM"), cycle(1, 1));
    }

    @Test
    void tabAndShiftTabCycleTheFocus() {
        TestUi ui = new TestUi(game);

        ui.key(GLFW_KEY_TAB);
        assertEquals("SOL SYSTEM", focus.name());
        ui.ui.handleKeyPress(GLFW_KEY_TAB, GLFW_MOD_SHIFT);

        assertTrue(focus.isOnShip());
        assertEquals("CAMERA FOCUS: PLAYER CORVETTE", game.statusMsg);
    }
}
