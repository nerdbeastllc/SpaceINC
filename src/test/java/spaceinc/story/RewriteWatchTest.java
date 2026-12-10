package spaceinc.story;

import spaceinc.directive.Directive;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER says so when the Holdouts fall below what Rewrite needs, between THE CODES and the ending only. */
class RewriteWatchTest {
    private static final String NUDGE = "vo_ledger_rewrite_slipping_01";

    private final GameState s = begun();

    private static GameState begun() {
        GameState s = TestGames.sol();
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        return s;
    }

    private void standing(double value) {
        s.story.reputation.adjust(RewriteWatch.FACTION, value - s.story.reputation.of(RewriteWatch.FACTION));
    }

    /** Friendly, then cooler, with the watch looking each time. */
    private void slip() {
        standing(30.0);
        s.story.rewrite.notice(s);
        standing(5.0);
        s.story.rewrite.notice(s);
    }

    /** True if the nudge was queued or said: the comms run on until the queue is empty. */
    private boolean nudged() {
        for (int i = 0; i < 120; i++) s.story.comms.update(5.0, i * 5.0);
        return s.story.log.newestFirst().stream().anyMatch(m -> m.resource() != null && m.resource().contains(NUDGE));
    }

    @Test
    void slippingAfterTheCodesIsNudged() {
        s.story.missions.settle(RewriteWatch.CODES);

        slip();

        assertTrue(nudged());
    }

    @Test
    void slippingBeforeTheCodesIsNotNudged() {
        slip();

        assertFalse(nudged());
    }

    @Test
    void slippingAfterTheEndingIsNotNudged() {
        s.story.missions.settle(RewriteWatch.CODES);
        s.directive.restore(new Directive.Saved("SHUT_DOWN", 0.0));

        slip();

        assertFalse(nudged());
    }

    @Test
    void aGameLoadedCoolIsNotToldOff() {
        s.story.missions.settle(RewriteWatch.CODES);
        standing(5.0);

        s.story.rewrite.notice(s);

        assertFalse(nudged());
    }
}
