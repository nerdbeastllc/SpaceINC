package spaceinc.ui.console;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.CombatKeys;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F9;

class RaidCommandTest {
    private final GameState s = TestGames.sol();

    private void run(String line) {
        line.chars().forEach(s.console::type);
        s.console.submit(s);
    }

    @Test
    void f9NoLongerBringsARaid() {
        assertFalse(CombatKeys.press(s, GLFW_KEY_F9));
        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void theRaidCommandNeedsCheatMode() {
        run("raid");

        assertEquals("CHEATS ARE OFF. TYPE cheatMode FIRST", s.console.lines().getLast());
        assertTrue(s.combat.hostiles.isEmpty());
    }

    @Test
    void withCheatsOnTheRaidCommandBringsARaid() {
        run("cheatMode");
        run("raid");

        assertFalse(s.combat.hostiles.isEmpty());
        assertTrue(s.console.lines().getLast().startsWith("RAID LAUNCHED ON"));
    }
}
