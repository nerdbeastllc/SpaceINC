package spaceinc;

import org.joml.Vector3f;

/**
 * The player's ship as hostiles see it. Hits go to its shield, then its hull.
 */
record ShipPrey(Ship ship) implements Prey {
    static final float RADIUS = 1.2f;

    @Override public String name() { return AttackAlert.PLAYER_SHIP; }
    @Override public Vector3f position() { return ship.position; }
    @Override public Vector3f velocity() { return ship.velocity; }
    @Override public float signature() { return SHIP_SIGNATURE; }
    @Override public float radius() { return RADIUS; }
    @Override public boolean isShip() { return true; }

    @Override
    public boolean isGone(GameState s) {
        return s.peril != Peril.NONE;
    }

    @Override
    public boolean takeHit(GameState s, Hostile by, Strike strike) {
        Hitpoints.Capacity max = ship.capacity();
        boolean onShield = ship.hitpoints.shield(max) > 0.0;
        ship.hitpoints.takeHit(strike.damage(), CombatRules.get().multipliers(strike.weapon().type()), max);
        return onShield;
    }
}
