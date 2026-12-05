package spaceinc.wells;

/** The well-glass shards near one well: how many units are left, and how far the next has grown. */
public final class GlassField {
    /** What a save keeps: units left, and seconds the next unit has been growing. */
    public record Saved(int units, double grown) {}

    private final int most;
    private int units;
    private double grown;

    GlassField(int most) {
        this.most = most;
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
        units = Math.max(0, Math.min(most, saved.units()));
        grown = units >= most ? 0.0 : Math.max(0.0, saved.grown());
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
