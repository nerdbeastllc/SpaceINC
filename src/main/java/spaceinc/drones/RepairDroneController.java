package spaceinc.drones;

import spaceinc.combat.allies.DroneDamage;
import spaceinc.combat.defence.StructureRepairs;
import spaceinc.config.DroneCombatRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Repair drones look after themselves. Each flies to the nearest damaged drone or finished
 * structure in its system, hovers beside it and mends its hull, then moves on to the next.
 * With nothing to mend it keeps by the ship. A disabled drone mended whole is back in
 * action, and a structure mended whole is back online. No orders are needed, though a
 * recall still brings it home.
 */
public final class RepairDroneController {
    static final float SPEED = 16f;
    /** Seconds between flickers of the beam while it mends. */
    static final float BEAM_EVERY = 0.25f;

    /**
     * Something damaged that a repair drone can mend.
     *
     * @param rate hull points a second a repair drone mends on it
     * @param mend mends this much hull and gives back how much it took
     */
    record Patient(String name, Vector3f position, float radius, double hullDamage, double rate,
                   DoubleUnaryOperator mend) {}

    private RepairDroneController() {}

    /** Returns true if the drone spent this step on repairs. */
    static boolean step(GameState s, Drone d, float dt) {
        if (d.state != Drone.State.FOLLOW_SHIP && d.state != Drone.State.REPAIRING) return false;
        Patient patient = nearest(s, d);
        if (patient == null) {
            d.state = Drone.State.FOLLOW_SHIP;
            return false;
        }
        d.state = Drone.State.REPAIRING;
        DroneCombatRules.Repair rules = DroneCombatRules.get().repair();
        float reach = patient.radius() + (float) rules.reach();
        if (d.position.distance(patient.position()) > reach) {
            DroneController.moveToward(d, beside(d, patient, reach * 0.8f), dt, SPEED);
            return true;
        }
        mend(s, d, patient, dt);
        return true;
    }

    /** A point this far from the patient, on the side the drone is coming from. */
    static Vector3f beside(Drone d, Patient patient, float distance) {
        Vector3f away = new Vector3f(d.position).sub(patient.position());
        if (away.lengthSquared() < 1e-6f) away.set(1f, 0f, 0f);
        return away.normalize(distance).add(patient.position());
    }

    private static void mend(GameState s, Drone d, Patient patient, float dt) {
        Vector3f toward = new Vector3f(patient.position()).sub(d.position);
        d.yaw = (float) Math.atan2(toward.x, toward.z);
        double mended = patient.mend().applyAsDouble(patient.rate() * dt);
        d.beamIn -= dt;
        if (d.beamIn <= 0f) {
            s.combat.fx.repairBeam(d.position, patient.position());
            d.beamIn = BEAM_EVERY;
        }
        if (mended >= patient.hullDamage()) s.setStatus(TargetInfo.droneName(d) + " REPAIRED " + patient.name());
    }

    /** The nearest drone or finished structure in the drone's system with hull to mend, or null. */
    static Patient nearest(GameState s, Drone d) {
        Patient best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Patient p : patients(s, d)) {
            float distance = p.position().distance(d.position);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = p;
            }
        }
        return best;
    }

    /** Everything in the drone's system it could mend. */
    static List<Patient> patients(GameState s, Drone d) {
        List<Patient> found = new ArrayList<>();
        for (Drone other : s.deployedDrones) {
            boolean here = other != d && other.systemId.equals(d.systemId);
            if (here && other.hitpoints.hullDamage() > 0.0) found.add(patient(other));
        }
        for (PlayerStructure ps : s.playerStructures) {
            boolean here = !ps.proto && ps.systemId.equals(d.systemId);
            if (here && ps.hitpoints.hullDamage() > 0.0) found.add(patient(ps));
        }
        return found;
    }

    private static Patient patient(Drone other) {
        return new Patient(TargetInfo.droneName(other), other.position, 0.7f, other.hitpoints.hullDamage(),
            DroneCombatRules.get().repair().droneHull(), amount -> DroneDamage.repair(other, amount));
    }

    private static Patient patient(PlayerStructure ps) {
        return new Patient(ps.type.displayName, ps.position, ps.type.radius, ps.hitpoints.hullDamage(),
            DroneCombatRules.get().repair().structureHull(), amount -> StructureRepairs.mendHull(ps, amount));
    }
}
