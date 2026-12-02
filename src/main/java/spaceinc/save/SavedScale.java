package spaceinc.save;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.BodyClearance;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * Brings a saved game made at one system scale into a game running at another: everything
 * keeps its place in proportion to the distances, and anything that would then sit inside
 * a star, planet, moon or station is moved out of it.
 */
public final class SavedScale {
    private static final float SHIP_RADIUS = 2f;
    private static final float DRONE_RADIUS = 1f;
    private static final float MIN_CHANGE = 1e-4f;

    private SavedScale() {}

    /** How much farther apart things are in this game than they were when the save was made. */
    static float ratio(SaveManager.LoadedState st) {
        return StarSystemConfig.distanceScale() / st.distanceScale;
    }

    /** Multiplies every saved position by the change of scale; returns false if there is none. */
    public static boolean rescale(SaveManager.LoadedState st) {
        float ratio = ratio(st);
        if (Math.abs(ratio - 1f) < MIN_CHANGE) return false;
        st.shipPos.mul(ratio);
        for (PlayerStructure structure : st.playerStructures) structure.position.mul(ratio);
        for (Drone drone : st.deployedDrones) {
            drone.position.mul(ratio);
            drone.lastTargetPos.mul(ratio);
            drone.depositStationPos.mul(ratio);
        }
        return true;
    }

    /** Moves the ship, drones and structures that are too near a body, in whichever system they are. */
    public static void clearOfBodies(GameState s) {
        pushOut(s.starSystem, s.ship.position, SHIP_RADIUS);
        Set<String> others = new HashSet<>();
        for (Drone drone : s.deployedDrones) {
            if (drone.systemId.equals(s.currentSystemId)) pushOut(s.starSystem, drone.position, DRONE_RADIUS);
            else others.add(drone.systemId);
        }
        for (PlayerStructure structure : s.playerStructures) {
            if (structure.systemId.equals(s.currentSystemId)) {
                pushOut(s.starSystem, structure.position, structure.type.radius);
            } else {
                others.add(structure.systemId);
            }
        }
        for (String systemId : others) clearOtherSystem(s, systemId);
    }

    /** Builds the system as it stands now, apart from the one being played, to move things out of it. */
    private static void clearOtherSystem(GameState s, String systemId) {
        GalaxyMap.SystemNode node = s.galaxyMap.findById(systemId);
        if (node == null) return;
        StarSystem scratch = new StarSystem();
        scratch.setOrbitSeconds(s.starSystem.orbitSeconds());
        scratch.loadSystem(node, s.galaxyMap);
        for (Drone drone : s.deployedDrones) {
            if (drone.systemId.equals(systemId)) pushOut(scratch, drone.position, DRONE_RADIUS);
        }
        for (PlayerStructure structure : s.playerStructures) {
            if (structure.systemId.equals(systemId)) pushOut(scratch, structure.position, structure.type.radius);
        }
        scratch.dispose();
    }

    private static void pushOut(StarSystem system, Vector3f position, float radius) {
        BodyClearance.pushOut(system, position, radius);
    }
}
