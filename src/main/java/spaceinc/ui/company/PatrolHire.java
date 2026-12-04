package spaceinc.ui.company;

import spaceinc.combat.allies.FederationPatrol;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;

/**
 * The Federation patrol contract, a service on every Federation board: patrols answer raiders
 * in the system twice as fast for a few hours.
 */
public final class PatrolHire {
    private PatrolHire() {}

    /** "PATROLS: 20000 CR", or how long a running contract has left. */
    public static String label(GameState s) {
        FederationPatrol patrol = s.combat.patrol;
        if (!patrol.hasContract(s)) return "PATROLS: " + ThreatRules.get().patrol().contract().credits() + " CR";
        double left = patrol.contractUntil.get(s.currentSystemId) - s.playClock.seconds();
        return String.format("PATROLS 2X: %d MIN", (long) Math.ceil(left / 60.0));
    }

    /** Buys the contract for this system. @return what the status line says */
    static String hire(GameState s) {
        ThreatRules.Contract contract = ThreatRules.get().patrol().contract();
        if (!s.combat.patrol.buyContract(s)) return "NOT ENOUGH CREDITS FOR A PATROL CONTRACT";
        return String.format("PATROL CONTRACT: FEDERATION PATROLS ANSWER TWICE AS FAST FOR %.0f H (-%d CR)",
            contract.hours(), contract.credits());
    }
}
