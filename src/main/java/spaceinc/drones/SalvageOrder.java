package spaceinc.drones;

import spaceinc.combat.Wreck;
import spaceinc.game.GameState;

/**
 * Mining drones told to salvage wrecks: each strips the nearest wreck in its system, then
 * moves on to the next nearest, until it is told to do something else. With no wreck left
 * it follows the ship and goes back to work when the next fight leaves one.
 */
public final class SalvageOrder {
    private SalvageOrder() {}

    /** Sends an idle salvaging drone to the nearest wreck. @return true if it was sent */
    static boolean next(GameState s, Drone d) {
        if (!d.salvaging || d.hasJob()) return false;
        Wreck wreck = nearest(s, d);
        if (wreck == null) return false;
        d.assignMiningTarget(wreck.toTarget());
        return true;
    }

    /** The nearest wreck with salvage left in the drone's system, or null. */
    static Wreck nearest(GameState s, Drone d) {
        Wreck best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Wreck w : s.combat.wrecks.inSystem(d.systemId)) {
            float distance = w.position.distance(d.position);
            if (w.salvage() > 0 && distance < bestDistance) {
                bestDistance = distance;
                best = w;
            }
        }
        return best;
    }

    /** Puts the ordered mining drones to salvaging, starting with the wreck nearest each. */
    public static void give(GameState s) {
        java.util.List<Drone> miners = FleetCommand.miners(s);
        for (Drone d : miners) {
            d.salvaging = true;
            if (nearest(s, d) == null) continue;
            d.clearJob();
            next(s, d);
        }
        if (miners.isEmpty()) return;
        boolean any = !s.combat.wrecks.inSystem(s.currentSystemId).isEmpty();
        s.setStatus(miners.size() + " MINING DRONE(S) SALVAGING WRECKS"
            + (any ? ", NEAREST FIRST" : " - NONE HERE YET, THEY WILL START ON THE NEXT"));
    }
}
