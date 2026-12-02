package spaceinc.game;

/**
 * How long the game has been played, counting only time when the world is moving: not
 * the title screen, menus or a paused game. Threats will be paced by it.
 */
public final class PlayClock {
    private double seconds;

    public double seconds() {
        return seconds;
    }

    public double minutes() {
        return seconds / 60.0;
    }

    void advance(double dt) {
        if (dt > 0.0) seconds += dt;
    }

    /** Sets the time played, as when a game is loaded. */
    public void restore(double seconds) {
        this.seconds = Math.max(0.0, seconds);
    }
}
