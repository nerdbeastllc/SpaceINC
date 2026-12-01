package spaceinc;

/**
 * Saves the running game every few minutes of play, and when the player leaves it, apart
 * from the player's own saves.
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
     * Saves the game the player is leaving, so that it can be continued. There is nothing
     * to save at the main menu, or once the ship is lost or stranded.
     *
     * @return false if there was a game to save and it could not be written
     */
    boolean leave(GameState s) {
        if (s.atTitle || s.peril != Peril.NONE) return true;
        returnDraggedSplit(s);
        restart();
        return write(s);
    }

    /** Puts back part of a stack the player was still dragging as they left. */
    private static void returnDraggedSplit(GameState s) {
        if (s.splitSourceItem == null) return;
        s.splitSourceItem.count += s.draggingItem.count;
        s.splitSourceItem = null;
        s.draggingItem = null;
        s.draggingFromInventory = null;
    }

    /**
     * Not once the ship is lost or stranded, and not while part of a split stack is being
     * dragged, because those units are in no inventory until they are dropped.
     */
    private static boolean isSafeToSave(GameState s) {
        return s.peril == Peril.NONE && s.splitSourceItem == null;
    }

    private static boolean write(GameState s) {
        try {
            s.setStatus("AUTOSAVED: " + AutosaveFiles.write(s) + ".PB");
            return true;
        } catch (Exception e) {
            s.setStatus("AUTOSAVE FAILED: " + e.getMessage());
            return false;
        }
    }
}
