package spaceinc.story;

import spaceinc.config.ReputationRules;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Uses the factions and effects of config/story.yaml. */
class StoryEffectsTest {
    private final Reputation reputation = new Reputation(ReputationRules.get());

    @Test
    void corePricesFollowFederationStanding() {
        double share = ReputationRules.get().effects().corePriceShare();
        assertEquals(1.0, StoryEffects.corePriceFactor(reputation), 1e-9);
        reputation.adjust(StoryEffects.FEDERATION, 100.0);
        assertEquals(1.0 + share, StoryEffects.corePriceFactor(reputation), 1e-9);
        reputation.adjust(StoryEffects.FEDERATION, -200.0);
        assertEquals(1.0 - share, StoryEffects.corePriceFactor(reputation), 1e-9);
    }

    @Test
    void friendlierFederationPatrolsAnswerSooner() {
        assertEquals(1.0, StoryEffects.patrolShare(reputation));
        reputation.adjust(StoryEffects.FEDERATION, 100.0);
        assertTrue(StoryEffects.patrolShare(reputation) < 1.0);
    }

    @Test
    void aFriendlySyndicateAsksForLess() {
        assertEquals(1.0, StoryEffects.tributeShare(reputation));
        reputation.adjust(StoryEffects.SYNDICATE, 100.0);
        assertTrue(StoryEffects.tributeShare(reputation) < 1.0);
    }

    @Test
    void friendlyScavengersLeaveTheCompanyAlone() {
        Random random = new Random(3);
        assertFalse(StoryEffects.leavesAlone(reputation, "SCAVENGERS", random));
        reputation.adjust("SCAVENGERS", 100.0);
        assertTrue(StoryEffects.leavesAlone(reputation, "SCAVENGERS", random));
        assertFalse(StoryEffects.leavesAlone(reputation, "VOID", random));
    }

    @Test
    void theShareIsTheBestBandsAtOrBelow() {
        Map<StandingBand, Double> shares = Map.of(StandingBand.FRIENDLY, 0.8, StandingBand.ALLIED, 0.6);
        assertEquals(1.0, ReputationRules.Effects.shareAt(shares, StandingBand.NEUTRAL));
        assertEquals(0.8, ReputationRules.Effects.shareAt(shares, StandingBand.FRIENDLY));
        assertEquals(0.6, ReputationRules.Effects.shareAt(shares, StandingBand.ALLIED));
    }
}
