package spaceinc.ship;

import spaceinc.config.CombatRules;
import spaceinc.config.ItemCatalog;
import spaceinc.config.SurvivalRules;
import spaceinc.game.GameState;

/**
 * Gentler fees for a company that has not yet made rank 2, as config/items.yaml sets them under
 * survival.newcomer: a disabled ship's tow is capped, and stations mend the hull for less.
 */
public final class NewcomerFees {
    private NewcomerFees() {}

    public static boolean applies(GameState s) {
        return rules().applies(s.company.rank());
    }

    /** What a disabled ship's tow costs, from the usual share of the credits. */
    static int capTow(GameState s, int fee) {
        return applies(s) ? Math.min(fee, rules().towMaxCredits()) : fee;
    }

    /** What a station charges to mend one point of hull. */
    static double repairCreditsPerHp(GameState s) {
        return applies(s) ? rules().repairCreditsPerHp() : CombatRules.get().repairCreditsPerHp();
    }

    private static SurvivalRules.Newcomer rules() {
        return ItemCatalog.get().survival.newcomer();
    }
}
