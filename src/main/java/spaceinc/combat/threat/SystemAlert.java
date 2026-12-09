package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.HostileRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;

/**
 * What the player is told about the danger in the system they are in. The heat and the
 * threat director's timers behind it stay hidden: under attack while hostiles are fighting
 * here, likely when something is on its way or the next event is due within ten minutes,
 * and calm otherwise.
 */
public enum SystemAlert {
    CALM("CALM"),
    LIKELY("HOSTILE ACTIVITY LIKELY"),
    UNDER_ATTACK("SYSTEM UNDER ATTACK");

    /** An event due within this many seconds makes hostile activity likely. */
    static final double LIKELY_SECONDS = 10.0 * 60.0;

    public final String label;

    SystemAlert(String label) {
        this.label = label;
    }

    /** The alert for the system the player is in. */
    public static SystemAlert of(GameState s) {
        if (s.combat.hostiles.all().stream().anyMatch(Hostile::isThreat)) return UNDER_ATTACK;
        return isLikely(s) ? LIKELY : CALM;
    }

    private static boolean isLikely(GameState s) {
        if (s.settings.difficulty() == Difficulty.PEACEFUL) return false;
        return isAnnounced(s) || secondsToNextEvent(s) <= LIKELY_SECONDS;
    }

    /** True if hostiles are about but not fighting, or a raid, demand or ambush is on its way here. */
    private static boolean isAnnounced(GameState s) {
        ThreatDirector threat = s.combat.threat;
        String here = s.currentSystemId;
        return !s.combat.hostiles.isEmpty() || threat.pending.containsKey(here) || threat.demands.containsKey(here)
            || threat.ambushIn >= 0.0;
    }

    /** Seconds until the director may next send something here: after the core's calm, any grace, and its timer. */
    static double secondsToNextEvent(GameState s) {
        ThreatDirector threat = s.combat.threat;
        double now = s.playClock.seconds();
        double next = Math.max(threat.nextEncounterAt, threat.graceUntil.getOrDefault(s.currentSystemId, 0.0));
        if (ThreatDirector.isCore(s) && !threat.firstContactDone) next = Math.max(next, calmEnds(s));
        return next - now;
    }

    /** Play time at which the core's opening calm ends. */
    private static double calmEnds(GameState s) {
        return HostileRules.get().timing().calm().calmMinutes() * 60.0 * s.settings.difficulty().calm;
    }
}
