package spaceinc.combat.hostiles;

import spaceinc.config.CombatRules;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The hostile ships in the current system. They are let go when the player jumps away.
 */
public final class HostileFleet {
    /** The most hostiles in a system at once. */
    static final int MAX_HOSTILES = 24;

    private final List<Hostile> hostiles = new ArrayList<>();
    private int nextId = 1;
    /** The squads the hostiles here came in. */
    final HostileSquads squads = new HostileSquads();

    public List<Hostile> all() {
        return Collections.unmodifiableList(hostiles);
    }

    public boolean isEmpty() {
        return hostiles.isEmpty();
    }

    public int nextId() {
        return nextId;
    }

    /** Brings in a hostile. @return it, or null if the system already holds the most there may be */
    public Hostile spawn(HostileRules.HullSpec hull, HostileRules.AiProfile profile, Hostile.Mode mode, Vector3f at) {
        if (hostiles.size() >= MAX_HOSTILES) return null;
        Hostile h = new Hostile(new Hostile.Spec(nextId++, hull, profile, mode), at);
        hostiles.add(h);
        return h;
    }

    /** Puts back the hostiles of a loaded game. */
    public void restore(List<Hostile> saved, int savedNextId) {
        hostiles.clear();
        hostiles.addAll(saved);
        int highest = saved.stream().mapToInt(h -> h.id).max().orElse(0);
        nextId = Math.max(savedNextId, highest + 1);
        squads.restore(saved.stream().mapToInt(h -> h.squad).max().orElse(0));
    }

    public void clear() {
        hostiles.clear();
        squads.clear();
    }

    /** The squad's leader: its first ship still fighting, or else its first ship; null if none is left. */
    Hostile leader(int squad) {
        Hostile first = null;
        for (Hostile h : hostiles) {
            if (h.squad != squad || h.isDestroyed()) continue;
            if (h.isThreat()) return h;
            if (first == null) first = h;
        }
        return first;
    }

    /** Moves every hostile on a frame, then deals with those destroyed or gone. */
    public void update(GameState s, float dt) {
        FrontierRules.Tactics tactics = FrontierRules.get().tactics();
        for (Hostile h : List.copyOf(hostiles)) {
            h.hitpoints.regenerate(dt, h.capacity().shield() * tactics.shieldRegen(), CombatRules.get().shieldRegenDelay());
            HostileBrain.update(s, h, dt);
            HostileSteering.update(s, h, hostiles, dt);
            HostileTrail.emit(s, h, dt);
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
        squads.reinforce(s, aliveBySquad());
    }

    private Map<Integer, Integer> aliveBySquad() {
        Map<Integer, Integer> alive = new HashMap<>();
        for (Hostile h : hostiles) alive.merge(h.squad, 1, Integer::sum);
        return alive;
    }
}
