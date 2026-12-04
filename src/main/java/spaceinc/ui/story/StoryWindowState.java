package spaceinc.ui.story;

/** Which story windows are open, and how far the comms log is scrolled. */
public final class StoryWindowState {
    public boolean logOpen;
    /** Messages scrolled past at the top of the comms log. */
    public int logScroll;
    public boolean factionsOpen;
    /** The induction's SKIP was clicked once: a second click skips. */
    public boolean skipArmed;

    /** True if either window is open. */
    public boolean anyOpen() {
        return logOpen || factionsOpen;
    }

    public void closeAll() {
        logOpen = false;
        factionsOpen = false;
    }
}
