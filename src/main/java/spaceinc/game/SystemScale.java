package spaceinc.game;

/**
 * The player's choice of how big the solar systems are, as a percent of the usual size.
 * It moves in steps, and applies only after the game has been restarted.
 */
public final class SystemScale {
    static final int MIN_PERCENT = 40;
    static final int MAX_PERCENT = 200;
    static final int STEP_PERCENT = 10;
    static final int DEFAULT_PERCENT = 100;

    private SystemScale() {}

    /** The nearest step inside the allowed range. */
    static int snap(float percent) {
        int step = Math.round(percent / STEP_PERCENT) * STEP_PERCENT;
        return Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, step));
    }

    /** How far along the slider a percent is, from 0 to 1. */
    public static float level(int percent) {
        return (percent - MIN_PERCENT) / (float) (MAX_PERCENT - MIN_PERCENT);
    }

    /** The percent a position along the slider, from 0 to 1, stands for. */
    public static int fromLevel(float level) {
        return snap(MIN_PERCENT + level * (MAX_PERCENT - MIN_PERCENT));
    }

    public static float factor(int percent) {
        return percent / 100f;
    }
}
