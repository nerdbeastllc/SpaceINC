package spaceinc.combat.weapons;

import spaceinc.render.fx.CombatFx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The missiles and torpedoes in flight in the current system.
 */
public final class ProjectileField {
    /** At most this many in flight; a launch past it is not made. */
    static final int MAX_PROJECTILES = 256;
    /** Seconds between puffs of smoke behind a projectile. */
    private static final float TRAIL_EVERY = 0.05f;

    private final List<Projectile> flying = new ArrayList<>();
    private float trailTimer;

    public List<Projectile> flying() {
        return Collections.unmodifiableList(flying);
    }

    /** @return false when too many are already in flight */
    boolean launch(Projectile projectile) {
        if (flying.size() >= MAX_PROJECTILES) return false;
        flying.add(projectile);
        return true;
    }

    public void clear() {
        flying.clear();
    }

    /** Flies every projectile on; those that reach their target strike it. */
    public void update(float dt, CombatFx fx) {
        update(dt, fx, null);
    }

    /** As {@link #update(float, CombatFx)}, with the hostiles' point defence rolled with this random. */
    public void update(float dt, CombatFx fx, java.util.Random random) {
        trailTimer += dt;
        boolean puff = trailTimer >= TRAIL_EVERY;
        if (puff) trailTimer = 0f;
        Iterator<Projectile> it = flying.iterator();
        while (it.hasNext()) {
            Projectile p = it.next();
            Projectile.Outcome outcome = p.step(dt);
            if (outcome == Projectile.Outcome.FLYING) {
                if (puff) fx.trail(p.position);
                continue;
            }
            it.remove();
            if (outcome == Projectile.Outcome.HIT) strike(p, fx, random);
        }
    }

    private static void strike(Projectile p, CombatFx fx, java.util.Random random) {
        if (random != null && PointDefence.intercepts(p.weapon, PointDefence.hostileChance(p.target), random)) {
            fx.intercept(p.position);
            return;
        }
        boolean onShield = p.target.hitpoints().shield(p.target.capacity()) > 0.0;
        DamageModel.strike(p.weapon, p.target);
        fx.explosion(p.position, (float) Math.max(0.6, p.weapon.blastRadius() * 0.15));
        fx.impact(p.position, onShield);
    }
}
