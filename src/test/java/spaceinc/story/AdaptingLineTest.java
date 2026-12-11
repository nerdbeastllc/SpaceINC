package spaceinc.story;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER remarks on the Void adapting only where the Void flies, and keeps the news until then. */
class AdaptingLineTest {
    private static final String LINE = "vo_ledger_void_adapting";

    private final StoryWatch watch = new StoryWatch();

    private static GameState begun(String systemId) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        return s;
    }

    /** True if the line was queued or said: the comms run on until the queue is empty. */
    private static boolean said(GameState s) {
        for (int i = 0; i < 120; i++) s.story.comms.update(5.0, i * 5.0);
        return s.story.log.newestFirst().stream().anyMatch(m -> m.resource() != null && m.resource().contains(LINE));
    }

    /** Two escapes, enough for the Void to bring one more interceptor. */
    private void escapeTwice(GameState s) {
        watch.settle(s);
        s.combat.threat.escapes = 2.0;
        watch.notice(s);
    }

    @Test
    void whereTheVoidFliesItIsSaid() {
        GameState s = begun("RIGEL");

        escapeTwice(s);

        assertTrue(said(s));
    }

    @Test
    void whereTheVoidDoesNotFlyItWaits() {
        GameState s = begun("SIRIUS_B");

        escapeTwice(s);

        assertFalse(said(s));
    }

    @Test
    void itIsSaidOnReturningToTheVoid() {
        GameState s = begun("SIRIUS_B");
        escapeTwice(s);

        s.currentSystemId = "RIGEL";
        watch.notice(s);

        assertTrue(said(s));
    }
}
