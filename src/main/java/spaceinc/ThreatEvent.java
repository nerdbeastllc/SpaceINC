package spaceinc;

/**
 * The kinds of hostile event the threat director can start in a system.
 */
enum ThreatEvent {
    /** A lone skiff looks the drones over and leaves. */
    SIGHTING,
    /** A small squad goes after the drones with no warning. */
    HARASSMENT,
    /** A squad comes after a countdown, from a bearing the player is told. */
    RAID
}
