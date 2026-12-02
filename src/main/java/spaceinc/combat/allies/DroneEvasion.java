package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;

import org.joml.Vector3f;

/**
 * Mining drones are not built to fight: when a raider comes near one at work it falls
 * back to the ship, and goes back to work once no raider has been near for a while.
 */
public final class DroneEvasion {
    /** A drone counts as safe only once raiders are this much further off than the distance it runs at. */
    private static final double SAFE_MARGIN = 1.25;

    private DroneEvasion() {}

    /** @return true if the drone spent this step evading */
    public static boolean step(GameState s, Drone d, float dt) {
        if (!d.type.canMine) return false;
        DroneCombatRules.Ranges ranges = DroneCombatRules.get().ranges();
        if (d.state == Drone.State.EVADING) {
            evade(s, d, dt, ranges);
            return true;
        }
        if (!isOutWorking(d) || nearestRaider(s, d.position, ranges.evadeDistance()) == null) return false;
        d.state = Drone.State.EVADING;
        d.safeFor = 0f;
        s.setStatus("RAIDERS NEAR - " + TargetInfo.droneName(d) + " FALLING BACK TO THE SHIP");
        return true;
    }

    /** True while the drone is away from the ship on its mining job. */
    static boolean isOutWorking(Drone d) {
        return switch (d.state) {
            case TRANSIT_TO_TARGET, ORBIT_MINING -> true;
            case RETURN_TO_SHIP -> d.depositMode == Drone.DepositMode.STATION;
            default -> false;
        };
    }

    private static void evade(GameState s, Drone d, float dt, DroneCombatRules.Ranges ranges) {
        DroneController.follow(s, d, dt);
        if (nearestRaider(s, d.position, ranges.evadeDistance() * SAFE_MARGIN) != null) {
            d.safeFor = 0f;
            return;
        }
        d.safeFor += dt;
        if (d.safeFor >= ranges.safeSeconds()) resume(d);
    }

    /** Back to the job: delivering a full hold, or mining. */
    static void resume(Drone d) {
        d.safeFor = 0f;
        if (d.getTotalCargoCount() >= d.cargoCapacity) d.state = Drone.State.RETURN_TO_SHIP;
        else d.state = d.targetName != null ? Drone.State.TRANSIT_TO_TARGET : Drone.State.FOLLOW_SHIP;
    }

    /** The nearest raiding hostile within this distance, or null. */
    static Hostile nearestRaider(GameState s, Vector3f from, double within) {
        Hostile best = null;
        double bestDistance = within;
        for (Hostile h : s.combat.hostiles.all()) {
            double distance = h.position.distance(from);
            if (h.isThreat() && distance <= bestDistance) {
                bestDistance = distance;
                best = h;
            }
        }
        return best;
    }
}
