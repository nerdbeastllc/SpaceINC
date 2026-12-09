package spaceinc.drones;

import spaceinc.game.GameState;

/**
 * One step of a repair drone's work in a system the player is not in: it mends the nearest
 * damaged drone or finished structure there at its usual rate. Nothing is damaged while the
 * player is away, so its flights between patients are not counted.
 */
final class OffscreenRepairs {
    private OffscreenRepairs() {}

    static boolean canStart(Drone d) {
        return d.state == Drone.State.FOLLOW_SHIP || d.state == Drone.State.REPAIRING;
    }

    static void step(GameState s, Drone d, float dt) {
        if (!canStart(d)) return;
        RepairDroneController.Patient patient = RepairDroneController.nearest(s, d);
        if (patient == null) {
            d.state = Drone.State.FOLLOW_SHIP;
            return;
        }
        d.state = Drone.State.REPAIRING;
        patient.mend().applyAsDouble(patient.rate() * dt);
    }
}
