package spaceinc.combat.weapons;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponSpecTest {
    @ParameterizedTest
    @CsvSource({
        "MOD_PULSE_LASER, ENERGY",
        "MOD_BEAM_LASER, ENERGY",
        "MOD_AUTOCANNON, KINETIC",
        "MOD_RAILGUN, KINETIC",
        "MOD_MISSILE_POD, EXPLOSIVE",
        "MOD_TORPEDO_BAY, EXPLOSIVE",
    })
    void everyWeaponIsReadWithItsDamageType(String id, DamageType type) {
        assertEquals(type, CombatDummy.weapon(id).type());
    }

    @Test
    void thePulseLaserIsReadFromTheConfig() {
        WeaponSpec pulse = CombatDummy.weapon("MOD_PULSE_LASER");

        assertEquals(24.0, pulse.damage());
        assertEquals(42.0, pulse.range());
        assertEquals(1.0 / 2.2, pulse.cooldown(), 1e-9);
        assertEquals(0.9, pulse.tracking());
        assertFalse(pulse.isGuided());
    }

    @Test
    void missilesAreGuidedAndBlast() {
        WeaponSpec missile = CombatDummy.weapon("MOD_MISSILE_POD");

        assertTrue(missile.isGuided());
        assertEquals(60.0, missile.projectileSpeed());
        assertEquals(4.0, missile.blastRadius());
    }

    @Test
    void aModThatIsNotAWeaponHasNoWeaponSpec() {
        assertNull(WeaponSpec.of(null));
    }
}
