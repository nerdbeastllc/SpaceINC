package spaceinc.combat.hostiles;

import spaceinc.combat.allies.AlliedShip;
import spaceinc.combat.allies.Allies;
import spaceinc.config.CombatRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

/** An allied ship as hostiles see it: a patrol cutter, an escort, a militia boat or a freighter. */
public record AllyPrey(AlliedShip ship) implements Prey {
    @Override public String name() { return ship.name(); }
    @Override public Vector3f position() { return ship.position; }
    @Override public Vector3f velocity() { return ship.velocity(); }
    @Override public float signature() { return ship.signature(); }
    @Override public float radius() { return ship.radius(); }
    @Override public double healthFraction() { return ship.healthFraction(); }

    @Override
    public boolean isGone(GameState s) {
        return ship.isDestroyed() || ship.isLeaving() || !Allies.all(s).contains(ship);
    }

    @Override
    public boolean takeHit(GameState s, Hostile by, Strike strike) {
        boolean onShield = ship.hitpoints.shield(ship.hull.capacity()) > 0.0;
        ship.hitpoints.takeHit(strike.damage(), CombatRules.get().multipliers(strike.weapon().type()), ship.hull.capacity());
        ship.attacked = true;
        return onShield;
    }
}
