package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

class ControlsMenuTest {
    private GameState game;
    private TestUi player;

    @BeforeEach
    void openTheControls() {
        TestSandbox.empty();
        game = TestGames.sol();
        player = new TestUi(game);
        player.key(GLFW_KEY_ESCAPE);
        player.click(PauseMenu.button(game, PauseMenu.Item.CONTROLS));
    }

    @Test
    void theMenuButtonOpensTheControls() {
        assertEquals(ControlsMenu.MODE, game.menuSubMode);
    }

    @Test
    void backReturnsToTheMenu() {
        player.click(ControlsMenu.backButton(game));

        assertNull(game.menuSubMode);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void escapeReturnsToTheMenu() {
        player.key(GLFW_KEY_ESCAPE);

        assertNull(game.menuSubMode);
        assertTrue(game.pauseMenuOpen);
    }

    @Test
    void bothColumnsEndAboveTheBackButton() {
        float room = ControlsMenu.PANEL_H - 48f - ControlsMenu.COLUMNS_Y;

        for (List<ControlsMenu.Section> column : List.of(ControlsMenu.LEFT, ControlsMenu.RIGHT)) {
            assertTrue(ControlsMenu.height(column) <= room, ControlsMenu.height(column) + " > " + room);
        }
    }

    @Test
    void everyLineFitsItsColumn() {
        float actionRoom = ControlsMenu.COLUMN_W - ControlsMenu.INDENT - ControlsMenu.KEYS_W;
        for (ControlsMenu.Section section : ControlsMenu.sections()) {
            for (ControlsMenu.Binding binding : section.bindings()) {
                assertTrue(HudOverlay.textWidth(binding.keys(), ControlsMenu.TEXT) < ControlsMenu.KEYS_W, binding.keys());
                assertTrue(HudOverlay.textWidth(binding.action(), ControlsMenu.TEXT) < actionRoom, binding.action());
            }
        }
    }
}
