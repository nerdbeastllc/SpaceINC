package spaceinc;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The hostile ships in the current system. They are let go when the player jumps away.
 */
final class HostileFleet {
    /** The most hostiles in a system at once. */
    static final int MAX_HOSTILES = 24;

    private final List<Hostile> hostiles = new ArrayList<>();
    private int nextId = 1;

    List<Hostile> all() {
        return Collections.unmodifiableList(hostiles);
    }

    boolean isEmpty() {
        return hostiles.isEmpty();
    }

    int nextId() {
        return nextId;
    }

    /** Brings in a hostile. @return it, or null if the system already holds the most there may be */
    Hostile spawn(HostileRules.HullSpec hull, HostileRules.AiProfile profile, Hostile.Mode mode, Vector3f at) {
        if (hostiles.size() >= MAX_HOSTILES) return null;
        Hostile h = new Hostile(new Hostile.Spec(nextId++, hull, profile, mode), at);
        hostiles.add(h);
        return h;
    }

    /** Puts back the hostiles of a loaded game. */
    void restore(List<Hostile> saved, int savedNextId) {
        hostiles.clear();
        hostiles.addAll(saved);
        int highest = saved.stream().mapToInt(h -> h.id).max().orElse(0);
        nextId = Math.max(savedNextId, highest + 1);
    }

    void clear() {
        hostiles.clear();
    }

    /** Moves every hostile on a frame, then deals with those destroyed or gone. */
    void update(GameState s, float dt) {
        for (Hostile h : List.copyOf(hostiles)) {
            HostileBrain.update(s, h, dt);
            HostileSteering.update(s, h, hostiles, dt);
            HostileGuns.update(s, h, dt);
        }
        Iterator<Hostile> it = hostiles.iterator();
        while (it.hasNext()) {
            Hostile h = it.next();
            if (h.isDestroyed()) {
                it.remove();
                HostileLoot.destroyed(s, h);
            } else if (h.departed) {
                it.remove();
                HostileLoot.departed(s, h);
            }
        }
    }
}
