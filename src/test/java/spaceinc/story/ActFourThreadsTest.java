package spaceinc.story;

import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.InductionRules;
import spaceinc.config.MissionRules;
import spaceinc.directive.Directive;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The threads after the Directive (story pass 4c): one pair per ending, then THE ELDEST. */
class ActFourThreadsTest {
    static final String CLAIMS = "CLAIMS";
    static final String TOLL_KV = "THE_TOLL_RETURNS_KV";
    static final String TOLL_HOLDOUTS = "THE_TOLL_RETURNS_HOLDOUTS";
    static final String WORKS = "WORKS_ORDER";
    static final String QUESTION = "HOLDOUT_QUESTION";
    static final String MIGRATION = "THE_MIGRATION";
    static final String LONG_WAY = "THE_LONG_WAY_ROUND";
    static final String ELDEST = "THE_ELDEST";

    /** A rank 5 company after an ending chosen at play time 0, these missions done and choices made. */
    private static GameState game(String ending, Map<String, String> choices, String... done) {
        GameState s = TestGames.in("SOL");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("RIGEL_LINE", "FOUNDRY"), List.of(), -1.0));
        s.directive.restore(new Directive.Saved(ending, 0.0));
        Map<String, Mission.Saved> saved = new HashMap<>();
        for (String id : done) saved.put(id, new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0));
        s.story.missions.restore(new Missions.Saved(saved, choices));
        return s;
    }

    private static boolean due(GameState s, String id) {
        return s.story.missions.get(id).isDue(s, s.story.missions::isDone);
    }

    private static void minutes(GameState s, double minutes) {
        s.playClock.restore(minutes * 60.0);
    }

    @Test
    void eachEndingOpensItsOwnThreadAnHourOn() {
        GameState shut = game("SHUT_DOWN", Map.of());
        GameState command = game("TAKE_COMMAND", Map.of());
        GameState rewrite = game("REWRITE", Map.of());
        assertFalse(due(shut, CLAIMS));

        for (GameState s : List.of(shut, command, rewrite)) minutes(s, 61);

        assertTrue(due(shut, CLAIMS));
        assertFalse(due(shut, WORKS));
        assertTrue(due(command, WORKS));
        assertFalse(due(command, MIGRATION));
        assertTrue(due(rewrite, MIGRATION));
        assertFalse(due(rewrite, CLAIMS));
    }

    @Test
    void theTollReturnsForWhoeverHoldsTheRights() {
        GameState kv = game("SHUT_DOWN", Map.of("CLAIMS.rights", "KESSLER_VANCE"), CLAIMS);
        GameState holdouts = game("SHUT_DOWN", Map.of("CLAIMS.rights", "HOLDOUTS"), CLAIMS);
        due(kv, TOLL_KV);
        due(holdouts, TOLL_HOLDOUTS);

        minutes(kv, 21);
        minutes(holdouts, 21);

        assertTrue(due(kv, TOLL_KV));
        assertFalse(due(kv, TOLL_HOLDOUTS));
        assertTrue(due(holdouts, TOLL_HOLDOUTS));
        assertFalse(due(holdouts, TOLL_KV));
    }

    @Test
    void bothTollsShareTheirStepsAndReward() {
        MissionRules rules = MissionRules.get();

        assertEquals(rules.mission(TOLL_KV).steps(), rules.mission(TOLL_HOLDOUTS).steps());
        assertEquals("frontier_after_shut_down", rules.mission(TOLL_KV).reward().archive());
        assertEquals("terms", rules.mission(TOLL_KV).steps().get(2).onlyIfStep());
        assertEquals("WAR", rules.mission(TOLL_KV).steps().get(2).onlyIfOption());
    }

    /** A toll mission at its terms, the choice made: INVOICE ends it, WAR goes on to the outpost. */
    private static GameState atTerms(String option) {
        GameState s = game("SHUT_DOWN", Map.of("CLAIMS.rights", "KESSLER_VANCE"), CLAIMS);
        Map<String, Mission.Saved> saved = new HashMap<>(s.story.missions.saved().missions());
        saved.put(TOLL_KV, new Mission.Saved(Mission.Status.RUNNING, 1, 0, -1.0));
        s.story.missions.restore(new Missions.Saved(saved, Map.of("CLAIMS.rights", "KESSLER_VANCE")));
        s.story.missions.resume(s);
        s.credits = 100_000;
        s.story.missions.press(s, option);
        s.story.missions.press(s, option);
        return s;
    }

    @Test
    void payingTheInvoiceSkipsTheWar() {
        GameState s = atTerms("INVOICE");

        assertTrue(s.story.missions.isDone(TOLL_KV));
        // The invoice, the mission's pay, and the FRONTIER AFTER chain finished by its one entry.
        assertEquals(100_000 - 75_000 + 50_000 + 75_000, s.credits);
        assertTrue(s.discoveries.archive.isUnlocked("frontier_after_shut_down"));
    }

    @Test
    void refusingItGoesToWar() {
        GameState s = atTerms("WAR");

        assertFalse(s.story.missions.isDone(TOLL_KV));
        assertEquals("WAR", s.story.missions.choice(TOLL_KV, "terms"));
        assertEquals(2, s.story.missions.get(TOLL_KV).saved().step());
    }

    @Test
    void theHoldoutQuestionFollowsTheWorksOrder() {
        GameState s = game("TAKE_COMMAND", Map.of("WORKS_ORDER.quotas", "HIGH"), WORKS);
        due(s, QUESTION);
        minutes(s, 21);

        assertTrue(due(s, QUESTION));
        assertFalse(due(game("TAKE_COMMAND", Map.of()), QUESTION));
    }

    @Test
    void theEldestCallsHalfAnHourAfterShutDownOrTakeCommand() {
        GameState s = game("SHUT_DOWN", Map.of());
        minutes(s, 29);
        assertFalse(due(s, ELDEST));

        minutes(s, 31);

        assertTrue(due(s, ELDEST));
    }

    @Test
    void afterRewriteItWaitsForTheLongWayRound() {
        GameState waiting = game("REWRITE", Map.of());
        GameState done = game("REWRITE", Map.of(), MIGRATION, LONG_WAY);
        minutes(waiting, 61);
        minutes(done, 61);

        assertFalse(due(waiting, ELDEST));
        assertTrue(due(done, ELDEST));
        minutes(waiting, 181);
        assertTrue(due(waiting, ELDEST));
    }

    @Test
    void aChosenGoalIsMetByThatOptionOnly() {
        GameState s = game("SHUT_DOWN", Map.of("CLAIMS.rights", "HOLDOUTS"));

        assertTrue(chosen(s, "CLAIMS.rights.HOLDOUTS"));
        assertFalse(chosen(s, "CLAIMS.rights.KESSLER_VANCE"));
        assertNull(GoalKind.CHOSEN.problemWith("CLAIMS.rights.HOLDOUTS"));
        assertNotNull(GoalKind.CHOSEN.problemWith("CLAIMS.rights"));
    }

    private static boolean chosen(GameState s, String target) {
        InductionRules.Goal goal = new InductionRules.Goal(GoalKind.CHOSEN, target, 1.0);
        return GoalKind.CHOSEN.met(s, goal, StepStart.of(s, goal));
    }
}
