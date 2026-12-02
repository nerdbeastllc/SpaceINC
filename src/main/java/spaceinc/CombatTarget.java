package spaceinc;

import org.joml.Vector3f;

/**
 * Something in space that weapons can lock onto and damage.
 */
interface CombatTarget {
    /** The player's ship, for a sense of how large other targets are. */
    float SHIP_SIGNATURE = 3.0f;

    String name();

    Vector3f position();

    /** Km a second, for working out how fast the target crosses a gun's sights. */
    Vector3f velocity();

    /** How large it looks to weapons: the player's ship is 3, a drone about 1, a station 8 or more. */
    float signature();

    /** Its size in space, for picking it and for projectiles reaching it. */
    float radius();

    Hitpoints hitpoints();

    Hitpoints.Capacity capacity();

    default boolean isDestroyed() {
        return hitpoints().isDestroyed(capacity());
    }
}
