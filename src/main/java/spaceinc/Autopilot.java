package spaceinc;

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

    private TargetInfo target;
    private final Vector3f lastTargetPos = new Vector3f();
    private boolean inOrbit;
    /** Set when the ship settles into orbit, until {@link #takeArrival()} reads it. */
    private boolean arrived;

    public void engage(TargetInfo newTarget) {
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
        return inOrbit ? "ORBIT" : "AUTOPILOT";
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
        Vector3f velocity = new Vector3f(outward).mul(target.radius + ORBIT_ALTITUDE).add(center).sub(shipPos);
        float gap = velocity.length();
        noteOrbit(gap);
        if (gap > 1e-4f) {
            float braking = (float) Math.sqrt(2f * BRAKE_SHARE * brakeAccel * gap);
            velocity.mul(Math.min(APPROACH_GAIN * gap, braking) / gap);
        }

        float circling = ORBIT_SPEED * Math.max(0f, 1f - gap / ORBIT_ALTITUDE);
        velocity.add(-outward.z * circling, 0f, outward.x * circling).add(drift);
        if (velocity.length() > maxSpeed) velocity.normalize(maxSpeed);
        return velocity;
    }

    /** Records whether the ship is on the orbit track, and whether it has just got there. */
    private void noteOrbit(float gap) {
        boolean wasInOrbit = inOrbit;
        inOrbit = gap < IN_ORBIT_GAP;
        if (inOrbit && !wasInOrbit) arrived = true;
    }
}
