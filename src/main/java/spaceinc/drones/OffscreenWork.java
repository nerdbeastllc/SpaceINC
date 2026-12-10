package spaceinc.drones;

import spaceinc.drones.logistics.OffscreenHauling;
import spaceinc.game.GameState;

/**
 * The kinds of work a drone carries on with in a system the player is not in. Each says which
 * drones can start it, how one step of it goes, and how the drone rejoins the scene.
 */
enum OffscreenWork {
    MINING,
    BUILDING,
    REPAIRING,
    HAULING;

    /** The kind of work a drone of this type and job does. */
    static OffscreenWork of(Drone d) {
        if (d.type.canBuild && d.buildStructureId != null) return BUILDING;
        if (d.type.canHaul && d.logisticsSiteId != null) return HAULING;
        if (d.type.canRepair) return REPAIRING;
        return MINING;
    }

    /** True if the drone, as it is now, can carry on with this work alone. */
    boolean canStart(Drone d) {
        return switch (this) {
            case MINING -> OffscreenMining.canStart(d);
            case BUILDING -> OffscreenBuilding.canStart(d);
            case REPAIRING -> OffscreenRepairs.canStart(d);
            case HAULING -> OffscreenHauling.canStart(d);
        };
    }

    /** The drone's round, worked out as the player leaves its system. */
    OffscreenRound start(GameState s, Drone d) {
        return switch (this) {
            case MINING -> OffscreenRound.ofMiner(d);
            case BUILDING -> OffscreenBuilding.round(s, d);
            case REPAIRING -> new OffscreenRound(0f, 0f);
            case HAULING -> OffscreenHauling.round(s, d);
        };
    }

    void step(GameState s, Drone d, float dt) {
        switch (this) {
            case MINING -> OffscreenMining.step(s, d, dt);
            case BUILDING -> OffscreenBuilding.step(s, d, dt);
            case REPAIRING -> OffscreenRepairs.step(s, d, dt);
            case HAULING -> OffscreenHauling.step(s, d, dt);
        }
    }

    /** Puts the drone back into the scene where its round has got to. A repair drone stays where it was. */
    void rejoin(GameState s, Drone d) {
        switch (this) {
            case MINING -> {
                DroneController.ensureTargetLinked(s, d);
                OffscreenArrival.placeMiner(s, d);
            }
            case BUILDING -> OffscreenArrival.placeBuilder(s, d);
            case REPAIRING -> { }
            case HAULING -> OffscreenHauling.rejoin(s, d);
        }
    }
}
