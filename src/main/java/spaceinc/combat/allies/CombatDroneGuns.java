package spaceinc.combat.allies;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;

/**
 * A combat drone's gun: a smaller version of a ship's weapon, doing a share of its damage.
 */
final class CombatDroneGuns {
    private CombatDroneGuns() {}

    /** @return true if the drone fired */
    static boolean fire(GameState s, Drone d, WeaponSpec weapon, CombatTarget target) {
        if (d.gun == null || d.gun.weapon != weapon) d.gun = new WeaponMount(weapon, weapon.cooldown() * (d.id % 3) / 3.0);
        DamageModel.Shooter from = new DamageModel.Shooter(d.position, AlliedGunnery.STILL);
        return AlliedGunnery.fire(s, d.gun, from, new AlliedGunnery.Aimed(target, DroneCombatRules.get().gun()));
    }
}
