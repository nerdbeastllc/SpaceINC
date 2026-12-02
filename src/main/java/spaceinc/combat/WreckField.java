package spaceinc.combat;

import spaceinc.config.CombatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.game.GameState;
import spaceinc.render.RayPick;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every wreck in every system, until it is stripped or drifts away.
 */
public final class WreckField {
    private final List<Wreck> wrecks = new ArrayList<>();
    private int nextId = 1;

    public List<Wreck> all() {
        return Collections.unmodifiableList(wrecks);
    }

    public int nextId() {
        return nextId;
    }

    public List<Wreck> inSystem(String systemId) {
        return wrecks.stream().filter(w -> w.systemId.equals(systemId)).toList();
    }

    /** Leaves a wreck with this much salvage, which stays for the configured time. */
    public Wreck leave(Wreck.Site site, int salvage, double playSeconds) {
        double stays = CombatRules.get().engagement().wreckMinutes() * 60.0;
        Wreck wreck = new Wreck(nextId++, site, salvage, playSeconds + stays);
        wrecks.add(wreck);
        return wreck;
    }

    /** Puts back the wrecks of a loaded game. */
    public void restore(List<Wreck> saved, int savedNextId) {
        wrecks.clear();
        wrecks.addAll(saved);
        int highest = saved.stream().mapToInt(w -> w.id).max().orElse(0);
        nextId = Math.max(savedNextId, highest + 1);
    }

    /** Drops wrecks that are stripped bare or have drifted away. */
    void update(double playSeconds) {
        wrecks.removeIf(w -> w.isGone(playSeconds));
    }

    Wreck find(String systemId, String name) {
        for (Wreck w : wrecks) {
            if (w.systemId.equals(systemId) && w.name.equals(name)) return w;
        }
        return null;
    }

    /** The nearest wreck here that the ray passes through, or null. */
    public Wreck pick(String systemId, Vector3f rayOrigin, Vector3f rayDir) {
        Wreck best = null;
        float bestT = Float.MAX_VALUE;
        for (Wreck w : inSystem(systemId)) {
            float t = RayPick.distanceAlong(w.position, Wreck.RADIUS, rayOrigin, rayDir);
            if (t < bestT) {
                bestT = t;
                best = w;
            }
        }
        return best;
    }

    /**
     * Links a drone that was mining a wreck back to it, as after a jump or a load. A drone
     * whose wreck is gone stops its job.
     *
     * @return true if the drone was mining a wreck
     */
    public static boolean relink(GameState s, Drone d) {
        if (d.targetName == null || !d.targetName.startsWith(Wreck.NAME_PREFIX)) return false;
        Wreck wreck = s.combat.wrecks.find(d.systemId, d.targetName);
        if (wreck == null) {
            DroneController.stopMining(d);
            return true;
        }
        d.targetRadius = Wreck.RADIUS;
        d.targetDeposits = wreck.deposits();
        d.targetPosSupplier = () -> wreck.position;
        d.takeTargetUnit = wreck::takeUnit;
        d.lastTargetPos.set(wreck.position);
        return true;
    }
}
