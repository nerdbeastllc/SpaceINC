package spaceinc.combat.allies;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * What a combat drone guards and what it shoots at.
 */
final class CombatDroneTargets {
    private CombatDroneTargets() {}

    /**
     * The target for the drone's order: the attack target while it lasts, otherwise the
     * nearest raider hunting near what the drone guards. An attack order whose target is
     * gone falls back to guarding the ship.
     */
    static CombatTarget choose(GameState s, Drone d) {
        if (d.order == DroneOrder.ATTACK_TARGET) {
            if (isPresent(s, d.attackTarget)) return d.attackTarget;
            d.order = DroneOrder.GUARD_SHIP;
            d.attackTarget = null;
        }
        return nearestHunter(s, anchor(s, d), engageReach());
    }

    /** True while the target is still here to be shot at. */
    static boolean isPresent(GameState s, CombatTarget target) {
        return target != null && s.combat.targets(s).contains(target);
    }

    /** How far from what it guards a drone goes after a raider: its circle plus its gun's reach. */
    static double engageReach() {
        DroneCombatRules rules = DroneCombatRules.get();
        WeaponSpec weapon = rules.gun().weapon();
        return rules.ranges().guardRadius() + (weapon == null ? 0.0 : weapon.range());
    }

    /** What the drone guards: the middle of the mining drones at work here, or else the ship. */
    static Vector3f anchor(GameState s, Drone d) {
        if (d.order != DroneOrder.DEFEND_MINERS) return s.ship.position;
        Vector3f sum = new Vector3f();
        int miners = 0;
        for (Drone other : s.deployedDrones) {
            if (isGuardedMiner(s, other)) {
                sum.add(other.position);
                miners++;
            }
        }
        return miners == 0 ? s.ship.position : sum.div(miners);
    }

    private static boolean isGuardedMiner(GameState s, Drone d) {
        return d.type.canMine && d.systemId.equals(s.currentSystemId) && !d.isKnockedOut()
            && d.state != Drone.State.RECALLING;
    }

    /** The nearest raider within this distance that is hunting the ship or a drone, or null. */
    static Hostile nearestHunter(GameState s, Vector3f from, double within) {
        Hostile best = null;
        double bestDistance = within;
        for (Hostile h : s.combat.hostiles.all()) {
            double distance = h.position.distance(from);
            if (isHunting(h) && distance <= bestDistance) {
                bestDistance = distance;
                best = h;
            }
        }
        return best;
    }

    private static boolean isHunting(Hostile h) {
        return h.isThreat() && (h.doing == Hostile.Doing.CHASE || h.doing == Hostile.Doing.ATTACK);
    }
}
