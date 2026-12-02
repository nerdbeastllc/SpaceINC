package spaceinc.combat.hostiles;

import spaceinc.combat.allies.DroneDamage;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;

import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;

/**
 * A drone as hostiles see it. Each hit damages it, and lets the hostile snatch a unit of
 * any ore the drone is carrying.
 */
public record DronePrey(Drone drone) implements Prey {
    static final float SIGNATURE = 1.0f;
    static final float RADIUS = 0.8f;
    private static final Vector3f STILL = new Vector3f();

    @Override public String name() { return TargetInfo.droneName(drone); }
    @Override public Vector3f position() { return drone.position; }
    @Override public Vector3f velocity() { return STILL; }
    @Override public float signature() { return SIGNATURE; }
    @Override public float radius() { return RADIUS; }
    @Override public double healthFraction() { return ShipPrey.fraction(drone.hitpoints, drone.capacity()); }

    @Override
    public boolean isGone(GameState s) {
        return !s.deployedDrones.contains(drone) || !drone.systemId.equals(s.currentSystemId)
            || drone.isKnockedOut();
    }

    @Override
    public boolean takeHit(GameState s, Hostile by, Strike strike) {
        MineralRegistry.OreType taken = takeOneUnit(drone);
        if (taken != null) by.loot.merge(taken, 1, Integer::sum);
        if (s.combat.alert.report(name())) {
            s.setStatus(s.combat.alert.message() + (taken != null ? ": SCAVENGERS ARE STEALING ITS ORE" : ""));
        }
        return DroneDamage.takeHit(s, drone, strike);
    }

    /** Takes one unit of whatever ore the drone carries. @return the ore taken, or null if the hold is empty */
    static MineralRegistry.OreType takeOneUnit(Drone drone) {
        Iterator<Map.Entry<MineralRegistry.OreType, Integer>> it = drone.cargoHold.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<MineralRegistry.OreType, Integer> entry = it.next();
            if (entry.getValue() > 1) {
                entry.setValue(entry.getValue() - 1);
                return entry.getKey();
            }
            it.remove();
            if (entry.getValue() == 1) return entry.getKey();
        }
        return null;
    }
}
