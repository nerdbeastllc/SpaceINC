package spaceinc.combat.allies;

/**
 * What a combat drone has been told to do in a fight.
 */
public enum DroneOrder {
    /** Circle the ship and engage any hostile going after it or the drones. */
    GUARD_SHIP("GUARD SHIP"),
    /** Go after the ship's locked target until it is gone, then guard the ship. */
    ATTACK_TARGET("ATTACK TARGET"),
    /** Stay with the mining drones and engage any hostile going after them. */
    DEFEND_MINERS("DEFEND MINERS"),
    /** Hold fire and follow the ship. */
    STOP("STOP");

    public final String label;

    DroneOrder(String label) {
        this.label = label;
    }
}
