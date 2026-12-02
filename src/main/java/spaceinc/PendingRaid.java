package spaceinc;

/**
 * A raid that has been announced and is on its way. Its countdown only runs while the
 * player is in its system.
 */
final class PendingRaid {
    /** Seconds of play in the system until the raid arrives. */
    double secondsLeft;
    /** Points the squad is bought with. */
    final double budget;
    /** The direction it comes from, in radians on the plane, as the bearing the player is told. */
    final double angle;
    /** The key of the faction that sends it. */
    final String faction;

    /** A raid by the first faction, as in the core. */
    PendingRaid(double secondsLeft, double budget, double angle) {
        this(secondsLeft, budget, angle, HostileRules.get().firstFaction().key());
    }

    PendingRaid(double secondsLeft, double budget, double angle, String faction) {
        this.secondsLeft = secondsLeft;
        this.budget = budget;
        this.angle = angle;
        this.faction = faction;
    }

    /** The compass bearing it comes from, 0 to 359 degrees. */
    int bearing() {
        long degrees = Math.round(Math.toDegrees(angle));
        return (int) Math.floorMod(degrees, 360L);
    }

    /** "RAID INBOUND 01:12 FROM BEARING 045". */
    String countdown() {
        long seconds = (long) Math.ceil(Math.max(0.0, secondsLeft));
        return String.format("RAID INBOUND %02d:%02d FROM BEARING %03d", seconds / 60, seconds % 60, bearing());
    }
}
