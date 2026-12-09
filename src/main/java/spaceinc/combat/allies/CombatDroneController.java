package spaceinc.combat.allies;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneWarp;
import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * Combat drones in a fight. On guard they circle the ship, or the mining drones, and go
 * after any raider hunting near them; with none near, they warp to any raider going after
 * the player's drones or structures anywhere in the system. Ordered to attack they go after the
 * ship's target. Told to stop, they follow the ship and hold fire. Anything far off they
 * warp to, and they hold fire under warp.
 */
public final class CombatDroneController {
    /** km a second: faster than the raiders they chase. */
    static final float SPEED = 30f;
    /** A drone in a fight circles its target at this share of its gun's range. */
    static final float HOLD_SHARE = 0.7f;
    /** Radians a second a drone moves around what it circles. */
    private static final float CIRCLE_RATE = 0.5f;

    private CombatDroneController() {}

    /** @return true if the drone spent this step guarding or fighting */
    public static boolean step(GameState s, Drone d, float dt) {
        if (!d.type.canCombat || d.state == Drone.State.RECALLING) return false;
        if (d.gun != null) d.gun.tick(dt);
        if (d.order == DroneOrder.STOP) {
            if (d.state == Drone.State.GUARDING || d.state == Drone.State.ENGAGING) d.state = Drone.State.FOLLOW_SHIP;
            return false;
        }
        CombatTarget target = CombatDroneTargets.choose(s, d);
        if (target == null) {
            d.state = Drone.State.GUARDING;
            circle(s, d, CombatDroneTargets.anchor(s, d), (float) DroneCombatRules.get().ranges().guardRadius(), dt);
            return true;
        }
        d.state = Drone.State.ENGAGING;
        WeaponSpec weapon = DroneCombatRules.get().gun().weapon();
        float hold = weapon == null ? 10f : (float) weapon.range() * HOLD_SHARE;
        circle(s, d, target.position(), hold, dt);
        if (weapon != null && !d.warping) CombatDroneGuns.fire(s, d, weapon, target);
        return true;
    }

    /** Moves the drone round a point at this distance from it, warping there if it is far off. */
    static void circle(GameState s, Drone d, Vector3f centre, float radius, float dt) {
        d.orbitAngle += dt * CIRCLE_RATE;
        Vector3f goal = new Vector3f(
            centre.x + (float) Math.cos(d.orbitAngle) * radius,
            centre.y + 0.6f,
            centre.z + (float) Math.sin(d.orbitAngle) * radius);
        DroneWarp.fly(s, d, goal, dt, SPEED);
    }
}
