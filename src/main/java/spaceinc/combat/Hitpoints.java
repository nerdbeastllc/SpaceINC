package spaceinc.combat;

import spaceinc.config.CombatRules;

/**
 * The damage a ship, drone or structure has taken to its shield and hull.
 * <p>
 * Damage is kept rather than hit points left, because how much shield and hull there is
 * depends on what is fitted, which can change. Zero damage is full health, so a saved
 * game from before combat loads undamaged.
 */
public final class Hitpoints {
    private double shieldDamage;
    private double hullDamage;
    /** Seconds since the last hit; the shield waits before it recharges. */
    private double sinceHit = Double.MAX_VALUE;
    /** Hits taken since it was made; never saved, only compared from frame to frame. */
    private int hitCount;

    /** How much shield and hull there is when undamaged. */
    public record Capacity(double shield, double hull) {}

    public int hits() {
        return hitCount;
    }

    public double shieldDamage() {
        return shieldDamage;
    }

    public double hullDamage() {
        return hullDamage;
    }

    public double shield(Capacity max) {
        return Math.max(0.0, max.shield() - shieldDamage);
    }

    public double hull(Capacity max) {
        return Math.max(0.0, max.hull() - hullDamage);
    }

    public boolean isDestroyed(Capacity max) {
        return hull(max) <= 0.0;
    }

    /** Sets the damage taken, as when a game is loaded. */
    public void restore(double shieldDamage, double hullDamage) {
        this.shieldDamage = Math.max(0.0, shieldDamage);
        this.hullDamage = Math.max(0.0, hullDamage);
        sinceHit = Double.MAX_VALUE;
    }

    /**
     * Takes a hit. The shield soaks up what it can at its multiplier; what gets through
     * reaches the hull at the hull's multiplier.
     *
     * @return the hull damage the hit did
     */
    public double takeHit(double amount, CombatRules.Multipliers hits, Capacity max) {
        double passedThrough = absorb(amount, hits, max);
        double onHull = Math.min(passedThrough * hits.hull(), hull(max));
        hullDamage += onHull;
        return onHull;
    }

    /**
     * Takes a hit on the shield alone, as a shield array does for the structures it covers.
     *
     * @return the part of the hit the shield did not soak up, before any multiplier
     */
    public double absorb(double amount, CombatRules.Multipliers hits, Capacity max) {
        if (amount <= 0.0) return 0.0;
        sinceHit = 0.0;
        hitCount++;
        double onShield = amount * hits.shield();
        double absorbed = Math.min(onShield, shield(max));
        shieldDamage += absorbed;
        return (onShield - absorbed) / hits.shield();
    }

    /** Recharges the shield, once enough time has gone by since the last hit. */
    public void regenerate(double dt, double regenPerSecond, double delaySeconds) {
        if (sinceHit < Double.MAX_VALUE) sinceHit += dt;
        if (sinceHit < delaySeconds) return;
        shieldDamage = Math.max(0.0, shieldDamage - regenPerSecond * dt);
    }

    /** Mends up to this much hull. @return the hull mended */
    public double repairHull(double amount) {
        double mended = Math.min(Math.max(0.0, amount), hullDamage);
        hullDamage -= mended;
        return mended;
    }

    /** Keeps the damage within what is fitted, after a shield or plating is removed. */
    public void clampTo(Capacity max) {
        shieldDamage = Math.min(shieldDamage, max.shield());
        hullDamage = Math.min(hullDamage, max.hull());
    }
}
