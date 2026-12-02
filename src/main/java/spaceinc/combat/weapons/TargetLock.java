package spaceinc.combat.weapons;

import spaceinc.combat.CombatTarget;
import spaceinc.config.CombatRules;

/**
 * The target the ship's weapons are on. Locking on takes a moment; until then the
 * weapons hold their fire.
 */
public final class TargetLock {
    private CombatTarget target;
    private double progress;

    public CombatTarget target() {
        return target;
    }

    /** Starts locking onto a target, unless the weapons are already on it. */
    public void lock(CombatTarget newTarget) {
        if (newTarget == target) return;
        target = newTarget;
        progress = 0.0;
    }

    public void clear() {
        target = null;
        progress = 0.0;
    }

    /**
     * Carries on locking, and lets go of a target that has been destroyed.
     *
     * @return true in the frame the lock is made
     */
    public boolean update(double dt) {
        if (target == null) return false;
        if (target.isDestroyed()) {
            clear();
            return false;
        }
        boolean wasLocked = isLocked();
        progress += dt;
        return !wasLocked && isLocked();
    }

    /** How far the lock has got, from 0 to 1. */
    public double fraction() {
        if (target == null) return 0.0;
        return Math.min(1.0, progress / CombatRules.get().engagement().lockSeconds());
    }

    public boolean isLocked() {
        return target != null && fraction() >= 1.0;
    }

    public boolean isOn(CombatTarget candidate) {
        return candidate != null && candidate == target;
    }
}
