package spaceinc.game;

/**
 * How hard the player wants the hostiles to push, chosen in the settings.
 */
public enum Difficulty {
    /** No hostile events at all, for players who only want to build. */
    PEACEFUL(0.0, 1.0),
    RELAXED(0.5, 1.5),
    STANDARD(1.0, 1.0),
    /** Bigger squads, a shorter calm, and skiffs in the core that attack the ship. */
    BRUTAL(1.6, 0.5);

    /** What an encounter's budget is multiplied by. */
    public final double budget;
    /** What the core's calm period, and the sightings after it, are stretched by. */
    public final double calm;

    Difficulty(double budget, double calm) {
        this.budget = budget;
        this.calm = calm;
    }

    /** The next setting along, for a button that steps through them. */
    public Difficulty next() {
        Difficulty[] all = values();
        return all[(ordinal() + 1) % all.length];
    }
}
