package spaceinc.ui;

import spaceinc.combat.Wreck;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class CombatPickingTest {
    private final GameState s = TestGames.sol();

    private Vector3f towards(Vector3f from, Vector3f to) {
        return new Vector3f(to).sub(from).normalize();
    }

    @Test
    void clickingTheHulkPicksIt() {
        s.combat.hulk.update(s, 0.1f);
        Vector3f eye = new Vector3f(s.combat.hulk.position()).add(0f, 0f, 40f);

        TargetInfo picked = CombatPicking.pick(s, eye, towards(eye, s.combat.hulk.position()));

        assertSame(s.combat.hulk, picked.combatTarget);
    }

    @Test
    void aWreckInFrontOfTheHulkIsPickedFirst() {
        s.combat.hulk.update(s, 0.1f);
        Vector3f hulk = s.combat.hulk.position();
        Vector3f eye = new Vector3f(hulk).add(0f, 0f, 40f);
        Wreck wreck = s.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(hulk).add(0f, 0f, 20f), "DRONE HULK"), 5, 0.0);

        TargetInfo picked = CombatPicking.pick(s, eye, towards(eye, hulk));

        assertEquals(wreck.name, picked.name);
    }

    @Test
    void clickingEmptySpacePicksNothing() {
        assertNull(CombatPicking.pick(s, new Vector3f(0f, 500f, 0f), new Vector3f(0f, 1f, 0f)));
    }
}
