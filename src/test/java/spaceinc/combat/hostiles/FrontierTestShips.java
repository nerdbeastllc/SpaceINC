package spaceinc.combat.hostiles;

import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

import org.joml.Vector3f;

/**
 * Hostiles of any hull, flown by any faction, for the frontier tests.
 */
final class FrontierTestShips {
    private FrontierTestShips() {}

    /** A hostile of this hull fighting as the tier's profile says, in a squad of its own. */
    static Hostile ship(GameState s, String hull, int tier, Vector3f at) {
        HostileRules rules = HostileRules.get();
        return s.combat.hostiles.spawn(rules.hull(hull), rules.profile(tier), Hostile.Mode.RAID, at);
    }

    /** A point this far from the ship along x. */
    static Vector3f fromShip(GameState s, float km) {
        return new Vector3f(s.ship.position).add(km, 0f, 0f);
    }
}
