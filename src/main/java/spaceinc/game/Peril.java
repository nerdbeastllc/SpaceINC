package spaceinc.game;

/**
 * Whether the ship is in trouble that stops the game until the player responds.
 */
public enum Peril {
    NONE,
    /** Out of hydrogen: waiting for the player to accept a rescue. */
    STRANDED,
    /** Hull gone in a fight: waiting for the player to accept a tow. */
    DISABLED,
    /** Out of oxygen: the game is over. */
    DEAD
}
