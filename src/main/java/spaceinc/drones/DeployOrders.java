package spaceinc.drones;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;

import java.util.List;

/**
 * Newly deployed mining drones go straight to work: on the selected rock, wreck or site if it has
 * ore, or else on the asteroid nearest the ship. Other drones just follow the ship.
 */
final class DeployOrders {
    private DeployOrders() {}

    /** @return the target the miners were sent to, or null */
    static TargetInfo assign(GameState s, List<Drone> launched) {
        if (launched.isEmpty() || !launched.getFirst().type.canMine) return null;
        TargetInfo target = target(s);
        if (target == null) return null;
        for (Drone d : launched) d.assignMiningTarget(target);
        return target;
    }

    /** The selected target if it can be mined, else the nearest asteroid, else null. */
    static TargetInfo target(GameState s) {
        TargetInfo selected = s.selectedTarget;
        if (FleetCommand.hasDeposits(selected) && !selected.isItem()) return selected;
        if (s.asteroidField == null) return null;
        int nearest = s.asteroidField.nearest(s.ship.position, s.starSystem.orbitTime());
        return nearest < 0 ? null : s.asteroidField.getTargetInfo(nearest, s.starSystem::orbitTime);
    }
}
