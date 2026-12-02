package spaceinc.combat.weapons;

import spaceinc.combat.CombatTarget;
import spaceinc.render.fx.CombatFx;

import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

/**
 * Fires a set of weapon mounts at a target: every mount that is ready and in range takes
 * its shot. Instant-hit weapons roll to hit at once; guided weapons launch a projectile.
 */
public final class Gunnery {
    /** Shots leave this far above the shooter's centre, clear of its hull. */
    private static final float MUZZLE_HEIGHT = 0.4f;

    /** What a volley is aimed with: the shooter, its accuracy, where the flashes go, and its ammunition. */
    public record Battery(DamageModel.Shooter from, double accuracy, Random random, CombatFx fx, Magazine magazine) {
        /** Guns that need no ammunition. */
        Battery(DamageModel.Shooter from, double accuracy, Random random, CombatFx fx) {
            this(from, accuracy, random, fx, Magazine.FREE);
        }
    }

    private Gunnery() {}

    /** @return how many shots were taken */
    public static int fire(List<WeaponMount> mounts, Battery battery, CombatTarget target, ProjectileField projectiles) {
        if (target == null || target.isDestroyed()) return 0;
        int shots = 0;
        for (WeaponMount mount : mounts) {
            if (!mount.isReady() || !DamageModel.inRange(mount.weapon, battery.from(), target)) continue;
            if (!battery.magazine().load(mount.weapon)) continue;
            mount.fire();
            shots++;
            if (mount.weapon.isGuided()) launch(mount.weapon, battery, target, projectiles);
            else shoot(mount.weapon, battery, target);
        }
        return shots;
    }

    private static Vector3f muzzle(DamageModel.Shooter from) {
        return new Vector3f(from.position()).add(0f, MUZZLE_HEIGHT, 0f);
    }

    private static void launch(WeaponSpec weapon, Battery battery, CombatTarget target, ProjectileField projectiles) {
        Vector3f from = muzzle(battery.from());
        Vector3f heading = new Vector3f(target.position()).sub(from).add(0f, 2f, 0f);
        if (projectiles.launch(new Projectile(weapon, target, from, heading))) battery.fx().launch(from);
    }

    private static void shoot(WeaponSpec weapon, Battery battery, CombatTarget target) {
        Vector3f from = muzzle(battery.from());
        double chance = DamageModel.hitChance(weapon, battery.from(), target, battery.accuracy());
        if (battery.random().nextDouble() >= chance) {
            battery.fx().miss(weapon, from, missPoint(target, battery.random()));
            return;
        }
        boolean onShield = target.hitpoints().shield(target.capacity()) > 0.0;
        DamageModel.strike(weapon, target);
        battery.fx().shot(weapon, from, target.position(), onShield);
    }

    /** A point beside the target, where a miss flies past. */
    public static Vector3f missPoint(CombatTarget target, Random random) {
        Vector3f off = new Vector3f(random.nextFloat() - 0.5f, (random.nextFloat() - 0.5f) * 0.5f,
            random.nextFloat() - 0.5f);
        if (off.lengthSquared() < 1e-6f) off.set(1f, 0f, 0f);
        float distance = target.radius() * (1.6f + random.nextFloat() * 1.4f) + 0.6f;
        return off.normalize(distance).add(target.position());
    }
}
