package spaceinc;

import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;

/**
 * A drone as hostiles see it. Drones have no armour yet, so each hit lets the hostile
 * snatch a unit of the ore the drone is carrying.
 */
record DronePrey(Drone drone) implements Prey {
    static final float SIGNATURE = 1.0f;
    static final float RADIUS = 0.8f;
    private static final Vector3f STILL = new Vector3f();

    @Override public String name() { return TargetInfo.droneName(drone); }
    @Override public Vector3f position() { return drone.position; }
    @Override public Vector3f velocity() { return STILL; }
    @Override public float signature() { return SIGNATURE; }
    @Override public float radius() { return RADIUS; }

    @Override
    public boolean isGone(GameState s) {
        return !s.deployedDrones.contains(drone) || !drone.systemId.equals(s.currentSystemId);
    }

    @Override
    public boolean takeHit(GameState s, Hostile by, Strike strike) {
        MineralRegistry.OreType taken = takeOneUnit(drone);
        if (taken != null) by.loot.merge(taken, 1, Integer::sum);
        if (s.combat.alert.report(name())) {
            s.setStatus(s.combat.alert.message() + ": SCAVENGERS ARE STEALING ITS ORE");
        }
        return false;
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
