package spaceinc.story;

import spaceinc.config.ReputationRules;
import spaceinc.game.GameState;

import java.util.Random;

/** What standing does to the rest of the game. */
public final class StoryEffects {
    public static final String FEDERATION = "FEDERATION";
    public static final String SYNDICATE = "SYNDICATE";

    private StoryEffects() {}

    /** What core stations pay, as a share of their usual price: up or down with Federation standing. */
    public static double corePriceFactor(Reputation reputation) {
        return 1.0 + effects().corePriceShare() * reputation.of(FEDERATION) / ReputationRules.HIGHEST;
    }

    /** How long a Federation patrol takes to answer, as a share of the usual. */
    public static double patrolShare(Reputation reputation) {
        return ReputationRules.Effects.shareAt(effects().patrolFaster(), reputation.band(FEDERATION));
    }

    /** What the Syndicate asks in tribute, as a share of the usual. */
    public static double tributeShare(Reputation reputation) {
        return ReputationRules.Effects.shareAt(effects().tributeShare(), reputation.band(SYNDICATE));
    }

    /** True if a faction leaves the company alone this time, for its standing. */
    public static boolean leavesAlone(Reputation reputation, String faction, Random random) {
        ReputationRules.LeaveAlone rule = effects().leavesAlone().get(faction);
        if (rule == null || !reputation.band(faction).atLeast(rule.from())) return false;
        return random.nextDouble() < rule.chance();
    }

    /** As {@link #leavesAlone(Reputation, String, Random)}, in a game. */
    public static boolean leavesAlone(GameState s, String faction) {
        return leavesAlone(s.story.reputation, faction, s.combat.random);
    }

    private static ReputationRules.Effects effects() {
        return ReputationRules.get().effects();
    }
}
