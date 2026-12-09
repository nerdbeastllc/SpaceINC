package spaceinc.combat.threat;

import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;

import java.util.HashMap;
import java.util.Map;

/**
 * Heat is hidden from the player, so LEDGER says when the work in a system has made it hot
 * enough to draw bigger raids: once heat there reaches the warning level, and again no sooner
 * than the rules allow. When each system was last warned about is not saved.
 */
final class HeatWarning {
    static final String TEXT = "LEDGER: OUR WORK HERE IS DRAWING ATTENTION. EXPECT BIGGER RAIDS";

    private final Map<String, Double> warnedAt = new HashMap<>();

    /** Warns on the status line if the current system is hot and was not warned about lately. */
    void update(GameState s) {
        String here = s.currentSystemId;
        ThreatRules.Warning rules = ThreatRules.get().heat().warning();
        if (s.combat.heat.of(here) < rules.at()) return;
        double now = s.playClock.seconds();
        Double last = warnedAt.get(here);
        if (last != null && now - last < rules.everyMinutes() * 60.0) return;
        warnedAt.put(here, now);
        s.setStatus(TEXT);
    }
}
