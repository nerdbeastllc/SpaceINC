package spaceinc.drones;

import spaceinc.config.DroneCombatRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * Flight for drones that can warp. Anything farther off than the warp's reach the drone
 * warps to, fuel free, leaving a blue trail; it drops back to its own speed close by, but
 * not while what it flies to is racing away, such as the ship under warp.
 */
public final class DroneWarp {
    /** What it flies to is racing away when it moves this many times the drone's own speed. */
    static final float RACING_SHARE = 1.5f;

    private DroneWarp() {}

    /** Flies the drone toward the goal: at its own speed, or under warp if it can and the goal is far. */
    public static void fly(GameState s, Drone d, Vector3f goal, float dt, float speed) {
        d.warping = shouldWarp(d, goal, speed * dt);
        d.lastGoal.set(goal);
        if (!d.warping) {
            DroneController.moveToward(d, goal, dt, speed);
            return;
        }
        s.combat.fx.droneTrail(d.position);
        DroneController.moveToward(d, goal, dt, (float) DroneCombatRules.get().warp().speed());
    }

    /**
     * True if the drone should be under warp this step.
     *
     * @param ownStep how far the drone goes this step at its own speed
     */
    static boolean shouldWarp(Drone d, Vector3f goal, float ownStep) {
        if (!d.type.canWarp) return false;
        DroneCombatRules.Warp warp = DroneCombatRules.get().warp();
        double distance = d.position.distance(goal);
        if (!d.warping) return distance > warp.fromKm();
        boolean racing = d.lastGoal.distance(goal) > ownStep * RACING_SHARE;
        return distance > warp.dropKm() || racing;
    }
}
