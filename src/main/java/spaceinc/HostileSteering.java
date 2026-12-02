package spaceinc;

import org.joml.Vector3f;

import java.util.List;

/**
 * Flies a hostile each frame: circling its prey at its tier's range, patrolling round the
 * player's ship, or running for the edge of the system. It keeps clear of its wingmen and
 * of every planet, moon, star and station.
 */
final class HostileSteering {
    /** Km from the player's ship at which a hostile that runs has left the system. */
    static final float LEAVE_DISTANCE = 400f;
    /** Km from the ship a patrol circles at. */
    static final float PATROL_RADIUS = 120f;
    /** A sighting watches the drones from this far off. */
    static final float WATCH_RADIUS = 25f;
    /** Hostiles that fly straight in still stop at this share of their reach. */
    static final float STRAIGHT_IN_SHARE = 0.45f;
    static final float SEPARATION = 6f;
    /** Seconds to reach the wanted velocity. */
    private static final float RESPONSE = 0.8f;
    private static final float RADIAL_GAIN = 1.0f;
    /**
     * The share of the response time to look ahead when judging the distance to the circle.
     * Without it the lag in turning carries a circling ship well outside its radius.
     */
    private static final float LOOK_AHEAD = 0.7f;

    private HostileSteering() {}

    static void update(GameState s, Hostile h, List<Hostile> wing, float dt) {
        Vector3f wanted = wantedVelocity(s, h);
        wanted.add(separation(h, wing));
        float speed = h.hull.build().speed();
        if (wanted.length() > speed) wanted.normalize(speed);
        h.velocity.lerp(wanted, Math.min(1f, dt / RESPONSE));
        h.position.fma(dt, h.velocity);
        BodyClearance.pushOut(s.starSystem, h.position, h.radius());
        if (h.velocity.lengthSquared() > 1e-4f) h.yaw = (float) Math.atan2(h.velocity.x, h.velocity.z);
        if (isRunning(h) && h.position.distance(s.ship.position) > LEAVE_DISTANCE) h.departed = true;
    }

    private static boolean isRunning(Hostile h) {
        return h.doing == Hostile.Doing.FLEE || h.doing == Hostile.Doing.LEAVE;
    }

    static Vector3f wantedVelocity(GameState s, Hostile h) {
        float speed = h.hull.build().speed();
        if (isRunning(h)) return away(h.position, s.ship.position).mul(speed);
        if (h.prey == null) return circle(h, s.ship.position, PATROL_RADIUS);
        return circle(h, h.prey.position(), holdRadius(h));
    }

    /** How far from its prey it circles. */
    static float holdRadius(Hostile h) {
        if (h.mode == Hostile.Mode.SIGHTING) return WATCH_RADIUS;
        double share = h.profile.temper().holdRange();
        return (float) (h.reach() * (share > 0.0 ? share : STRAIGHT_IN_SHARE));
    }

    /** Closes to the radius and circles there, faster round when further in. */
    static Vector3f circle(Hostile h, Vector3f centre, float radius) {
        float speed = h.hull.build().speed();
        Vector3f out = new Vector3f(h.position).fma(RESPONSE * LOOK_AHEAD, h.velocity).sub(centre);
        out.y = 0f;
        float distance = out.length();
        if (distance < 1e-3f) out.set(1f, 0f, 0f);
        else out.div(distance);
        Vector3f around = new Vector3f(-out.z, 0f, out.x).mul(speed * 0.5f);
        float radial = Math.max(-speed, Math.min(speed, (radius - distance) * RADIAL_GAIN));
        Vector3f level = new Vector3f(0f, (centre.y - h.position.y) * RADIAL_GAIN, 0f);
        return around.add(out.mul(radial)).add(level);
    }

    private static Vector3f away(Vector3f from, Vector3f threat) {
        Vector3f out = new Vector3f(from).sub(threat);
        out.y = 0f;
        return out.lengthSquared() < 1e-6f ? new Vector3f(1f, 0f, 0f) : out.normalize();
    }

    /** A push away from wingmen that are too close. */
    static Vector3f separation(Hostile h, List<Hostile> wing) {
        Vector3f push = new Vector3f();
        for (Hostile other : wing) {
            if (other == h) continue;
            Vector3f off = new Vector3f(h.position).sub(other.position);
            float d = off.length();
            if (d > 1e-3f && d < SEPARATION) push.add(off.mul((SEPARATION - d) / d * 2f));
        }
        return push;
    }
}
