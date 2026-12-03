package spaceinc.combat.hostiles;

import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.game.GameState;

import org.joml.Vector3f;

import java.util.Random;

/**
 * A hostile's weapons: while it is attacking, each ready gun in reach fires at its prey,
 * hitting with its tier's accuracy and doing its tier's share of the damage.
 */
final class HostileGuns {
    private HostileGuns() {}

    /** @return how many shots were fired */
    static int update(GameState s, Hostile h, double dt) {
        for (WeaponMount mount : h.mounts) mount.tick(dt);
        if (h.doing != Hostile.Doing.ATTACK || h.prey == null || h.prey.isGone(s)) return 0;
        DamageModel.Shooter from = new DamageModel.Shooter(h.position, h.velocity);
        int shots = 0;
        for (WeaponMount mount : h.mounts) {
            if (!mount.isReady() || !DamageModel.inRange(mount.weapon, from, h.prey)) continue;
            mount.fire();
            shots++;
            shoot(s, h, mount.weapon, from);
        }
        return shots;
    }

    private static void shoot(GameState s, Hostile h, WeaponSpec weapon, DamageModel.Shooter from) {
        Random random = s.combat.random;
        Vector3f muzzle = new Vector3f(h.position);
        double chance = DamageModel.hitChance(weapon, from, h.prey, h.profile.aim().accuracy());
        if (random.nextDouble() >= chance) {
            s.combat.fx.hostileMiss(weapon, muzzle, missPoint(h.prey, random));
            return;
        }
        double damage = weapon.damage() * h.profile.aim().damageShare() * DamageModel.blastFactor(weapon, h.prey);
        boolean onShield = h.prey.takeHit(s, h, new Prey.Strike(weapon, damage));
        s.combat.fx.hostileShot(weapon, muzzle, h.prey.position(), onShield);
    }

    private static Vector3f missPoint(Prey prey, Random random) {
        Vector3f off = new Vector3f(random.nextFloat() - 0.5f, 0f, random.nextFloat() - 0.5f);
        if (off.lengthSquared() < 1e-6f) off.set(1f, 0f, 0f);
        return off.normalize(prey.radius() * 2f + 1f).add(prey.position());
    }
}
