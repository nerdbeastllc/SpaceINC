package spaceinc.combat.weapons;

import spaceinc.render.fx.CombatFx;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectileTest {
    private final WeaponSpec missile = CombatDummy.weapon("MOD_MISSILE_POD");
    private final CombatDummy target = new CombatDummy(30f, 0f, 0f);

    private Projectile launched(Vector3f heading) {
        return new Projectile(missile, target, new Vector3f(), heading);
    }

    private static Projectile.Outcome flyUntilDone(Projectile p) {
        for (int i = 0; i < 2000; i++) {
            Projectile.Outcome outcome = p.step(0.02f);
            if (outcome != Projectile.Outcome.FLYING) return outcome;
        }
        return Projectile.Outcome.FLYING;
    }

    @Test
    void aMissileHomesInEvenWhenLaunchedTheWrongWay() {
        assertEquals(Projectile.Outcome.HIT, flyUntilDone(launched(new Vector3f(0f, 1f, -1f))));
    }

    @Test
    void itFliesAtItsWeaponsSpeed() {
        Projectile p = launched(new Vector3f(1f, 0f, 0f));
        p.step(0.1f);

        assertEquals(60f, p.velocity.length(), 1e-3f);
    }

    @Test
    void itBurnsOutChasingATargetTooFarAway() {
        target.position.set(10_000f, 0f, 0f);

        assertEquals(Projectile.Outcome.BURNED_OUT, flyUntilDone(launched(new Vector3f(1f, 0f, 0f))));
    }

    @Test
    void theFieldStrikesTheTargetWhenAMissileArrives() {
        ProjectileField field = new ProjectileField();
        CombatFx fx = new CombatFx(new Random(3));
        assertTrue(field.launch(launched(new Vector3f(1f, 0f, 0f))));

        for (int i = 0; i < 200 && !field.flying().isEmpty(); i++) field.update(0.02f, fx);

        assertTrue(field.flying().isEmpty());
        assertTrue(target.hitpoints.shieldDamage() > 0.0);
        assertFalse(fx.isEmpty());
    }

    @Test
    void theFieldHoldsOnlySoMany() {
        ProjectileField field = new ProjectileField();
        for (int i = 0; i < ProjectileField.MAX_PROJECTILES; i++) field.launch(launched(new Vector3f(1f, 0f, 0f)));

        assertFalse(field.launch(launched(new Vector3f(1f, 0f, 0f))));
    }
}
