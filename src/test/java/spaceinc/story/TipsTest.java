package spaceinc.story;

import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER's tips: each said once a game, only when the game is calm, with a gap between them. */
class TipsTest {
    private final GameState s = TestGames.sol();
    private final Tips tips = s.story.tips;
    private double clock;

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(java.util.Map.of());
        s.story.induction.restore(new Induction.Saved(Induction.Status.DONE, 0, false));
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
        s.ship.fitting.clear();
        s.settings.setLedgerTips(true);
        s.credits = 0;
    }

    /** Lets this much play time pass, then looks at the tips. */
    private void after(double seconds) {
        clock += seconds;
        s.playClock.restore(clock);
        tips.notice(s);
    }

    private List<String> said() {
        for (int i = 0; i < 6; i++) s.story.comms.update(30.0, clock);
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList();
    }

    @Test
    void theRecyclerTipComesAtFiftyThousandCreditsAndOnlyOnce() {
        s.credits = 49_999;
        after(2.0);
        assertTrue(said().isEmpty());

        s.credits = 50_000;
        after(2.0);
        List<String> lines = said();
        assertEquals(1, lines.size());
        assertTrue(lines.getFirst().contains("vo_ledger_tip_recycler_01"));
        assertTrue(tips.said(s, "recycler"));
        assertTrue(s.story.comms.said().contains(Tips.KEY + "recycler"), "kept with the lines said once, so it is saved");

        after(3600.0);
        assertEquals(1, said().size());
    }

    @Test
    void noRecyclerTipIfOneIsOwned() {
        TestGames.give(s.ship.inventory, "MOD_ATMOSPHERIC_RECYCLER", 1);
        s.credits = 60_000;
        after(2.0);
        assertTrue(said().isEmpty());
    }

    @Test
    void theSecondMinerTipWaitsForTheGapAndIsNotNeededWithTwoMiners() {
        int miners = GoalChecks.dronesOwned(s, "MINING");
        while (miners++ < 1) AutomationKit.drone(s, "MINING");
        TestGames.give(s.ship.inventory, "MOD_ATMOSPHERIC_RECYCLER", 1);
        s.credits = 130_000;
        after(2.0);
        assertTrue(said().getFirst().contains("vo_ledger_tip_second_miner_01"));

        GameState two = TestGames.sol();
        StoryEvents.begin(two, StoryEvent.LOAD_GAME);
        two.story.induction.restore(new Induction.Saved(Induction.Status.DONE, 0, false));
        while (GoalChecks.dronesOwned(two, "MINING") < 2) AutomationKit.drone(two, "MINING");
        TestGames.give(two.ship.inventory, "MOD_ATMOSPHERIC_RECYCLER", 1);
        two.credits = 130_000;
        two.playClock.restore(5.0);
        two.story.tips.notice(two);
        assertFalse(two.story.tips.said(two, "second_miner"));
    }

    @Test
    void twoTipsDueAtOnceComeAGapApart() {
        while (GoalChecks.dronesOwned(s, "MINING") < 1) AutomationKit.drone(s, "MINING");
        s.credits = 130_000;
        after(2.0);
        assertTrue(tips.said(s, "recycler"));
        assertFalse(tips.said(s, "second_miner"));
        after(60.0);
        assertFalse(tips.said(s, "second_miner"));
        after(4 * 60.0);
        assertTrue(tips.said(s, "second_miner"));
    }

    @Test
    void noTipsUntilTheInductionIsOverOrDuringATourOrWhenTurnedOff() {
        s.credits = 60_000;
        s.story.induction.restore(new Induction.Saved(Induction.Status.RUNNING, 3, false));
        after(2.0);
        assertFalse(tips.said(s, "recycler"));

        s.story.induction.restore(new Induction.Saved(Induction.Status.SKIPPED, 0, false));
        s.story.tours.get("combat_training").restore(new Induction.Saved(Induction.Status.OFFERED, 0, false));
        after(2.0);
        assertFalse(tips.said(s, "recycler"));

        s.story.tours.get("combat_training").restore(Induction.Saved.NONE);
        s.galaxyMapOpen = true;
        after(2.0);
        assertFalse(tips.said(s, "recycler"));

        s.galaxyMapOpen = false;
        s.settings.setLedgerTips(false);
        after(2.0);
        assertFalse(tips.said(s, "recycler"));

        s.settings.setLedgerTips(true);
        after(2.0);
        assertTrue(tips.said(s, "recycler"));
    }

    @Test
    void theConsoleCanSayATipNowAndForgetThem() {
        assertTrue(tips.sayNow(s, "second_miner"));
        assertFalse(tips.sayNow(s, "nope"));
        assertTrue(tips.said(s, "second_miner"));
        tips.forgetAll(s);
        assertFalse(tips.said(s, "second_miner"));
    }
}
