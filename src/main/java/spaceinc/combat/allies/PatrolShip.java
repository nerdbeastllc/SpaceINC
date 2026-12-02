package spaceinc.combat.allies;

import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;

import org.joml.Vector3f;

/**
 * A Federation cutter answering raiders in the core. It hunts the nearest raider and
 * leaves when none are left; hostiles pay it no attention.
 */
public final class PatrolShip {
    /** Km from the ship past which a leaving cutter is gone. */
    static final float GONE_DISTANCE = 220f;
    /** A cutter circles its target at this share of its gun's range. */
    static final float HOLD_SHARE = 0.7f;

    public final Vector3f position;
    final Vector3f velocity = new Vector3f();
    final WeaponMount gun;
    public float yaw;
    float circle;
    boolean leaving;

    PatrolShip(Vector3f at, WeaponSpec weapon, float circle) {
        this.position = new Vector3f(at);
        this.gun = weapon == null ? null : new WeaponMount(weapon, weapon.cooldown() * circle / 6.0);
        this.circle = circle;
    }

    /** Flies a frame toward a goal at up to this speed. */
    void flyToward(Vector3f goal, float speed, float dt) {
        Vector3f delta = new Vector3f(goal).sub(position);
        float distance = delta.length();
        if (distance < 0.05f) {
            velocity.zero();
            return;
        }
        float step = Math.min(distance, speed * dt);
        velocity.set(delta).mul(speed / distance);
        position.add(delta.mul(step / distance));
        yaw = (float) Math.atan2(velocity.x, velocity.z);
    }
}
