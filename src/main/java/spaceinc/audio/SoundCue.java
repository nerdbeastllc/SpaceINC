package spaceinc.audio;

import spaceinc.combat.weapons.DamageType;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.render.fx.CombatFx;

/**
 * The combat sounds the game plays. Each names a file in the "sounds" block of
 * config/items.yaml, so the placeholder sounds can be replaced without code changes.
 */
public enum SoundCue {
    LASER, CANNON, RAILGUN, MISSILE, SHIELD_HIT, HULL_HIT, EXPLOSION, INTERCEPT, ALARM, CHOIR, DATA_BURST;

    /** The sound a weapon makes when it fires. */
    public static SoundCue ofWeapon(WeaponSpec weapon) {
        if (weapon.isGuided()) return MISSILE;
        if (weapon.type() == DamageType.ENERGY) return LASER;
        return CombatFx.ShotLook.of(weapon) == CombatFx.ShotLook.RAIL ? RAILGUN : CANNON;
    }
}
