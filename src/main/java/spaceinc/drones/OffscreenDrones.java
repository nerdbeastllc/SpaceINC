package spaceinc.drones;

import spaceinc.game.GameState;

/**
 * Keeps mining drones at work in systems the player is not in, with no 3D scene: once a second
 * each moves its round on (see {@link OffscreenMining}). Jumping hands drones over: those left
 * behind start a round, and those in the system arrived in are put back into the scene.
 * Targets that run out (wrecks, strip sites, wells) are not mined off-screen.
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
        for (Drone d : s.deployedDrones) {
            if (d.offscreen != null && !d.systemId.equals(s.currentSystemId)) {
                OffscreenMining.step(s, d, TICK_SECONDS);
            }
        }
    }

    /** Starts a round for each drone in a system the player has just left that can work there alone. */
    public static void leave(GameState s, String systemId) {
        if (systemId == null || systemId.equals(s.currentSystemId)) return;
        for (Drone d : s.deployedDrones) {
            if (d.systemId.equals(systemId) && needsRound(d)) d.offscreen = OffscreenRound.of(d);
        }
    }

    /** Puts each drone that worked off-screen in the system just arrived in back into the scene. */
    public static void arrive(GameState s) {
        for (Drone d : s.deployedDrones) {
            if (d.offscreen == null || !d.systemId.equals(s.currentSystemId)) continue;
            DroneController.ensureTargetLinked(s, d);
            OffscreenArrival.place(s, d);
            d.offscreen = null;
        }
    }

    private static boolean needsRound(Drone d) {
        return d.offscreen == null && canWorkAway(d);
    }

    /** A miner on its round, at a target that never runs out. */
    static boolean canWorkAway(Drone d) {
        return d.type.canMine && d.targetName != null && d.takeTargetUnit == null
            && !d.targetDeposits.isEmpty() && isOnRound(d);
    }

    private static boolean isOnRound(Drone d) {
        return switch (d.state) {
            case TRANSIT_TO_TARGET, ORBIT_MINING -> true;
            case RETURN_TO_SHIP -> DroneController.isBoundForStation(d);
            default -> false;
        };
    }
}
