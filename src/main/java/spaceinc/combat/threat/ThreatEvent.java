package spaceinc.combat.threat;

/**
 * The kinds of hostile event the threat director can start in a system.
 */
public enum ThreatEvent {
    /** A lone skiff looks the drones over and leaves. */
    SIGHTING,
    /** A small squad goes after the drones with no warning. */
    HARASSMENT,
    /** A squad comes after a countdown, from a bearing the player is told. */
    RAID,
    /** A squad drops on the ship out of nowhere, close by, as it leaves warp or arrives. */
    AMBUSH,
    /** A faction that takes tribute demands a share of the player's credits, or raids. */
    TRIBUTE,
    /** A squad roams the system and fights only what comes near it. */
    PATROL
}
