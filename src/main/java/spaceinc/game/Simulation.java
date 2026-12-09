package spaceinc.game;

import spaceinc.combat.CombatController;
import spaceinc.drones.DroneController;
import spaceinc.render.IsometricCamera;
import spaceinc.ship.SurvivalController;
import spaceinc.structures.FactoryController;
import spaceinc.structures.RefineryController;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.function.IntPredicate;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Moves the game on by one frame from the keys being held. It draws nothing, so it can
 * run without a window.
 */
public final class Simulation {
    /** Radians per second the camera turns while Q or E is held. */
    private static final float CAMERA_TURN = 1.5f;

    private Simulation() {}

    /**
     * One frame: the status banner counts down, the camera follows, and unless the game
     * is paused the world moves.
     *
     * @param isDown says whether the key with a GLFW code is being held
     */
    public static void frame(GameState s, IntPredicate isDown, float dt) {
        if (s.statusTimer > 0f) {
            s.statusTimer -= dt;
            if (s.statusTimer <= 0f) s.statusMsg = "";
        }
        if (isDown.test(GLFW_KEY_Q)) s.camera.orbit(-CAMERA_TURN * dt, 0f);
        if (isDown.test(GLFW_KEY_E)) s.camera.orbit(CAMERA_TURN * dt, 0f);

        if (!s.isPaused()) updateWorld(s, isDown, dt);
        StoryEvents.update(s, dt, s.isPaused());
        s.camera.update(dt, s.cameraFocus.position(s.ship), (float) s.fbWidth / s.fbHeight);
    }

    private static void updateWorld(GameState s, IntPredicate isDown, float dt) {
        Vector3f moveInput = moveInput(s.camera, isDown);
        boolean boost = isDown.test(GLFW_KEY_LEFT_SHIFT) || isDown.test(GLFW_KEY_RIGHT_SHIFT);

        s.playClock.advance(dt);
        s.starSystem.update(dt);
        s.ship.update(dt, moveInput, boost);
        s.ship.regenerateShield(dt);
        DroneController.updateDrones(s, dt);
        s.offscreenDrones.update(s, dt);
        s.discoveries.update(s, isDown.test(GLFW_KEY_V), dt);
        s.outposts.update(s, dt);
        s.settlements.update(s, dt);
        s.wells.update(s, dt);
        s.choir.update(s, dt);
        s.directive.update(s, dt);
        CombatController.update(s, dt);
        s.miningEffects.update(s, dt);
        RefineryController.updateRefineries(s, dt);
        FactoryController.updateFactories(s, dt);
        s.marketDemand.recover(dt);
        SurvivalController.update(s, dt);
        s.autosave.update(s, dt);
    }

    /** Which way the movement keys steer the ship, as seen by the camera. */
    public static Vector3f moveInput(IsometricCamera camera, IntPredicate isDown) {
        float forward = held(isDown, GLFW_KEY_W, GLFW_KEY_UP) - held(isDown, GLFW_KEY_S, GLFW_KEY_DOWN);
        float sideways = held(isDown, GLFW_KEY_D, GLFW_KEY_RIGHT) - held(isDown, GLFW_KEY_A, GLFW_KEY_LEFT);
        return new Vector3f(camera.getForwardXZ()).mul(forward)
            .add(new Vector3f(camera.getRightXZ()).mul(sideways));
    }

    /** 1 if either of a direction's two keys is held, otherwise 0. */
    private static float held(IntPredicate isDown, int letter, int arrow) {
        return isDown.test(letter) || isDown.test(arrow) ? 1f : 0f;
    }
}
