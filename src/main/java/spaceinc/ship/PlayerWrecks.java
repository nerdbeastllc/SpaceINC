package spaceinc.ship;

import spaceinc.game.GameState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The player's own wrecks in every system, and pulling their cargo back aboard.
 */
public final class PlayerWrecks {
    private final List<PlayerWreck> wrecks = new ArrayList<>();

    public List<PlayerWreck> all() {
        return Collections.unmodifiableList(wrecks);
    }

    public List<PlayerWreck> inSystem(String systemId) {
        return wrecks.stream().filter(w -> w.systemId.equals(systemId)).toList();
    }

    public void add(PlayerWreck wreck) {
        wrecks.add(wreck);
    }

    public void restore(List<PlayerWreck> saved) {
        wrecks.clear();
        wrecks.addAll(saved);
    }

    /** Pulls aboard the cargo of any wreck the ship is near, and lets go of those empty or drifted off. */
    public void update(GameState s) {
        for (PlayerWreck w : inSystem(s.currentSystemId)) {
            if (w.position.distance(s.ship.position) > PlayerWreck.REACH) continue;
            int moved = w.unloadInto(s.ship.inventory);
            if (moved > 0) s.setStatus("RECOVERED " + moved + " UNITS OF CARGO FROM " + PlayerWreck.NAME);
        }
        wrecks.removeIf(w -> w.isGone(s.playClock.seconds()));
    }
}
