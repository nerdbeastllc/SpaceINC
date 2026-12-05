package spaceinc.story;

import spaceinc.choir.Choir;
import spaceinc.company.Campaigns;
import spaceinc.config.InductionRules;
import spaceinc.directive.Directive;
import spaceinc.directive.Relay;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The goals story missions add to the tour library. */
class MissionGoalsTest {
    private static boolean met(GameState s, GoalKind kind, String target, double amount) {
        InductionRules.Goal goal = new InductionRules.Goal(kind, target, amount);
        return kind.met(s, goal, StepStart.of(s, goal));
    }

    private static boolean met(GameState s, GoalKind kind, String target) {
        return met(s, kind, target, 1.0);
    }

    @Test
    void inSystemIsTheSystemTheShipIsIn() {
        GameState s = TestGames.in("VEGA");

        assertTrue(met(s, GoalKind.IN_SYSTEM, "VEGA"));
        assertFalse(met(s, GoalKind.IN_SYSTEM, "SOL"));
        assertNotNull(GoalKind.IN_SYSTEM.problemWith("ATLANTIS"));
    }

    @Test
    void nearTheRelayIsWithinItsHailingDistance() {
        GameState s = TestGames.in("CRAB");
        s.ship.position.set(Relay.position());

        assertTrue(met(s, GoalKind.NEAR, "RELAY"));
        s.ship.position.add(5000f, 0f, 0f);
        assertFalse(met(s, GoalKind.NEAR, "RELAY"));
        assertNotNull(GoalKind.NEAR.problemWith("MOON"));
    }

    @Test
    void nearAWellIsCloseToTheWellHere() {
        GameState s = TestGames.in("RIGEL");
        s.ship.position.set(s.wells.here(s).position());

        assertTrue(met(s, GoalKind.NEAR, "WELL"));
        assertFalse(met(TestGames.in("VEGA"), GoalKind.NEAR, "WELL"));
    }

    @Test
    void nearAHerdIsCloseEnoughToGatherFromIt() {
        GameState s = TestGames.in("RIGEL");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.choir.update(s, 0.01f);
        s.ship.position.set(s.choir.herd().centre());

        assertTrue(met(s, GoalKind.NEAR, "HERD"));
        s.ship.position.add(5000f, 0f, 0f);
        assertFalse(met(s, GoalKind.NEAR, "HERD"));
    }

    @Test
    void gentleResinCountsWhatIsGatheredAfterTheStepBegins() {
        GameState s = TestGames.sol();
        s.choir.restore(new Choir.Saved(Map.of(), Map.of(), true, 4));
        InductionRules.Goal goal = new InductionRules.Goal(GoalKind.GENTLE_RESIN, null, 2.0);
        StepStart start = StepStart.of(s, goal);

        assertFalse(GoalKind.GENTLE_RESIN.met(s, goal, start));
        s.choir.restore(new Choir.Saved(Map.of(), Map.of(), true, 6));
        assertTrue(GoalKind.GENTLE_RESIN.met(s, goal, start));
    }

    @Test
    void standingIsABandOrBetter() {
        GameState s = TestGames.sol();

        assertTrue(met(s, GoalKind.STANDING, "HOLDOUTS:HOSTILE"));
        assertFalse(met(s, GoalKind.STANDING, "HOLDOUTS:ALLIED"));
        s.story.reputation.adjust("HOLDOUTS", 200);
        assertTrue(met(s, GoalKind.STANDING, "HOLDOUTS:ALLIED"));
        assertNotNull(GoalKind.STANDING.problemWith("HOLDOUTS:BEST_FRIENDS"));
    }

    @Test
    void aCampaignWonIsWonByAnyEnding() {
        GameState s = TestGames.sol();
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("LANTERN:DEAL"), List.of(), -1.0));

        assertTrue(met(s, GoalKind.CAMPAIGN_WON, "LANTERN"));
        assertFalse(met(s, GoalKind.CAMPAIGN_WON, "FOUNDRY"));
        assertNotNull(GoalKind.CAMPAIGN_WON.problemWith("WATERLOO"));
    }

    @Test
    void anEndingIsTheOneChosenOrAny() {
        GameState s = TestGames.sol();
        assertFalse(met(s, GoalKind.ENDING, "ANY"));

        s.directive.restore(new Directive.Saved("REWRITE", 0.0));

        assertTrue(met(s, GoalKind.ENDING, "ANY", 0.0));
        assertTrue(met(s, GoalKind.ENDING, "REWRITE", 0.0));
        assertFalse(met(s, GoalKind.ENDING, "SHUT_DOWN", 0.0));
    }

    @Test
    void anEndingWaitsTheMinutesSinceItWasChosen() {
        GameState s = TestGames.sol();
        s.directive.restore(new Directive.Saved("REWRITE", 0.0));

        assertFalse(met(s, GoalKind.ENDING, "REWRITE", 60.0));
        s.playClock.restore(3600.0);
        assertTrue(met(s, GoalKind.ENDING, "REWRITE", 60.0));
    }

    @Test
    void theEldestHasDecidedEitherWayOrAsAsked() {
        GameState s = TestGames.sol();
        assertFalse(met(s, GoalKind.ELDEST_DECIDED, null));

        s.directive.restore(new Directive.Saved("REWRITE", 0.0, Map.of(), new spaceinc.directive.Eldest.Saved(120.0, true, true)));

        assertTrue(met(s, GoalKind.ELDEST_DECIDED, null));
        assertTrue(met(s, GoalKind.ELDEST_DECIDED, "STIR"));
        assertFalse(met(s, GoalKind.ELDEST_DECIDED, "CLOSED"));
    }

    @Test
    void rankIsTheCompanysRankOrHigher() {
        GameState s = TestGames.sol();

        assertTrue(met(s, GoalKind.RANK, null, s.company.rank()));
        assertFalse(met(s, GoalKind.RANK, null, s.company.rank() + 1));
    }

    @Test
    void anEventMayNameItsSubject() {
        GameState s = TestGames.sol();
        InductionRules.Goal goal = new InductionRules.Goal(GoalKind.EVENT, "CAMPAIGN_WON:FOUNDRY", 1.0);
        StepStart start = StepStart.of(s, goal);

        start.hear(StoryEvent.CAMPAIGN_WON, "RIGEL_LINE");
        assertFalse(GoalKind.EVENT.met(s, goal, start));
        start.hear(StoryEvent.CAMPAIGN_WON, "FOUNDRY");
        assertTrue(GoalKind.EVENT.met(s, goal, start));
        assertNull(GoalKind.EVENT.problemWith("CAMPAIGN_WON:FOUNDRY"));
        assertNotNull(GoalKind.EVENT.problemWith("PARTY:TONIGHT"));
    }

    @Test
    void aMissionDoneIsOneFinished() {
        GameState s = TestGames.sol();
        s.story.missions.use(MissionConfigs.test());

        assertFalse(met(s, GoalKind.MISSION_DONE, "FIRST"));
        s.story.missions.restore(new Missions.Saved(Map.of("FIRST", new Mission.Saved(Mission.Status.DONE, 2, 0, -1.0)), Map.of()));
        assertTrue(met(s, GoalKind.MISSION_DONE, "FIRST"));
    }
}
