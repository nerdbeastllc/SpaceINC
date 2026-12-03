package spaceinc.combat.hostiles;

import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * The red glow hostile engines leave behind them. In warp a puff is left every frame, so
 * that an inbound hostile draws a streak across the system.
 */
final class HostileTrail {
    /** Seconds between puffs at cruising speed. */
    static final float EVERY = 0.03f;
    /** Below this speed, in km a second, the engines leave no trail. */
    static final float LEAST_SPEED = 1f;

    private HostileTrail() {}

    static void emit(GameState s, Hostile h, float dt) {
        h.trailIn -= dt;
        float speed = h.velocity.length();
        if (speed < LEAST_SPEED) return;
        boolean warping = h.doing == Hostile.Doing.INBOUND;
        if (!warping && h.trailIn > 0f) return;
        h.trailIn = EVERY;
        Vector3f behind = new Vector3f(h.velocity).mul(-h.radius() / speed).add(h.position);
        s.combat.fx.hostileTrail(behind);
    }
}
