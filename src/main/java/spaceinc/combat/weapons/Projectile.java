package spaceinc.combat.weapons;

import spaceinc.combat.CombatTarget;

import org.joml.Vector3f;

/**
 * A missile or torpedo in flight. It steers after its target and bursts when it reaches
 * it; one that runs out of fuel, or whose target is gone, burns out harmlessly.
 */
public final class Projectile {
    /** How sharply a projectile turns after its target, as a share of its speed a second. */
    private static final float STEER = 6.0f;
    /** A projectile flies this many times its weapon's range before it burns out. */
    private static final float FUEL_RANGES = 1.6f;

    final WeaponSpec weapon;
    final CombatTarget target;
    public final Vector3f position;
    final Vector3f velocity;
    private float fuelSeconds;

    /** What happened to a projectile in a step. */
    enum Outcome { FLYING, HIT, BURNED_OUT }

    Projectile(WeaponSpec weapon, CombatTarget target, Vector3f from, Vector3f heading) {
        this.weapon = weapon;
        this.target = target;
        this.position = new Vector3f(from);
        float speed = (float) weapon.projectileSpeed();
        Vector3f dir = heading.lengthSquared() > 1e-8f ? new Vector3f(heading).normalize() : new Vector3f(1f, 0f, 0f);
        this.velocity = dir.mul(speed);
        this.fuelSeconds = (float) (weapon.range() * FUEL_RANGES / speed);
    }

    Outcome step(float dt) {
        fuelSeconds -= dt;
        if (fuelSeconds <= 0f || target.isDestroyed()) return Outcome.BURNED_OUT;
        float speed = (float) weapon.projectileSpeed();
        Vector3f wanted = new Vector3f(target.position()).sub(position);
        if (wanted.length() <= target.radius() + speed * dt) return Outcome.HIT;
        wanted.normalize(speed);
        velocity.lerp(wanted, Math.min(1f, STEER * dt)).normalize(speed);
        position.fma(dt, velocity);
        return Outcome.FLYING;
    }
}
