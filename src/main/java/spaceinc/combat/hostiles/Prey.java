package spaceinc.combat.hostiles;

import spaceinc.combat.Mover;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.game.GameState;

/**
 * Something of the player's that hostiles hunt: the ship, or a drone.
 */
public interface Prey extends Mover {
    /** A landed shot: the weapon that fired and the damage it does. */
    record Strike(WeaponSpec weapon, double damage) {}

    /** The share of its hull left, from 0 to 1; thinking hostiles go for the weakest. */
    double healthFraction();

    /** True once it can no longer be hunted here: it left the system, or the ship is disabled. */
    boolean isGone(GameState s);

    /** True for the player's ship, which is never chased unless the hostile's temper allows it. */
    default boolean isShip() {
        return false;
    }

    /**
     * A shot from a hostile hits it.
     *
     * @return true if the shot fell on a shield
     */
    boolean takeHit(GameState s, Hostile by, Strike strike);
}
