package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

class EscapeClosesWindowsTest {
    private final GameState s = TestGames.sol();
    private final TestUi ui = new TestUi(s);

    @Test
    void escapeClosesOneWindowAtATimeBeforeTheMenu() {
        s.inventoryOpen = true;
        s.fittingOpen = true;

        ui.key(GLFW_KEY_ESCAPE);
        assertFalse(s.fittingOpen);
        assertTrue(s.inventoryOpen);
        assertFalse(s.pauseMenuOpen);

        ui.key(GLFW_KEY_ESCAPE);
        assertFalse(s.inventoryOpen);
        assertFalse(s.pauseMenuOpen);

        ui.key(GLFW_KEY_ESCAPE);
        assertTrue(s.pauseMenuOpen);
    }

    @Test
    void escapeClosesTheFleetAndBuildWindows() {
        s.fleet.open = true;
        s.buildMenuOpen = true;

        ui.key(GLFW_KEY_ESCAPE);
        ui.key(GLFW_KEY_ESCAPE);

        assertFalse(s.buildMenuOpen);
        assertFalse(s.fleet.open);
        assertFalse(s.pauseMenuOpen);
    }

    @Test
    void withNoWindowOpenEscapeOpensTheMenu() {
        ui.key(GLFW_KEY_ESCAPE);

        assertTrue(s.pauseMenuOpen);
    }

    @Test
    void escapeClosesTheMenuItOpened() {
        s.inventoryOpen = true;
        s.pauseMenuOpen = true;

        ui.key(GLFW_KEY_ESCAPE);

        assertFalse(s.pauseMenuOpen);
        assertTrue(s.inventoryOpen);
    }
}
