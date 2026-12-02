package spaceinc.combat;

import org.joml.Vector3f;

/**
 * Something guns can aim at: where it is, how fast it moves and how large it looks.
 */
public interface Mover {
    /** The player's ship, for a sense of how large other things are. */
    float SHIP_SIGNATURE = 3.0f;

    String name();

    Vector3f position();

    /** Km a second, for working out how fast it crosses a gun's sights. */
    Vector3f velocity();

    /** How large it looks to weapons: the player's ship is 3, a drone about 1, a station 8 or more. */
    float signature();

    /** Its size in space, for picking it and for projectiles reaching it. */
    float radius();
}
