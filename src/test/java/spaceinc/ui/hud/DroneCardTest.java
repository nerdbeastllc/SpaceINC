package spaceinc.ui.hud;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.AutomationKit;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DroneCardTest {
    /** The middle of each button, measured from the panel's top left corner. */
    private static final float RECALL = 92f;
    private static final float SELECT = 238f;
    private static final float FLEET = 386f;
    private static final float BUTTON_Y = 127f;

    private final HudOverlay.Pos panel = new HudOverlay.Pos(100f, 50f);
    private GameState game;
    private Drone drone;

    @BeforeEach
    void lockADrone() {
        game = AutomationKit.game();
        drone = AutomationKit.drone(game, "MINING");
        game.selectedTarget = TargetInfo.forDrone(drone);
    }

    private boolean click(float fromLeft, float fromTop) {
        return DroneCard.click(game, panel, panel.x + fromLeft, panel.y + fromTop);
    }

    @Test
    void recallBringsTheDroneBack() {
        assertTrue(click(RECALL, BUTTON_Y));

        assertEquals(Drone.State.RECALLING, drone.state);
    }

    @Test
    void theMiddleButtonSelectsAndDeselects() {
        click(SELECT, BUTTON_Y);
        assertTrue(game.fleet.isSelected(drone.id));

        click(SELECT, BUTTON_Y);
        assertFalse(game.fleet.isSelected(drone.id));
    }

    @Test
    void fleetCommandOpensTheWindow() {
        assertTrue(click(FLEET, BUTTON_Y));

        assertTrue(game.fleet.open);
    }

    @Test
    void aDroneThatTakesNoOrdersCannotBeSelected() {
        game.selectedTarget = TargetInfo.forDrone(
            new Drone(9, drone.type, "VEGA", new Vector3f()));

        assertFalse(click(SELECT, BUTTON_Y));

        assertFalse(game.fleet.isSelected(9));
    }

    @Test
    void clicksBesideTheButtonsDoNothing() {
        assertFalse(click(RECALL, BUTTON_Y - 40f));
        assertFalse(click(600f, BUTTON_Y));

        assertEquals(Drone.State.FOLLOW_SHIP, drone.state);
        assertFalse(game.fleet.open);
    }
}
