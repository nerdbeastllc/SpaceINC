package spaceinc.game;

import spaceinc.config.CombatRules;
import spaceinc.config.ItemCatalog;
import spaceinc.items.ModSlotType;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.*;

class SimulationTest {
    private static final float STEP = 0.05f;

    private GameState game;

    @BeforeEach
    void newGame() {
        game = TestGames.sol();
    }

    private void run(Set<Integer> keys, int frames) {
        for (int i = 0; i < frames; i++) Simulation.frame(game, keys::contains, STEP);
    }

    @Test
    void thePlayClockCountsOnlyTimeWithTheWorldMoving() {
        run(Set.of(), 200);
        game.pauseMenuOpen = true;
        run(Set.of(), 100);

        assertEquals(10.0, game.playClock.seconds(), 0.01);
    }

    @Test
    void aHitShieldRechargesOnlyAfterTheDelay() {
        game.ship.fitting.fit(ModSlotType.SHIELD, 0, ItemCatalog.get().mods.get("MOD_SHIELD_GEN_1"));
        game.ship.hitpoints.takeHit(100.0, CombatRules.Multipliers.EVEN, game.ship.capacity());

        run(Set.of(), 60); // 3 s, inside the 4 s delay
        assertEquals(100.0, game.ship.hitpoints.shieldDamage(), 1e-6);

        run(Set.of(), 40); // 2 s more: 1 s of recharge at 8 HP a second
        assertEquals(92.0, game.ship.hitpoints.shieldDamage(), 0.5);
    }

    @Test
    void worldMovesWhileTheGameRuns() {
        Vector3f earth = new Vector3f(TestGames.planet(game, "EARTH").position);
        double oxygen = game.ship.tanks.level(ShipTanks.Tank.OXYGEN);

        run(Set.of(), 200);

        assertEquals(10.0, game.starSystem.orbitSeconds(), 0.01);
        assertTrue(TestGames.planet(game, "EARTH").position.distance(earth) > 0f);
        assertTrue(game.ship.tanks.level(ShipTanks.Tank.OXYGEN) < oxygen);
    }

    @Test
    void nothingMovesWhilePaused() {
        game.pauseMenuOpen = true;
        Vector3f ship = new Vector3f(game.ship.position);

        run(Set.of(GLFW_KEY_W), 100);

        assertEquals(0.0, game.starSystem.orbitSeconds());
        assertEquals(ship, game.ship.position);
    }

    @Test
    void movementKeysFlyTheShip() {
        Vector3f start = new Vector3f(game.ship.position);

        run(Set.of(GLFW_KEY_W), 40);

        assertTrue(game.ship.position.distance(start) > 5f);
    }

    @Test
    void shiftEngagesTheAfterburner() {
        run(Set.of(GLFW_KEY_W, GLFW_KEY_LEFT_SHIFT), 20);

        assertTrue(game.ship.isAfterburning());
    }

    @Test
    void oppositeKeysCancelOut() {
        Set<Integer> keys = Set.of(GLFW_KEY_W, GLFW_KEY_S, GLFW_KEY_A, GLFW_KEY_D);

        Vector3f move = Simulation.moveInput(game.camera, keys::contains);

        assertEquals(0f, move.length(), 0.0001f);
    }

    @Test
    void arrowKeysSteerLikeLetterKeys() {
        Vector3f letters = Simulation.moveInput(game.camera, Set.of(GLFW_KEY_W, GLFW_KEY_D)::contains);
        Vector3f arrows = Simulation.moveInput(game.camera, Set.of(GLFW_KEY_UP, GLFW_KEY_RIGHT)::contains);

        assertEquals(letters, arrows);
    }

    @Test
    void qAndETurnTheCameraEvenWhenPaused() {
        game.pauseMenuOpen = true;
        run(Set.of(), 1);
        Vector3f before = new Vector3f(game.camera.getEyePos());

        run(Set.of(GLFW_KEY_Q), 20);

        assertNotEquals(before, game.camera.getEyePos());
    }

    @Test
    void statusMessageDisappearsAfterItsTime() {
        game.setStatus("HELLO");

        run(Set.of(), 60);
        assertEquals("HELLO", game.statusMsg);
        run(Set.of(), 20);

        assertEquals("", game.statusMsg);
    }
}
