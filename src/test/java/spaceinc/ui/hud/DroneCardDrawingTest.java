package spaceinc.ui.hud;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.opengl.GL11.*;

/** What DroneCard draws on the info panel of a locked drone. */
@GraphicsTest
class DroneCardDrawingTest {
    /** The info panel's top left corner. */
    private static final int PANEL_X = TestGames.WIDTH - 590 - 18;
    private static final int PANEL_Y = 18;
    /** A spot inside each button, clear of its lettering, measured from the panel. */
    private static final int RECALL = 18;
    private static final int SELECT = 182;
    private static final int FLEET = 310;

    private GameState game;
    private Drone drone;

    @BeforeEach
    void lockADrone() {
        game = AutomationKit.game();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        drone = AutomationKit.drone(game, "MINING");
        game.selectedTarget = TargetInfo.forDrone(drone);
    }

    private BufferedImage drawn() {
        glViewport(0, 0, TestGames.WIDTH, TestGames.HEIGHT);
        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        new HudOverlay().render(game, 60);
        return Graphics.capture(TestGames.WIDTH, TestGames.HEIGHT);
    }

    private static int fill(BufferedImage picture, int fromLeft) {
        return picture.getRGB(PANEL_X + fromLeft, PANEL_Y + 114 + 22);
    }

    private static int red(int rgb) {
        return rgb >> 16 & 255;
    }

    private static int blue(int rgb) {
        return rgb & 255;
    }

    /** The lines giving the drone's state and cargo. */
    private static int[] report(BufferedImage picture) {
        return picture.getRGB(PANEL_X + 14, PANEL_Y + 76, 480, 32, null, 0, 480);
    }

    @Test
    void theRecallButtonIsRedAndTheOthersAreBlue() {
        BufferedImage picture = drawn();

        assertTrue(red(fill(picture, RECALL)) > blue(fill(picture, RECALL)));
        assertTrue(blue(fill(picture, SELECT)) > red(fill(picture, SELECT)));
        assertEquals(fill(picture, SELECT), fill(picture, FLEET));
    }

    @Test
    void aDroneThatTakesNoOrdersHasNoSelectButton() {
        int offered = fill(drawn(), SELECT);

        drone.state = Drone.State.RECALLING;

        assertNotEquals(offered, fill(drawn(), SELECT));
    }

    @Test
    void thePanelReportsWhatTheDroneIsDoing() {
        int[] idle = report(drawn());
        drone.targetName = "MARS";
        drone.state = Drone.State.TRANSIT_TO_TARGET;

        assertTrue(!java.util.Arrays.equals(idle, report(drawn())));
    }
}
