package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

/**
 * Puts a miner or builder that worked off-screen where its round has got to, as the player
 * arrives in its system, so that it carries on in 3D from there.
 */
final class OffscreenArrival {
    private OffscreenArrival() {}

    static void placeMiner(GameState s, Drone d) {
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

    /** A builder goes between its structure and the station it fetches parts from. */
    static void placeBuilder(GameState s, Drone d) {
        PlayerStructure ps = BuilderDroneController.findStructure(s, d.buildStructureId);
        if (ps == null) return;
        StarSystem.MarketStation station = OffscreenBuilding.station(s, d.supplyStationId);
        Vector3f depot = new Vector3f(station == null ? ps.position : station.position);
        Vector3f stop = stopBeside(new Vector3f(ps.position), depot, BuilderDroneController.arriveRadius(ps));
        float flown = d.offscreen.flown();
        switch (d.state) {
            case TRANSIT_TO_TARGET -> d.position.set(depot).lerp(stop, flown);
            case TRANSIT_TO_SUPPLY -> d.position.set(stop).lerp(depot, flown);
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
