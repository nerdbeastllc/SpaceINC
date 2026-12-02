package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;
import spaceinc.ui.inventory.InventorySortButton;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glViewport;

@GraphicsTest
class InventorySortButtonDrawingTest {
    @Test
    void theButtonIsDrawnWhereItTakesClicks() {
        GameState game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        game.inventoryOpen = true;
        UiWindow.SHIP_INVENTORY.apply(game, new WindowRect(40f, 180f, 456f, 356f));
        HudOverlay hud = new HudOverlay();

        glViewport(0, 0, TestGames.WIDTH, TestGames.HEIGHT);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        hud.render(game, 60);
        BufferedImage picture = Graphics.capture(TestGames.WIDTH, TestGames.HEIGHT);

        // Just inside the button's left edge against the bare title bar just outside it.
        WindowRect button = InventorySortButton.onShipWindow(game);
        int y = (int) (button.y() + button.height() * 0.5f);
        assertNotEquals(picture.getRGB((int) button.x() - 4, y), picture.getRGB((int) button.x() + 4, y));
    }
}
