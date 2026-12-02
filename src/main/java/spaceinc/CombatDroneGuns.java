package spaceinc;

import org.joml.Vector3f;

/**
 * A combat drone's gun: a smaller version of a ship's weapon, doing a share of its damage.
 */
final class CombatDroneGuns {
    private static final Vector3f STILL = new Vector3f();

    private CombatDroneGuns() {}

    /** @return true if the drone fired */
    static boolean fire(GameState s, Drone d, WeaponSpec weapon, CombatTarget target) {
        if (d.gun == null || d.gun.weapon != weapon) d.gun = new WeaponMount(weapon, weapon.cooldown() * (d.id % 3) / 3.0);
        DamageModel.Shooter from = new DamageModel.Shooter(d.position, STILL);
        if (!d.gun.isReady() || !DamageModel.inRange(weapon, from, target)) return false;
        d.gun.fire();
        shoot(s, weapon, from, target);
        return true;
    }

    private static void shoot(GameState s, WeaponSpec weapon, DamageModel.Shooter from, CombatTarget target) {
        DroneCombatRules.Gun gun = DroneCombatRules.get().gun();
        Vector3f muzzle = new Vector3f(from.position());
        if (s.combat.random.nextDouble() >= DamageModel.hitChance(weapon, from, target, gun.accuracy())) {
            s.combat.fx.miss(weapon, muzzle, Gunnery.missPoint(target, s.combat.random));
            return;
        }
        boolean onShield = target.hitpoints().shield(target.capacity()) > 0.0;
        double damage = weapon.damage() * gun.damageShare() * DamageModel.blastFactor(weapon, target);
        target.hitpoints().takeHit(damage, CombatRules.get().multipliers(weapon.type()), target.capacity());
        if (target instanceof Hostile h) h.droneHits++;
        s.combat.fx.shot(weapon, muzzle, target.position(), onShield);
    }
}
