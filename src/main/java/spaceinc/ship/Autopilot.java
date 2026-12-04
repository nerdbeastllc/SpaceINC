package spaceinc.ship;

import spaceinc.drones.Drone;
import spaceinc.game.TargetInfo;

import org.joml.Vector3f;

/**
 * Flies the ship to an object in space, then circles it at a fixed height above
 * its surface, keeping pace with it as it moves.
 */
public final class Autopilot {
    /** Height of the orbit above the target's surface, in km (world units). */
    public static final float ORBIT_ALTITUDE = 15.0f;
    /** How fast the ship circles its target. */
    private static final float ORBIT_SPEED = 6.0f;
    /** How sharply the ship closes the last few km. */
    private static final float APPROACH_GAIN = 2.0f;
    /** Part of the ship's acceleration used when planning to brake, leaving some in hand. */
    private static final float BRAKE_SHARE = 0.6f;
    /** Within this distance of the orbit track the ship counts as in orbit. */
    private static final float IN_ORBIT_GAP = 1.0f;
    /** How fast the ship circles a target it is fighting, to make it harder to hit. */
    static final float COMBAT_ORBIT_SPEED = 12.0f;

    /** How the ship holds its distance from a target it is fighting. */
    public enum RangeMode {
        /** Circles the target at the range. */
        ORBIT,
        /** Holds still at the range, facing the target. */
        KEEP_AT_RANGE
    }

    private TargetInfo target;
    private final Vector3f lastTargetPos = new Vector3f();
    private boolean inOrbit;
    /** Centre-to-centre distance to hold, or 0 to orbit just above the target's surface. */
    private float holdDistance;
    private RangeMode rangeMode = RangeMode.ORBIT;
    /** Set when the ship settles into orbit, until {@link #takeArrival()} reads it. */
    private boolean arrived;

    public void engage(TargetInfo newTarget) {
        holdDistance = 0f;
        rangeMode = RangeMode.ORBIT;
        start(newTarget);
    }

    /** Flies to a target and holds this centre-to-centre distance from it, circling or still. */
    public void engageAtRange(TargetInfo newTarget, float distance, RangeMode mode) {
        holdDistance = Math.max(newTarget.radius + 1f, distance);
        rangeMode = mode;
        start(newTarget);
    }

    private void start(TargetInfo newTarget) {
        target = newTarget;
        lastTargetPos.set(newTarget.getPosition());
        inOrbit = false;
        arrived = false;
    }

    public void disengage() {
        target = null;
        inOrbit = false;
        arrived = false;
    }

    /** Stops flying to a drone that no longer exists. */
    public void release(Drone drone) {
        if (target != null && target.drone == drone) disengage();
    }

    public boolean isActive() {
        return target != null;
    }

    /** True while the ship holds its distance from a target it is fighting, circling it or keeping still. */
    public boolean isEngaging() {
        return target != null && target.combatTarget != null;
    }

    /** True while the ship is circling its target. */
    public boolean isInOrbit() {
        return target != null && inOrbit;
    }

    /** True once each time the ship has just settled into orbit around its target. */
    public boolean takeArrival() {
        boolean was = arrived;
        arrived = false;
        return was;
    }

    public String modeLabel() {
        if (target == null) return "MANUAL";
        if (!inOrbit) return "AUTOPILOT";
        return rangeMode == RangeMode.KEEP_AT_RANGE ? "KEEP RANGE" : "ORBIT";
    }

    /**
     * The velocity the ship should have now. Call once per frame while active.
     *
     * @param brakeAccel the deceleration the ship can count on when arriving
     */
    Vector3f desiredVelocity(Vector3f shipPos, float dt, float maxSpeed, float brakeAccel) {
        Vector3f center = target.getPosition();
        Vector3f drift = new Vector3f(center).sub(lastTargetPos);
        if (dt > 0f) drift.div(dt);
        lastTargetPos.set(center);
        // A drone on its way to the ship is waited for, not chased or backed away from.
        if (target.drone != null && target.drone.isHeadingToShip()) return new Vector3f();

        Vector3f outward = new Vector3f(shipPos.x - center.x, 0f, shipPos.z - center.z);
        if (outward.lengthSquared() < 1e-6f) outward.set(1f, 0f, 0f);
        outward.normalize();

        // Head for the nearest point of the orbit track, which is level with the target.
        Vector3f velocity = new Vector3f(outward).mul(trackRadius()).add(center).sub(shipPos);
        float gap = velocity.length();
        noteOrbit(gap);
        if (gap > 1e-4f) {
            float braking = (float) Math.sqrt(2f * BRAKE_SHARE * brakeAccel * gap);
            velocity.mul(Math.min(APPROACH_GAIN * gap, braking) / gap);
        }

        float circling = circlingSpeed() * Math.max(0f, 1f - gap / ORBIT_ALTITUDE);
        velocity.add(-outward.z * circling, 0f, outward.x * circling).add(drift);
        if (velocity.length() > maxSpeed) velocity.normalize(maxSpeed);
        return velocity;
    }

    /** Distance from the target's centre to the track the ship flies. */
    float trackRadius() {
        return holdDistance > 0f ? holdDistance : target.radius + ORBIT_ALTITUDE;
    }

    private float circlingSpeed() {
        if (holdDistance <= 0f) return ORBIT_SPEED;
        return rangeMode == RangeMode.ORBIT ? COMBAT_ORBIT_SPEED : 0f;
    }

    /** Records whether the ship is on the orbit track, and whether it has just got there. */
    private void noteOrbit(float gap) {
        boolean wasInOrbit = inOrbit;
        inOrbit = gap < IN_ORBIT_GAP;
        if (inOrbit && !wasInOrbit) arrived = true;
    }
}
