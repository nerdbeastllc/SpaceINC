package spaceinc.combat.weapons;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Mover;
import spaceinc.config.CombatRules;

import org.joml.Vector3f;

/**
 * Whether a shot hits and how hard. A target that crosses the sights faster than a gun can
 * track is hard to hit, and so is one smaller than the player's ship. A blast bigger than
 * its target spends some of its damage on empty space.
 */
public final class DamageModel {
    /** However hard the shot, it has this chance at least, and never more than the most. */
    static final double MIN_CHANCE = 0.05;
    static final double MAX_CHANCE = 0.98;

    /** Where a shot is fired from, and how fast the shooter is moving. */
    public record Shooter(Vector3f position, Vector3f velocity) {}

    private DamageModel() {}

    /**
     * How fast the target crosses the shooter's sights, in radians a second: its speed
     * across the line between them, divided by the distance.
     */
    static double angularSpeed(Shooter from, Mover target) {
        Vector3f line = new Vector3f(target.position()).sub(from.position());
        float distance = line.length();
        if (distance < 1e-4f) return 0.0;
        line.div(distance);
        Vector3f relative = new Vector3f(target.velocity()).sub(from.velocity());
        Vector3f across = relative.sub(new Vector3f(line).mul(relative.dot(line)));
        return across.length() / distance;
    }

    /** How much smaller than the player's ship the target is; 1 for anything as large or larger. */
    static double sizeFactor(Mover target) {
        return Math.min(1.0, target.signature() / Mover.SHIP_SIGNATURE);
    }

    /** The chance an instant-hit weapon hits, from 0 to 1. Guided weapons always reach their target. */
    public static double hitChance(WeaponSpec weapon, Shooter from, Mover target, double accuracy) {
        if (weapon.isGuided()) return 1.0;
        double ratio = angularSpeed(from, target) / Math.max(1e-6, weapon.tracking());
        double tracked = 1.0 / (1.0 + ratio * ratio);
        double chance = accuracy * tracked * sizeFactor(target);
        return Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, chance));
    }

    /** The share of a blast's damage a target takes: all of it unless it is smaller than the blast. */
    public static double blastFactor(WeaponSpec weapon, Mover target) {
        if (weapon.blastRadius() <= 0.0) return 1.0;
        return Math.min(1.0, target.signature() / weapon.blastRadius());
    }

    public static boolean inRange(WeaponSpec weapon, Shooter from, Mover target) {
        return from.position().distance(target.position()) <= weapon.range();
    }

    /** Lands a hit on the target. @return the hull damage it did */
    static double strike(WeaponSpec weapon, CombatTarget target) {
        double amount = weapon.damage() * blastFactor(weapon, target);
        return target.hitpoints().takeHit(amount, CombatRules.get().multipliers(weapon.type()), target.capacity());
    }
}
