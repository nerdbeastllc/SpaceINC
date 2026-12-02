package spaceinc.combat.weapons;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageModelTest {
    private static final double ACCURACY = 0.9;
    private final DamageModel.Shooter still = new DamageModel.Shooter(new Vector3f(), new Vector3f());
    private final CombatDummy target = new CombatDummy(20f, 0f, 0f);
    private final WeaponSpec pulse = CombatDummy.weapon("MOD_PULSE_LASER");

    @Test
    void aStillTargetIsHitAtTheGunsAccuracy() {
        assertEquals(0.0, DamageModel.angularSpeed(still, target), 1e-9);
        assertEquals(ACCURACY, DamageModel.hitChance(pulse, still, target, ACCURACY), 1e-9);
    }

    @Test
    void aSmallTargetIsHarderToHit() {
        target.signature = 1.5f;

        assertEquals(0.5, DamageModel.sizeFactor(target), 1e-6);
        assertEquals(ACCURACY * 0.5, DamageModel.hitChance(pulse, still, target, ACCURACY), 1e-6);
    }

    @Test
    void aTargetCrossingTheSightsFastIsHardToHit() {
        target.velocity.set(0f, 0f, 18f);

        assertEquals(0.9, DamageModel.angularSpeed(still, target), 1e-6);
        assertEquals(ACCURACY / 2.0, DamageModel.hitChance(pulse, still, target, ACCURACY), 1e-6);
    }

    @Test
    void movingStraightTowardsTheShooterDoesNotSpoilTheAim() {
        target.velocity.set(-30f, 0f, 0f);

        assertEquals(0.0, DamageModel.angularSpeed(still, target), 1e-9);
    }

    @Test
    void theChanceNeverFallsBelowTheFloor() {
        target.velocity.set(0f, 0f, 500f);

        assertEquals(DamageModel.MIN_CHANCE, DamageModel.hitChance(pulse, still, target, ACCURACY));
    }

    @Test
    void guidedWeaponsAlwaysReachTheirTarget() {
        target.velocity.set(0f, 0f, 500f);

        assertEquals(1.0, DamageModel.hitChance(CombatDummy.weapon("MOD_MISSILE_POD"), still, target, ACCURACY));
    }

    @Test
    void aTargetSmallerThanTheBlastTakesPartOfIt() {
        target.signature = 2f;

        assertEquals(0.5, DamageModel.blastFactor(CombatDummy.weapon("MOD_MISSILE_POD"), target), 1e-6);
        assertEquals(1.0, DamageModel.blastFactor(pulse, target));
    }

    @Test
    void rangeIsMeasuredToTheTargetsCentre() {
        assertTrue(DamageModel.inRange(pulse, still, target));
        target.position.set(43f, 0f, 0f);
        assertFalse(DamageModel.inRange(pulse, still, target));
    }

    @Test
    void energyStrikesTheShieldHard() {
        double hull = DamageModel.strike(pulse, target);

        assertEquals(0.0, hull);
        assertEquals(24.0 * 1.25, target.hitpoints.shieldDamage(), 1e-9);
    }
}
