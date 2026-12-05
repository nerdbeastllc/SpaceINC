package spaceinc.save;

import spaceinc.game.GameState;
import spaceinc.game.Peril;

/**
 * Saves the running game every few minutes of play, and when the player leaves it, apart
 * from the player's own saves.
 */
public final class Autosave {
    static final float INTERVAL_SECONDS = 300f;

    /** Seconds of play since the last autosave, or since this game was started or loaded. */
    private float played = 0f;

    /** Starts the wait again. */
    public void restart() {
        played = 0f;
    }

    public void update(GameState s, float dt) {
        played += dt;
        if (played < INTERVAL_SECONDS || !isSafeToSave(s)) return;
        restart();
        write(s);
    }

    /** Saves at once, as after an ending is chosen. @return false if it was not safe to, or could not be written */
    public boolean now(GameState s) {
        if (!isSafeToSave(s)) return false;
        restart();
        return write(s);
    }

    /**
     * Saves the game the player is leaving, so that it can be continued. There is nothing
     * to save at the main menu, or once the ship is lost or stranded.
     *
     * @return false if there was a game to save and it could not be written
     */
    public boolean leave(GameState s) {
        if (s.atTitle || s.peril != Peril.NONE) return true;
        // Part of a stack still being dragged goes back, so that it is saved.
        if (s.splitSourceItem != null) s.putDownDraggedCargo();
        restart();
        return write(s);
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
