package spaceinc.story;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Notices a miner, builder or hauler that was working and now has nothing to do, so LEDGER can
 * say so. A drone has to stay idle a moment first, so one passing between jobs is not reported,
 * and a drone just launched from the hold has not been working yet.
 */
final class IdleDrones {
    /** How long a drone stays idle before it is reported. */
    static final double SETTLE_SECONDS = 3.0;

    /** Drones seen working since they were last reported idle, by id. */
    private final Set<Integer> working = new HashSet<>();
    /** When each working drone went idle, by id. */
    private final Map<Integer, Double> idleSince = new HashMap<>();

    /** A game begins: nothing has been seen working yet. */
    void settle() {
        working.clear();
        idleSince.clear();
    }

    void notice(GameState s) {
        double now = s.playClock.seconds();
        Set<Integer> here = new HashSet<>();
        for (Drone d : s.deployedDrones) {
            if (!d.worksToOrder()) continue;
            here.add(d.id);
            if (isDueReport(d, now)) report(s, d);
        }
        working.retainAll(here);
        idleSince.keySet().retainAll(here);
    }

    private boolean isDueReport(Drone d, double now) {
        if (!d.isIdle()) {
            working.add(d.id);
            idleSince.remove(d.id);
            return false;
        }
        if (!working.contains(d.id)) return false;
        return now - idleSince.computeIfAbsent(d.id, id -> now) >= SETTLE_SECONDS;
    }

    private void report(GameState s, Drone d) {
        working.remove(d.id);
        idleSince.remove(d.id);
        String where = d.systemId.equals(s.currentSystemId) ? "" : " IN " + d.systemId;
        s.setStatus(TargetInfo.droneName(d) + where + " IS IDLE");
        StoryEvents.raise(s, StoryEvent.DRONE_IDLE, d.type.key);
    }
}
