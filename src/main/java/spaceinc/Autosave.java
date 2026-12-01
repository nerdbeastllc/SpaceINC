package spaceinc;

/**
 * Saves the running game every few minutes of play, apart from the player's own saves.
 */
final class Autosave {
    static final float INTERVAL_SECONDS = 300f;

    /** Seconds of play since the last autosave, or since this game was started or loaded. */
    private float played = 0f;

    /** Starts the wait again. */
    void restart() {
        played = 0f;
    }

    void update(GameState s, float dt) {
        played += dt;
        if (played < INTERVAL_SECONDS || !isSafeToSave(s)) return;
        restart();
        write(s);
    }

    /**
     * Not once the ship is lost or stranded, and not while part of a split stack is being
     * dragged, because those units are in no inventory until they are dropped.
     */
    private static boolean isSafeToSave(GameState s) {
        return s.peril == Peril.NONE && s.splitSourceItem == null;
    }

    private static void write(GameState s) {
        try {
            s.setStatus("AUTOSAVED: " + AutosaveFiles.write(s) + ".PB");
        } catch (Exception e) {
            s.setStatus("AUTOSAVE FAILED: " + e.getMessage());
        }
    }
}
