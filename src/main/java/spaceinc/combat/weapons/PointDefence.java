package spaceinc.combat.weapons;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.DefenceRules;
import spaceinc.ship.Ship;

import java.util.Random;

/**
 * Shooting missiles and torpedoes down before they hit. The player's ship gets the chance
 * of its fitted point defence mods, up to a cap; some hostile hulls have their own against
 * the player's missiles.
 */
public final class PointDefence {
    /** The mod stat that is a point defence mod's chance to shoot a missile down. */
    static final String STAT = "pointDefence";

    private PointDefence() {}

    /** The ship's chance to shoot down an incoming missile or torpedo. */
    public static double shipChance(Ship ship) {
        return Math.min(DefenceRules.get().pointDefence().most(), ship.fitting.sumStat(STAT));
    }

    /** A hostile's chance to shoot down one of the player's missiles. */
    static double hostileChance(CombatTarget target) {
        return target instanceof Hostile h ? DefenceRules.get().pointDefence().ofHull(h.hull.key()) : 0.0;
    }

    /** True if a guided weapon's shot is shot down by defences with this chance. */
    public static boolean intercepts(WeaponSpec weapon, double chance, Random random) {
        return weapon.isGuided() && chance > 0.0 && random.nextDouble() < chance;
    }
}
