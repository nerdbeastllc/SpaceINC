package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.config.HostileRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;

/**
 * What the player is told about the danger in the system they are in. The heat and the
 * threat director's timers behind it stay hidden: under attack while hostiles are fighting
 * here, likely while a roaming patrol is about but has not closed in, when something is on its
 * way, or when the next event is due within half the system's shortest wait between visits, and
 * calm otherwise.
 */
public enum SystemAlert {
    CALM("CALM"),
    LIKELY("HOSTILE ACTIVITY LIKELY"),
    UNDER_ATTACK("SYSTEM UNDER ATTACK");

    /**
     * An event due within this share of the system's shortest wait makes hostile activity likely:
     * 10 minutes in Sol, 90 seconds in the rest of the core, a minute in tier 5. A longer window
     * would cover every wait the director picks, and the status would never be calm.
     */
    static final double LIKELY_SHARE = 0.5;

    public final String label;

    SystemAlert(String label) {
        this.label = label;
    }

    /** The alert for the system the player is in. */
    public static SystemAlert of(GameState s) {
        if (s.combat.hostiles.all().stream().anyMatch(SystemAlert::isFighting)) return UNDER_ATTACK;
        return isLikely(s) ? LIKELY : CALM;
    }

    /** A raider is always after something; a roaming patrol only once it closes in on what came near. */
    private static boolean isFighting(Hostile h) {
        if (!h.isThreat()) return false;
        return h.mode != Hostile.Mode.ROAM || h.doing == Hostile.Doing.CHASE || h.doing == Hostile.Doing.ATTACK;
    }

    private static boolean isLikely(GameState s) {
        if (s.settings.difficulty() == Difficulty.PEACEFUL) return false;
        return isAnnounced(s) || secondsToNextEvent(s) <= likelySeconds(s);
    }

    /** How soon the next event must be for hostile activity to be likely here. */
    static double likelySeconds(GameState s) {
        return LIKELY_SHARE * ThreatDirector.waitHere(s).leastMinutes() * 60.0;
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
