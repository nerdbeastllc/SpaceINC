package spaceinc.world;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BodyClearanceTest {
    private GameState game;
    private StarSystem system;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        system = game.starSystem;
    }

    @Test
    void aPointInsideTheStarIsNotClear() {
        assertFalse(BodyClearance.isClear(system, new Vector3f(1f, 0f, 1f), 3f));
    }

    @Test
    void aPointInsideAPlanetIsNotClear() {
        assertFalse(BodyClearance.isClear(system, new Vector3f(TestGames.planet(game, "EARTH").position), 1f));
    }

    @Test
    void aPointInsideAMoonIsNotClear() {
        StarSystem.Moon luna = TestGames.planet(game, "EARTH").moons.get(0);

        assertFalse(BodyClearance.isClear(system, new Vector3f(luna.position), 1f));
    }

    @Test
    void aPointOutsideEverythingIsClearAndStaysPut() {
        Vector3f far = new Vector3f(0f, 0f, 118f * StarSystemConfig.distanceScale());
        Vector3f before = new Vector3f(far);

        BodyClearance.pushOut(system, far, 3f);

        assertEquals(before, far);
    }

    @Test
    void aPointInsideTheStarIsMovedOutOfIt() {
        Vector3f pos = new Vector3f(2f, 0f, 1f);

        BodyClearance.pushOut(system, pos, 3f);

        assertTrue(BodyClearance.isClear(system, pos, 3f));
    }

    @Test
    void aPointAtTheExactCentreIsStillMovedOut() {
        Vector3f pos = new Vector3f(system.stars.get(0).position);

        BodyClearance.pushOut(system, pos, 3f);

        assertTrue(BodyClearance.isClear(system, pos, 3f));
    }

    @Test
    void aPointInsideAPlanetIsMovedOutAlongTheLineFromItsCentre() {
        StarSystem.Planet jupiter = TestGames.planet(game, "JUPITER");
        Vector3f pos = new Vector3f(jupiter.position).add(1f, 0f, 0f);

        BodyClearance.pushOut(system, pos, 2f);

        assertTrue(BodyClearance.isClear(system, pos, 2f));
        assertEquals(jupiter.position.z, pos.z, 1e-3f);
        assertTrue(pos.x > jupiter.position.x);
    }

    @Test
    void aPointInsideAMoonIsMovedOutOfIt() {
        StarSystem.Moon europa = TestGames.planet(game, "JUPITER").moons.get(1);
        Vector3f pos = new Vector3f(europa.position);

        BodyClearance.pushOut(system, pos, 2f);

        assertTrue(BodyClearance.isClear(system, pos, 2f));
    }
}
