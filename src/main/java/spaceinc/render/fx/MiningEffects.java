package spaceinc.render.fx;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * The mining effects in the current system, one for each drone that is mining there or whose
 * last particles are still flying. It is only for show and is never saved.
 */
public final class MiningEffects {
    private final Map<Integer, MiningEmitter> byDrone = new HashMap<>();
    private String systemId;

    /** Moves every effect on by one step, starting effects for drones that have begun mining. */
    public void update(GameState s, float dt) {
        // Effects belong to one system; arriving in another starts with none.
        if (!s.currentSystemId.equals(systemId)) {
            byDrone.clear();
            systemId = s.currentSystemId;
        }
        Map<Integer, Drone> here = new HashMap<>();
        for (Drone d : s.deployedDrones) {
            if (!d.systemId.equals(s.currentSystemId)) continue;
            here.put(d.id, d);
            if (MiningEmitter.isMining(d)) byDrone.computeIfAbsent(d.id, MiningEmitter::new);
        }
        byDrone.forEach((id, emitter) -> emitter.update(here.get(id), dt));
        byDrone.values().removeIf(MiningEmitter::isSpent);
    }

    Collection<MiningEmitter> emitters() {
        return Collections.unmodifiableCollection(byDrone.values());
    }

    /** The effect of one drone, or null if it has none. */
    MiningEmitter of(Drone drone) {
        return byDrone.get(drone.id);
    }
}
