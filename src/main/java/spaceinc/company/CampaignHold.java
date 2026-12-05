package spaceinc.company;

import spaceinc.combat.threat.ThreatEvents;
import spaceinc.config.CampaignRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

/**
 * A HOLD stage's raids: while the ship is in the stage's system, a raid of the stage's faction is
 * called, and once it is driven off the next comes after a gap. Leaving the system lets the raid
 * already announced wait there; coming back picks it up again.
 */
final class CampaignHold {
    /** What a save keeps: when the next raid may be called, or negative for at once. */
    record Saved(double nextRaidAt) {
        static final Saved NONE = new Saved(-1.0);
    }

    private double nextRaidAt = -1.0;
    /** A raid is on its way or here, in the stage's system, with the ship there. */
    private boolean called;

    Saved saved() {
        return new Saved(nextRaidAt);
    }

    void restore(Saved saved) {
        nextRaidAt = saved.nextRaidAt();
        called = false;
    }

    void reset() {
        nextRaidAt = -1.0;
        called = false;
    }

    /** True if a raid it called has arrived in the stage's system and is being fought. */
    boolean raidArrived(GameState s, CampaignRules.Stage stage) {
        return called && stage.system().equals(s.currentSystemId) && !s.combat.threat.pending.containsKey(s.currentSystemId);
    }

    void update(GameState s, CampaignRules.Stage stage) {
        if (!stage.system().equals(s.currentSystemId)) {
            called = false;
            return;
        }
        if (s.combat.threat.pending.containsKey(s.currentSystemId)) {
            called = true;
            return;
        }
        if (called || !s.combat.hostiles.isEmpty() || s.playClock.seconds() < nextRaidAt) return;
        CampaignRules rules = CampaignRules.get();
        called = ThreatEvents.callRaid(s, HostileRules.get().faction(stage.faction()), rules.holdWarningSeconds());
    }

    /** The raid was driven off: the next waits a while. */
    void drivenOff(GameState s) {
        called = false;
        nextRaidAt = s.playClock.seconds() + CampaignRules.get().holdGapSeconds();
    }
}
