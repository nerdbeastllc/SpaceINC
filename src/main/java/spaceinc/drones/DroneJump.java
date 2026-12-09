package spaceinc.drones;

import spaceinc.combat.allies.DroneOrder;
import spaceinc.config.DroneCombatRules;
import spaceinc.game.GameState;

/**
 * Drones that can warp go through system jumps with the ship and come out circling it.
 * Those defending miners stay with the miners, and a knocked-out drone stays where it fell.
 */
public final class DroneJump {
    private DroneJump() {}

    /** Brings the drones that go with the ship from the system it left to beside it in this one. */
    public static void followShip(GameState s, String leaving) {
        float radius = (float) DroneCombatRules.get().ranges().guardRadius();
        for (Drone d : s.deployedDrones) {
            if (!goesAlong(d, leaving)) continue;
            d.systemId = s.currentSystemId;
            d.position.set(
                s.ship.position.x + (float) Math.cos(d.orbitAngle) * radius,
                s.ship.position.y,
                s.ship.position.z + (float) Math.sin(d.orbitAngle) * radius);
            d.lastGoal.set(d.position);
            d.warping = false;
        }
    }

    /** True if the drone goes through the jump with the ship. */
    static boolean goesAlong(Drone d, String leaving) {
        return d.type.canWarp && d.systemId.equals(leaving) && d.order != DroneOrder.DEFEND_MINERS
            && !d.isKnockedOut();
    }
}
