package spaceinc.drones;

import org.joml.Vector3f;

/**
 * How far a drone has got on its round while the player is in another system. With no 3D scene
 * there, its flights are counted in km instead of being flown.
 */
public final class OffscreenRound {
    /** Km of one flight: between its work and the station it delivers to or fetches from, or out from the ship. */
    public final float legKm;
    /** Km left of the flight the drone is on now. */
    private float kmLeft;

    public OffscreenRound(float legKm, float kmLeft) {
        this.legKm = Math.max(0f, legKm);
        this.kmLeft = Math.max(0f, kmLeft);
    }

    /** The round of a miner in the system the player is leaving, worked out from where it is. */
    static OffscreenRound ofMiner(Drone d) {
        Vector3f target = d.resolveTargetPosition();
        float toTarget = Math.max(0f, d.position.distance(target) - DroneController.orbitRadius(d));
        float leg = DroneController.isBoundForStation(d)
            ? Math.max(0f, d.depositStationPos.distance(target) - DroneController.orbitRadius(d))
            : toTarget;
        float left = switch (d.state) {
            case TRANSIT_TO_TARGET -> toTarget;
            case RETURN_TO_SHIP -> d.position.distance(d.depositStationPos);
            default -> 0f;
        };
        return new OffscreenRound(leg, left);
    }

    public float kmLeft() {
        return kmLeft;
    }

    /** Flies on some km; true once the flight is over. */
    public boolean fly(float km) {
        kmLeft = Math.max(0f, kmLeft - km);
        return kmLeft <= 0f;
    }

    /** Begins another flight of the round. */
    void startFlight() {
        kmLeft = legKm;
    }

    /** The share of the current flight already flown, from 0 to 1. */
    float flown() {
        if (legKm <= 0f) return 1f;
        return Math.clamp(1f - kmLeft / legKm, 0f, 1f);
    }
}
