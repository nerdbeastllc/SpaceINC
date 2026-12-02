package spaceinc.combat.hostiles;

import spaceinc.combat.AttackAlert;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.PointDefence;
import spaceinc.config.CombatRules;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.ship.Ship;

import org.joml.Vector3f;

/**
 * The player's ship as hostiles see it. Hits go to its shield, then its hull.
 */
public record ShipPrey(Ship ship) implements Prey {
    static final float RADIUS = 1.2f;

    @Override public String name() { return AttackAlert.PLAYER_SHIP; }
    @Override public Vector3f position() { return ship.position; }
    @Override public Vector3f velocity() { return ship.velocity; }
    @Override public float signature() { return SHIP_SIGNATURE; }
    @Override public float radius() { return RADIUS; }
    @Override public boolean isShip() { return true; }
    @Override public double healthFraction() { return fraction(ship.hitpoints, ship.capacity()); }

    /** The share of hull these hitpoints have left. */
    static double fraction(Hitpoints hp, Hitpoints.Capacity max) {
        return max.hull() <= 0.0 ? 0.0 : hp.hull(max) / max.hull();
    }

    @Override
    public boolean isGone(GameState s) {
        return s.peril != Peril.NONE;
    }

    @Override
    public boolean takeHit(GameState s, Hostile by, Strike strike) {
        if (PointDefence.intercepts(strike.weapon(), PointDefence.shipChance(ship), s.combat.random)) {
            s.combat.fx.intercept(ship.position);
            return false;
        }
        Hitpoints.Capacity max = ship.capacity();
        boolean onShield = ship.hitpoints.shield(max) > 0.0;
        ship.hitpoints.takeHit(strike.damage(), CombatRules.get().multipliers(strike.weapon().type()), max);
        return onShield;
    }
}
