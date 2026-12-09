package spaceinc.drones;

import spaceinc.game.GameState;

import java.util.List;

/**
 * Keeps drones at work in systems the player is not in, with no 3D scene: once a second each
 * moves its round on (see {@link OffscreenWork}). Jumping hands drones over: those left behind
 * that can work alone start a round, and those in the system arrived in rejoin the scene.
 */
public final class OffscreenDrones {
    /** Seconds between steps of the off-screen rounds. */
    public static final float TICK_SECONDS = 1f;

    private float sinceTick;

    public void update(GameState s, float dt) {
        sinceTick += dt;
        while (sinceTick >= TICK_SECONDS) {
            sinceTick -= TICK_SECONDS;
            tick(s);
        }
    }

    private static void tick(GameState s) {
        for (Drone d : List.copyOf(s.deployedDrones)) {
            if (d.offscreen != null && !d.systemId.equals(s.currentSystemId)) {
                OffscreenWork.of(d).step(s, d, TICK_SECONDS);
            }
        }
    }

    /** Starts a round for each drone in a system the player has just left that can work there alone. */
    public static void leave(GameState s, String systemId) {
        if (systemId == null || systemId.equals(s.currentSystemId)) return;
        for (Drone d : s.deployedDrones) {
            if (d.systemId.equals(systemId) && d.offscreen == null) start(s, d);
        }
    }

    private static void start(GameState s, Drone d) {
        OffscreenWork work = OffscreenWork.of(d);
        if (work.canStart(d)) d.offscreen = work.start(s, d);
    }

    /** Puts each drone that worked off-screen in the system just arrived in back into the scene. */
    public static void arrive(GameState s) {
        for (Drone d : s.deployedDrones) {
            if (d.offscreen == null || !d.systemId.equals(s.currentSystemId)) continue;
            OffscreenWork.of(d).rejoin(s, d);
            d.offscreen = null;
        }
    }
}
