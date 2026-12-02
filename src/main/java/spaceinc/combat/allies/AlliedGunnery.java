package spaceinc.combat.allies;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.Gunnery;
import spaceinc.combat.weapons.Magazine;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.CombatRules;
import spaceinc.config.DroneCombatRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * Shots fired on the player's side by something other than the ship: combat drones and
 * Federation patrols. Their guns do a share of the weapon's damage, and their hits do not
 * count as the ship provoking a hostile.
 */
public final class AlliedGunnery {
    public static final Vector3f STILL = new Vector3f();

    private AlliedGunnery() {}

    /**
     * Fires the mount at the target if it is ready and in reach.
     *
     * @return true if it fired
     */
    public static boolean fire(GameState s, WeaponMount mount, DamageModel.Shooter from, Aimed at) {
        return fire(s, mount, new Loaded(from, Magazine.FREE), at);
    }

    /** A shooter and the ammunition its guns draw on. */
    public record Loaded(DamageModel.Shooter from, Magazine magazine) {}

    /** As {@link #fire(GameState, WeaponMount, DamageModel.Shooter, Aimed)}, drawing on a magazine. */
    public static boolean fire(GameState s, WeaponMount mount, Loaded shooter, Aimed at) {
        DamageModel.Shooter from = shooter.from();
        if (!mount.isReady() || !DamageModel.inRange(mount.weapon, from, at.target())) return false;
        if (!shooter.magazine().load(mount.weapon)) return false;
        mount.fire();
        shoot(s, mount.weapon, from, at);
        return true;
    }

    /** A target, and the aim of the gun firing at it. */
    public record Aimed(CombatTarget target, DroneCombatRules.Gun aim) {}

    private static void shoot(GameState s, WeaponSpec weapon, DamageModel.Shooter from, Aimed at) {
        CombatTarget target = at.target();
        Vector3f muzzle = new Vector3f(from.position());
        if (s.combat.random.nextDouble() >= DamageModel.hitChance(weapon, from, target, at.aim().accuracy())) {
            s.combat.fx.miss(weapon, muzzle, Gunnery.missPoint(target, s.combat.random));
            return;
        }
        boolean onShield = target.hitpoints().shield(target.capacity()) > 0.0;
        double damage = weapon.damage() * at.aim().damageShare() * DamageModel.blastFactor(weapon, target);
        target.hitpoints().takeHit(damage, CombatRules.get().multipliers(weapon.type()), target.capacity());
        if (target instanceof Hostile h) h.alliedHits++;
        s.combat.fx.shot(weapon, muzzle, target.position(), onShield);
    }
}
