package spaceinc.combat;

/**
 * Something in space that the player's weapons can lock onto and damage.
 */
public interface CombatTarget extends Mover {
    Hitpoints hitpoints();

    Hitpoints.Capacity capacity();

    default boolean isDestroyed() {
        return hitpoints().isDestroyed(capacity());
    }

    /** What it is, for its card: its role and what it can do. */
    default String category() {
        return "TRAINING TARGET // NO WEAPONS";
    }

    default String faction() {
        return "DERELICT";
    }

    /** True for a ship that fights back. */
    default boolean isHostile() {
        return false;
    }

    /** True for a drifter or leviathan: it is locked onto only on purpose, never as the nearest target. */
    default boolean isChoir() {
        return false;
    }
}
