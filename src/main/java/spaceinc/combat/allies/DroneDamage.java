package spaceinc.combat.allies;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.hostiles.Prey;
import spaceinc.config.CombatRules;
import spaceinc.config.DroneCombatRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

/**
 * Drones taking damage: hits, shields recharging, and what happens when the hull is gone.
 * In safer systems a drone with no hull is only disabled: it drifts until the ship comes
 * close enough to take it in tow, and it stays out of action until it is repaired. In
 * dangerous systems it is destroyed.
 */
public final class DroneDamage {
    /** km a second a disabled drone starts drifting at. */
    static final float DRIFT_SPEED = 1.5f;
    /** Share of its drift a disabled drone keeps each second. */
    private static final float DRIFT_KEPT = 0.85f;

    private DroneDamage() {}

    /**
     * A hit from a hostile. A drone left with no hull is knocked out.
     *
     * @return true if the hit fell on a shield
     */
    public static boolean takeHit(GameState s, Drone d, Prey.Strike strike) {
        Hitpoints.Capacity max = d.capacity();
        boolean onShield = d.hitpoints.shield(max) > 0.0;
        d.hitpoints.takeHit(strike.damage(), CombatRules.get().multipliers(strike.weapon().type()), max);
        if (d.hitpoints.isDestroyed(max)) knockOut(s, d);
        return onShield;
    }

    /** True if a drone with no hull left in this system would be destroyed rather than disabled. */
    static boolean isFatal(GameState s) {
        return HostileSpawner.tier(s) >= DroneCombatRules.get().durability().destroyedFromTier();
    }

    /** The drone's hull is gone: it is disabled, or in a dangerous system destroyed. */
    public static void knockOut(GameState s, Drone d) {
        s.combat.fx.explosion(d.position, 0.6f);
        if (isFatal(s)) {
            destroy(s, d);
            return;
        }
        Hitpoints.Capacity max = d.capacity();
        d.hitpoints.restore(max.shield(), max.hull());
        d.clearJob();
        d.order = DroneOrder.GUARD_SHIP;
        d.attackTarget = null;
        d.state = Drone.State.DISABLED;
        float angle = s.combat.random.nextFloat() * (float) (Math.PI * 2.0);
        d.drift.set((float) Math.cos(angle), 0f, (float) Math.sin(angle)).mul(DRIFT_SPEED);
        s.fleet.deselect(d.id);
        s.setStatus(String.format("%s DISABLED - FLY WITHIN %.0f KM TO TAKE IT IN TOW",
            TargetInfo.droneName(d), DroneCombatRules.get().ranges().recoverDistance()));
    }

    /** Takes the drone, and what it carries, out of the game. */
    private static void destroy(GameState s, Drone d) {
        s.combat.fx.explosion(d.position, 1.0f);
        s.deployedDrones.remove(d);
        s.fleet.deselect(d.id);
        if (s.selectedTarget != null && s.selectedTarget.drone == d) s.selectedTarget = null;
        s.ship.autopilot.release(d);
        s.cameraFocus.release(d);
        s.setStatus(TargetInfo.droneName(d) + " DESTROYED");
        StoryEvents.raise(s, StoryEvent.DRONE_DESTROYED);
    }

    /**
     * Recharges the drone's shield, then moves a drone that is out of action.
     *
     * @return true if the drone is out of action, so it did nothing else this step
     */
    public static boolean step(GameState s, Drone d, float dt) {
        Hitpoints.Capacity max = d.capacity();
        if (max.shield() > 0.0) {
            d.hitpoints.regenerate(dt, DroneCombatRules.get().durability().shieldRegen(),
                CombatRules.get().shieldRegenDelay());
        }
        if (d.state == Drone.State.DISABLED) {
            drift(s, d, dt);
            return true;
        }
        if (d.state == Drone.State.IN_TOW) {
            DroneController.follow(s, d, dt);
            return true;
        }
        return false;
    }

    private static void drift(GameState s, Drone d, float dt) {
        d.position.add(new Vector3f(d.drift).mul(dt));
        d.drift.mul((float) Math.pow(DRIFT_KEPT, dt));
        double reach = DroneCombatRules.get().ranges().recoverDistance();
        if (d.position.distance(s.ship.position) > reach) return;
        d.state = Drone.State.IN_TOW;
        d.drift.zero();
        s.ship.autopilot.release(d);
        s.setStatus(TargetInfo.droneName(d) + " IN TOW - REPAIR IT AT A STATION");
    }

    /**
     * Mends a drone's hull. One that was disabled or in tow and is whole again goes back to
     * the ship's side.
     */
    public static double repair(Drone d, double amount) {
        double mended = d.hitpoints.repairHull(amount);
        if (d.isKnockedOut() && d.hitpoints.hullDamage() <= 0.0) {
            d.state = Drone.State.FOLLOW_SHIP;
            d.drift.zero();
        }
        return mended;
    }
}
