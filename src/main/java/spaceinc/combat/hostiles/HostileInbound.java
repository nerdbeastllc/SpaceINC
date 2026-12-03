package spaceinc.combat.hostiles;

import spaceinc.game.GameState;
import spaceinc.world.BodyClearance;

import org.joml.Vector3f;

/**
 * A hostile warping in from a jump gate or deep space. It heads straight for its prey, or
 * for where it was sent if it has none, and drops out of warp a little way off to close in
 * at its own speed and fight.
 */
final class HostileInbound {
    /** Km a second an inbound hostile warps at. */
    static final float WARP_SPEED = 300f;
    /** Km from its target at which it drops out of warp. */
    static final float DROP_OUT_KM = 150f;

    private HostileInbound() {}

    static void fly(GameState s, Hostile h, float dt) {
        Vector3f off = destination(s, h).sub(h.position);
        off.y *= 0.5f;
        float distance = off.length();
        if (distance > DROP_OUT_KM) {
            float step = Math.min(WARP_SPEED * dt, distance - DROP_OUT_KM);
            h.velocity.set(off).mul(WARP_SPEED / distance);
            h.position.fma(step / distance, off);
            BodyClearance.pushOut(s.starSystem, h.position, h.radius());
            h.yaw = (float) Math.atan2(off.x, off.z);
            distance -= step;
        }
        if (distance <= DROP_OUT_KM) dropOut(h);
    }

    /** Out of warp at its own speed, closing in, and ready to decide what to do at once. */
    static void dropOut(Hostile h) {
        float speed = h.hull.build().speed();
        if (h.velocity.lengthSquared() > speed * speed) h.velocity.normalize(speed);
        h.doing = Hostile.Doing.CHASE;
        h.inboundTo = null;
        h.thinkIn = 0.0;
    }

    /** Its prey while it has one, else where it was sent, else the player's ship. */
    static Vector3f destination(GameState s, Hostile h) {
        if (h.prey != null && !h.prey.isGone(s)) return new Vector3f(h.prey.position());
        return new Vector3f(h.inboundTo != null ? h.inboundTo : s.ship.position);
    }
}
