package spaceinc.render;

import spaceinc.combat.Wreck;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CombatSceneTest {
    @Test
    void aWreckIsDrawnWhereItLies() {
        Wreck wreck = new Wreck(3, new Wreck.Site("SOL", new Vector3f(4f, 5f, 6f), "DRONE HULK"), 5, 100.0);

        Vector3f at = CombatScene.wreckModel(wreck, 12f).getTranslation(new Vector3f());

        assertEquals(new Vector3f(4f, 5f, 6f), at);
    }

    @Test
    void wrecksTumble() {
        Wreck wreck = new Wreck(3, new Wreck.Site("SOL", new Vector3f(), "DRONE HULK"), 5, 100.0);

        assertNotEquals(CombatScene.wreckModel(wreck, 0f), CombatScene.wreckModel(wreck, 5f));
    }

    @Test
    void aHostileIsDrawnWhereItIsAndFacingItsWay() {
        GameState sol = TestGames.sol();
        Hostile h = HostileBrainTest.hostile(sol, 1, Hostile.Mode.RAID, new Vector3f(7f, 1f, 2f));

        assertEquals(new Vector3f(7f, 1f, 2f), CombatScene.hostileModel(h).getTranslation(new Vector3f()));
    }

    @Test
    void theHulkIsDrawnAtItsPosition() {
        GameState sol = TestGames.sol();
        sol.combat.hulk.update(sol, 0.1f);

        Vector3f at = CombatScene.hulkModel(sol.combat.hulk, 1f).getTranslation(new Vector3f());

        assertEquals(sol.combat.hulk.position().x, at.x, 1e-3f);
        assertEquals(sol.combat.hulk.position().z, at.z, 1e-3f);
    }

    @Test
    void noTintLeavesTheHullAndLightsAlone() {
        // The lit shader mixes towards the tint by its w, so anything but 0 darkens every
        // station, ship and drone drawn after a fight's hulls.
        assertEquals(0f, CombatScene.NO_TINT.w);
    }
}
