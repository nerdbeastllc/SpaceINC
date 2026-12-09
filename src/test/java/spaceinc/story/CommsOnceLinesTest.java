package spaceinc.story;

import spaceinc.config.CommsRules;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A full comms queue drops chatter, but never a line said once a game. */
class CommsOnceLinesTest {
    private static final float[] WHITE = {1f, 1f, 1f};
    private static final CommsRules.Line HELLO = new CommsRules.Line("OKAFOR", "vo_okafor_hello_01", "Hello.");
    private static final int WAITING = 3;

    private final CommsLog log = new CommsLog(20);
    private final Comms comms = new Comms(rules(), log, new Random(1));

    private static CommsRules.Line line(String speaker, String file) {
        return new CommsRules.Line(speaker, file, file.toUpperCase());
    }

    private static CommsRules rules() {
        Map<String, CommsRules.Speaker> speakers = Map.of(
            "LEDGER", new CommsRules.Speaker("LEDGER", "LEDGER", "AI", null, WHITE, null),
            "OKAFOR", new CommsRules.Speaker("OKAFOR", "OKAFOR", "BUREAU", "FEDERATION", WHITE, HELLO));
        Map<StoryEvent, List<CommsRules.Pool>> events = Map.of(
            StoryEvent.HOSTILE_KILLED, List.of(new CommsRules.Pool("LEDGER", null, false, 0, List.of(line("LEDGER", "chatter")))),
            StoryEvent.RELAY_FOUND, List.of(new CommsRules.Pool("LEDGER", null, true, 0, List.of(line("LEDGER", "relay")))),
            StoryEvent.STRUCTURE_COMPLETE, List.of(new CommsRules.Pool("OKAFOR", null, false, 0, List.of(line("OKAFOR", "built")))));
        return new CommsRules(5.0, 20, WAITING, 1000, new double[] {1, 2}, speakers, events);
    }

    private void fillTheQueue() {
        for (int i = 0; i < WAITING; i++) comms.react(StoryEvent.HOSTILE_KILLED, null, i);
    }

    private List<String> drain() {
        List<String> files = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            comms.update(10.0, i * 10.0);
            if (comms.showing() != null && (files.isEmpty() || !files.getLast().equals(comms.showing().resource()))) {
                files.add(comms.showing().resource());
            }
        }
        return files;
    }

    @Test
    void aOnceLineJoinsAFullQueueAndIsHeard() {
        fillTheQueue();

        comms.react(StoryEvent.RELAY_FOUND, null, 5);

        assertTrue(comms.said().contains("relay"));
        assertTrue(drain().contains("/audio/voice/ledger/relay.mp3"));
    }

    @Test
    void chatterIsStillDroppedWhenTheQueueIsFull() {
        fillTheQueue();

        comms.react(StoryEvent.HOSTILE_KILLED, null, 5);
        drain();

        assertEquals(WAITING, log.newestFirst().size());
    }

    @Test
    void anIntroductionDroppedWithItsLineCanStillBeSaidLater() {
        fillTheQueue();

        comms.react(StoryEvent.STRUCTURE_COMPLETE, null, 5);

        assertFalse(comms.said().contains(HELLO.file()));
    }
}
