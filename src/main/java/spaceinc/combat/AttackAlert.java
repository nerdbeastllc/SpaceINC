package spaceinc.combat;

import spaceinc.ship.Ship;

/**
 * The warning that something of the player's is being shot at. It stays up for a few
 * seconds after the last hit, flashing, so a fight never goes unnoticed.
 */
public final class AttackAlert {
    /** Seconds the warning stays up after the last hit. */
    static final double HOLD_SECONDS = 4.0;
    /** Times a second the warning flashes. */
    static final double FLASHES = 3.0;
    public static final String PLAYER_SHIP = "YOUR SHIP";

    private String victim;
    private double remaining;
    private int shipHitsSeen;

    /**
     * Notices hits on the ship since the last frame.
     *
     * @return true if this starts a new warning, rather than keeping one up
     */
    boolean watchShip(Ship ship) {
        int hits = ship.hitpoints.hits();
        boolean hit = hits > shipHitsSeen;
        shipHitsSeen = hits;
        return hit && report(PLAYER_SHIP);
    }

    /**
     * Raises the warning for something of the player's that was hit, such as a drone.
     *
     * @return true if this starts a new warning, or names a different victim
     */
    public boolean report(String hitVictim) {
        boolean fresh = !isActive() || !hitVictim.equals(victim);
        victim = hitVictim;
        remaining = HOLD_SECONDS;
        return fresh;
    }

    void update(double dt) {
        remaining = Math.max(0.0, remaining - dt);
    }

    public boolean isActive() {
        return remaining > 0.0;
    }

    public String message() {
        return "WARNING: " + victim + " UNDER ATTACK";
    }

    /** True in the bright half of each flash. */
    public boolean isLit(double time) {
        return isActive() && ((long) Math.floor(time * FLASHES * 2.0)) % 2 == 0;
    }

    void clear() {
        remaining = 0.0;
    }
}
