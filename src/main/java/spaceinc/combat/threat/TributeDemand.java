package spaceinc.combat.threat;

import spaceinc.config.HostileRules;

/**
 * A faction's demand for tribute from the player in one system: pay it within the time
 * and its raids leave the system alone for a while; let the time run out and they raid.
 */
public final class TributeDemand {
    /** The key of the faction that demands it. */
    public final String faction;
    public final int amount;
    /** Seconds of play in the system left to answer. */
    public double secondsLeft;

    public TributeDemand(String faction, int amount, double secondsLeft) {
        this.faction = faction;
        this.amount = amount;
        this.secondsLeft = secondsLeft;
    }

    /** "CRIMSON SYNDICATE DEMANDS 1200 CR TRIBUTE  [P] PAY  0:45". */
    public String text() {
        long seconds = (long) Math.ceil(Math.max(0.0, secondsLeft));
        String name = HostileRules.get().faction(faction).name();
        return String.format("%s DEMANDS %d CR TRIBUTE  [P] PAY  %d:%02d", name, amount, seconds / 60, seconds % 60);
    }
}
