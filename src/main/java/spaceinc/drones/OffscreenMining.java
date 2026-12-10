package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

/**
 * One step of a mining drone's round in a system the player is not in: it flies out, mines
 * until its hold is full, then delivers to its station and goes back out. A drone that
 * delivers to the ship waits, full, for the player to come back.
 */
final class OffscreenMining {
    private OffscreenMining() {}

    /** A miner on its round, at a target that never runs out (not a wreck, strip site or well). */
    static boolean canStart(Drone d) {
        return d.type.canMine && d.targetName != null && d.takeTargetUnit == null
            && !d.targetDeposits.isEmpty() && isOnRound(d);
    }

    private static boolean isOnRound(Drone d) {
        return switch (d.state) {
            case TRANSIT_TO_TARGET, ORBIT_MINING -> true;
            case RETURN_TO_SHIP -> DroneController.isBoundForStation(d);
            default -> false;
        };
    }

    static void step(GameState s, Drone d, float dt) {
        float km = DroneController.DRONE_SPEED * d.speedFactor * dt;
        switch (d.state) {
            case TRANSIT_TO_TARGET -> {
                if (d.offscreen.fly(km)) d.state = Drone.State.ORBIT_MINING;
            }
            case ORBIT_MINING -> mine(s, d, dt);
            case RETURN_TO_SHIP -> {
                if (d.offscreen.fly(km)) deliver(s, d);
            }
            default -> { }
        }
    }

    private static void mine(GameState s, Drone d, float dt) {
        float secondsPerUnit = DroneController.secondsPerUnit(s, d);
        d.miningProgress += dt;
        while (d.miningProgress >= secondsPerUnit && !isFull(d)) {
            d.miningProgress -= secondsPerUnit;
            DroneController.extractOreUnit(s, d);
        }
        if (isFull(d)) headHome(d);
    }

    private static boolean isFull(Drone d) {
        return d.getTotalCargoCount() >= d.cargoCapacity;
    }

    private static void headHome(Drone d) {
        d.miningProgress = 0f;
        if (!DroneController.isBoundForStation(d)) {
            d.state = Drone.State.WAITING_FOR_PLAYER;
            return;
        }
        d.state = Drone.State.RETURN_TO_SHIP;
        d.offscreen.startFlight();
    }

    /** Puts the ore into the station's hangar; what does not fit stays aboard until next time. */
    private static void deliver(GameState s, Drone d) {
        ShipInventory hangar = DroneController.hangarFor(s, d);
        d.cargoHold.entrySet().removeIf(e -> e.getValue() <= 0 || hangar.addOrStack(e.getKey().item, e.getValue()));
        if (!d.cargoHold.isEmpty()) return;
        d.state = Drone.State.TRANSIT_TO_TARGET;
        d.offscreen.startFlight();
    }
}
