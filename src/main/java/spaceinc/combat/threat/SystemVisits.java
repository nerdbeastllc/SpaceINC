package spaceinc.combat.threat;

import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * When hostiles last visited each system, so that a system's shortest wait between visits
 * holds even after the player jumps away and back: the director's timer is one for the whole
 * game, but the wait is kept per system.
 */
public final class SystemVisits {
    private final Map<String, Double> lastAt = new HashMap<>();

    /** Notes a visit to a system at this play time: an event starting, or a fight there ending. */
    public void note(String systemId, double now) {
        lastAt.merge(systemId, now, Math::max);
    }

    /** The earliest play time the next visit to the current system may come, or 0 if none has come yet. */
    public double earliestNext(GameState s) {
        Double last = lastAt.get(s.currentSystemId);
        if (last == null) return 0.0;
        HostileRules.Wait wait = ThreatDirector.waitHere(s);
        return last + wait.leastMinutes() * 60.0;
    }

    public Map<String, Double> all() {
        return Collections.unmodifiableMap(lastAt);
    }

    /** Puts back the visits of a loaded game. */
    public void restore(Map<String, Double> saved) {
        lastAt.clear();
        lastAt.putAll(saved);
    }
}
