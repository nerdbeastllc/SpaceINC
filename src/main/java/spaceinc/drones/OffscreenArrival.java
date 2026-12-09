package spaceinc.drones;

import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * Puts a drone that worked off-screen where its round has got to, as the player arrives in its
 * system, so that it carries on in 3D from there.
 */
final class OffscreenArrival {
    private OffscreenArrival() {}

    static void place(GameState s, Drone d) {
        Vector3f target = new Vector3f(d.resolveTargetPosition());
        Vector3f home = home(s, d);
        Vector3f stop = stopBeside(target, home, DroneController.orbitRadius(d));
        float flown = d.offscreen.flown();
        switch (d.state) {
            case TRANSIT_TO_TARGET -> d.position.set(home).lerp(stop, flown);
            case RETURN_TO_SHIP -> d.position.set(stop).lerp(home, flown);
            default -> d.position.set(stop);
        }
    }

    /** Where the drone delivers: its station, or the ship. */
    private static Vector3f home(GameState s, Drone d) {
        if (!DroneController.isBoundForStation(d)) return new Vector3f(s.ship.position);
        return new Vector3f(DroneController.resolveStationPos(s, d));
    }

    /** The point on the target's mining orbit nearest home. */
    private static Vector3f stopBeside(Vector3f target, Vector3f home, float orbitRadius) {
        Vector3f out = new Vector3f(home).sub(target);
        if (out.lengthSquared() < 1e-6f) out.set(1f, 0f, 0f);
        return out.normalize().mul(orbitRadius).add(target);
    }
}
