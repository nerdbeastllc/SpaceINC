package spaceinc.wells;

/** The well-glass shards near one well: how many units are left, and how far the next has grown. */
public final class GlassField {
    /** What a save keeps: units left, and seconds the next unit has been growing. */
    public record Saved(int units, double grown) {}

    /** The most a field of a living well holds: what any field holds once the wells stir. */
    private final int ceiling;
    private int most;
    private int units;
    private double grown;

    GlassField(int most, int ceiling) {
        this.most = most;
        this.ceiling = Math.max(most, ceiling);
        this.units = most;
    }

    public int units() {
        return units;
    }

    public int most() {
        return most;
    }

    Saved saved() {
        return new Saved(units, grown);
    }

    void restore(Saved saved) {
        units = Math.max(0, Math.min(ceiling, saved.units()));
        grown = units >= most ? 0.0 : Math.max(0.0, saved.grown());
    }

    /** The wells stir: the field may grow to a living well's size. */
    void widen() {
        most = ceiling;
    }

    /** One unit for a mining drone, or false when the field is bare. */
    public boolean take() {
        if (units <= 0) return false;
        units--;
        return true;
    }

    /** A field that is not full grows back one unit every regrowSeconds. */
    void grow(double dt, double regrowSeconds) {
        if (units >= most) {
            grown = 0.0;
            return;
        }
        grown += dt;
        while (grown >= regrowSeconds && units < most) {
            grown -= regrowSeconds;
            units++;
        }
    }
}
