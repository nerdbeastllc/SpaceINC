package spaceinc.combat.weapons;

import spaceinc.render.fx.CombatFx;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GunneryTest {
    private final Random random = new Random(11);
    private final CombatFx fx = new CombatFx(random);
    private final ProjectileField projectiles = new ProjectileField();
    private final CombatDummy target = new CombatDummy(20f, 0f, 0f);

    private Gunnery.Battery battery(double accuracy) {
        DamageModel.Shooter from = new DamageModel.Shooter(new Vector3f(), new Vector3f());
        return new Gunnery.Battery(from, accuracy, random, fx);
    }

    private static WeaponMount ready(String id) {
        return new WeaponMount(CombatDummy.weapon(id), 0.0);
    }

    @Test
    void aReadyGunInRangeFiresAndWaits() {
        WeaponMount pulse = ready("MOD_PULSE_LASER");

        assertEquals(1, Gunnery.fire(List.of(pulse), battery(1.0), target, projectiles));
        assertFalse(pulse.isReady());
        assertTrue(target.hitpoints.shieldDamage() > 0.0);
        assertFalse(fx.streaks().isEmpty());
    }

    @Test
    void aGunOutOfRangeHoldsItsFire() {
        target.position.set(60f, 0f, 0f);
        WeaponMount pulse = ready("MOD_PULSE_LASER");

        assertEquals(0, Gunnery.fire(List.of(pulse), battery(1.0), target, projectiles));
        assertTrue(pulse.isReady());
    }

    @Test
    void missilesAreLaunchedNotLanded() {
        assertEquals(1, Gunnery.fire(List.of(ready("MOD_MISSILE_POD")), battery(1.0), target, projectiles));

        assertEquals(1, projectiles.flying().size());
        assertEquals(0.0, target.hitpoints.shieldDamage());
    }

    @Test
    void aMissDoesNoDamage() {
        target.velocity.set(0f, 0f, 1000f);
        Random unlucky = new Random() {
            @Override
            public double nextDouble() {
                return 0.99;
            }
        };
        DamageModel.Shooter from = new DamageModel.Shooter(new Vector3f(), new Vector3f());

        Gunnery.fire(List.of(ready("MOD_RAILGUN")), new Gunnery.Battery(from, 0.9, unlucky, fx), target, projectiles);

        assertEquals(0.0, target.hitpoints.shieldDamage());
        assertFalse(fx.streaks().isEmpty());
    }

    @Test
    void nothingIsFiredAtADestroyedTarget() {
        target.hitpoints.restore(CombatDummy.CAPACITY.shield(), CombatDummy.CAPACITY.hull());

        assertEquals(0, Gunnery.fire(List.of(ready("MOD_PULSE_LASER")), battery(1.0), target, projectiles));
    }

    @Test
    void aMissFliesPastNearTheTarget() {
        Vector3f past = Gunnery.missPoint(target, random);

        assertTrue(past.distance(target.position) < 10f);
    }
}
