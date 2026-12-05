package spaceinc.combat.allies;

import spaceinc.combat.Wreck;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.config.AllyRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** How allied warships fly and fight: in, round the nearest raider with guns firing, and away. */
public final class AlliedFlight {
    /** Radians a second an ally moves around what it circles. */
    private static final float CIRCLE_RATE = 0.45f;

    private AlliedFlight() {}

    /** Brings ships of a hull in, side by side, around a point. */
    static List<AlliedShip> arrive(String hullKey, AlliedShip.Role role, int count, Vector3f centre) {
        AllyRules.Hull hull = AllyRules.get().hull(hullKey);
        List<AlliedShip> ships = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vector3f at = new Vector3f(centre).add(i * HostileSpawner.SPREAD, 0f, 0f);
            ships.add(new AlliedShip(hull, role, at, i * 2.1f));
        }
        return ships;
    }

    /** The nearest raiding hostile within this distance, or null. */
    static Hostile nearestRaider(GameState s, Vector3f from, double within) {
        return DroneEvasion.nearestRaider(s, from, within);
    }

    /** Circles a raider at its gun's reach, firing when it can. */
    static void fight(GameState s, AlliedShip ship, Hostile target, float dt) {
        ship.doing = "ENGAGING " + target.name();
        ship.circle += dt * CIRCLE_RATE;
        float hold = ship.gun == null ? 10f : (float) ship.gun.weapon.range() * AlliedShip.HOLD_SHARE;
        Vector3f goal = new Vector3f((float) Math.cos(ship.circle), 0f, (float) Math.sin(ship.circle))
            .mul(hold).add(target.position);
        ship.flyToward(goal, dt);
        if (ship.gun == null) return;
        DamageModel.Shooter from = new DamageModel.Shooter(ship.position, ship.velocity);
        AlliedGunnery.fire(s, ship.gun, from, new AlliedGunnery.Aimed(target, ship.hull.gun()));
    }

    /** Ticks the gun, then fights the nearest raider in reach; @return false if there was none */
    static boolean fightNearest(GameState s, AlliedShip ship, Vector3f around, double within, float dt) {
        if (ship.gun != null) ship.gun.tick(dt);
        Hostile target = nearestRaider(s, around, within);
        if (target == null) return false;
        fight(s, ship, target, dt);
        return true;
    }

    /** Flies away from the player's ship, to leave the system. */
    static void leave(GameState s, AlliedShip ship, float dt) {
        ship.leaving = true;
        ship.doing = "LEAVING";
        Vector3f away = new Vector3f(ship.position).sub(s.ship.position);
        if (away.lengthSquared() < 1e-6f) away.set(1f, 0f, 0f);
        ship.flyToward(away.normalize(AlliedShip.GONE_DISTANCE * 2f).add(s.ship.position), dt);
    }

    /** True once a leaving ally is far enough from the ship to be gone. */
    static boolean isGone(GameState s, AlliedShip ship) {
        return ship.leaving && ship.position.distance(s.ship.position) > AlliedShip.GONE_DISTANCE;
    }

    /** Takes the destroyed ships out, leaving wrecks, and says so. @return how many were lost */
    static int removeLost(GameState s, List<AlliedShip> ships) {
        int lost = 0;
        for (AlliedShip ship : List.copyOf(ships)) {
            if (!ship.isDestroyed()) continue;
            ships.remove(ship);
            lost++;
            if (s.selectedTarget != null && s.selectedTarget.ally == ship) s.selectedTarget = null;
            s.combat.fx.explosion(ship.position, 1.2f + ship.signature() * 0.5f);
            s.combat.wrecks.leave(new Wreck.Site(s.currentSystemId, ship.position, ship.hull.name()), 0, s.playClock.seconds());
            s.setStatus(ship.role.label + " LOST: " + ship.name() + " DESTROYED");
            StoryEvents.raise(s, StoryEvent.ALLY_LOST, ship.role.name());
        }
        return lost;
    }
}
