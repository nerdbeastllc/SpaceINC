package spaceinc.story;

import spaceinc.config.CommsRules;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommsTest {
    private static final float[] WHITE = {1f, 1f, 1f};
    private static final CommsRules.Line HELLO = new CommsRules.Line("OKAFOR", "vo_okafor_hello_01", "Hello.");

    private final FakeVoice voice = new FakeVoice();
    private final CommsLog log = new CommsLog(10);

    private static CommsRules.Line ledger(String file) {
        return new CommsRules.Line("LEDGER", file, file.toUpperCase());
    }

    private static CommsRules.Pool pool(String speaker, String subject, boolean once, double cooldown, CommsRules.Line... lines) {
        return new CommsRules.Pool(speaker, subject, once, cooldown, List.of(lines));
    }

    private static CommsRules rules(Map<StoryEvent, List<CommsRules.Pool>> events) {
        Map<String, CommsRules.Speaker> speakers = Map.of(
            "LEDGER", new CommsRules.Speaker("LEDGER", "LEDGER", "AI", null, WHITE, null),
            "OKAFOR", new CommsRules.Speaker("OKAFOR", "OKAFOR", "BUREAU", "FEDERATION", WHITE, HELLO));
        return new CommsRules(5.0, 10, 3, 1000, new double[] {1, 2}, speakers, events);
    }

    private Comms comms(Map<StoryEvent, List<CommsRules.Pool>> events) {
        Comms comms = new Comms(rules(events), log, new Random(1));
        comms.hearOn(voice);
        return comms;
    }

    /** Shows every waiting message in turn. @return their files, in order */
    private static List<String> drain(Comms comms) {
        List<String> files = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            comms.update(10.0, i * 10.0);
            if (comms.showing() != null && (files.isEmpty() || !files.get(files.size() - 1).equals(comms.showing().resource()))) {
                files.add(comms.showing().resource());
            }
        }
        return files;
    }

    @Test
    void aOncePoolIsSaidOnceThenTheNextPoolSpeaks() {
        Comms comms = comms(Map.of(StoryEvent.STRUCTURE_COMPLETE, List.of(
            pool("LEDGER", null, true, 0, ledger("first")),
            pool("LEDGER", null, false, 0, ledger("again")))));

        comms.react(StoryEvent.STRUCTURE_COMPLETE, null, 0);
        comms.react(StoryEvent.STRUCTURE_COMPLETE, null, 1);

        assertEquals(List.of("/audio/voice/ledger/first.mp3", "/audio/voice/ledger/again.mp3"), drain(comms));
        assertTrue(comms.said().contains("first"));
    }

    @Test
    void aPoolForAnotherSubjectStaysQuiet() {
        Comms comms = comms(Map.of(StoryEvent.HOSTILE_KILLED, List.of(pool("LEDGER", "SCAVENGERS", false, 0, ledger("skiff")))));

        comms.react(StoryEvent.HOSTILE_KILLED, "VOID", 0);
        comms.update(0.1, 0);

        assertNull(comms.showing());
    }

    @Test
    void aPoolIsQuietUntilItsCooldownIsOver() {
        Comms comms = comms(Map.of(StoryEvent.DRONE_DESTROYED, List.of(pool("LEDGER", null, false, 60, ledger("lost")))));

        comms.react(StoryEvent.DRONE_DESTROYED, null, 0);
        comms.react(StoryEvent.DRONE_DESTROYED, null, 30);
        comms.react(StoryEvent.DRONE_DESTROYED, null, 61);

        drain(comms);

        assertEquals(2, log.newestFirst().size());
    }

    @Test
    void aSpeakerIntroducesThemselvesTheFirstTimeOnly() {
        CommsRules.Line contract = new CommsRules.Line("OKAFOR", "vo_okafor_contract_01", "Approved.");
        Comms comms = comms(Map.of(StoryEvent.PATROL_CONTRACT, List.of(pool("OKAFOR", null, false, 0, contract))));

        comms.react(StoryEvent.PATROL_CONTRACT, null, 0);
        comms.react(StoryEvent.PATROL_CONTRACT, null, 1);

        assertEquals(List.of(HELLO.resource(), contract.resource()), drain(comms));
        assertEquals(3, log.newestFirst().size());
    }

    @Test
    void eachSpeakerSaysOneLineForAnEvent() {
        CommsRules.Line paid = new CommsRules.Line("OKAFOR", "vo_okafor_paid_01", "Paid.");
        Comms comms = comms(Map.of(StoryEvent.TRIBUTE_PAID, List.of(
            pool("LEDGER", null, false, 0, ledger("one")),
            pool("LEDGER", null, false, 0, ledger("two")),
            pool("OKAFOR", null, false, 0, paid))));
        comms.restore(java.util.Set.of(HELLO.file()));

        comms.react(StoryEvent.TRIBUTE_PAID, null, 0);

        assertEquals(List.of("/audio/voice/ledger/one.mp3", paid.resource()), drain(comms));
    }

    @Test
    void messagesPastTheWaitingLimitAreDropped() {
        Comms comms = comms(Map.of(StoryEvent.RUMOUR, List.of(pool("LEDGER", null, false, 0, ledger("a"), ledger("b")))));

        for (int i = 0; i < 6; i++) comms.react(StoryEvent.RUMOUR, null, i);

        drain(comms);

        assertEquals(3, log.newestFirst().size());
    }

    @Test
    void theCardStaysUpWhileTheVoiceIsSpeaking() {
        Comms comms = comms(Map.of(StoryEvent.BIG_SALE, List.of(pool("LEDGER", null, false, 0, ledger("sale")))));
        comms.react(StoryEvent.BIG_SALE, null, 0);

        comms.update(0.1, 0);
        voice.speaking = true;
        comms.update(30.0, 30);

        assertEquals("/audio/voice/ledger/sale.mp3", comms.showing().resource());
        assertEquals(List.of("/audio/voice/ledger/sale.mp3"), voice.said);
        voice.speaking = false;
        comms.update(0.1, 30);
        assertNull(comms.showing());
    }

    @Test
    void theSameLineIsNotPickedTwiceInARow() {
        Comms comms = comms(Map.of(StoryEvent.RUMOUR, List.of(pool("LEDGER", null, false, 0, ledger("a"), ledger("b")))));

        String last = "";
        for (int i = 0; i < 8; i++) {
            comms.react(StoryEvent.RUMOUR, null, i);
            comms.update(100.0, i);
            String now = comms.showing().resource();
            assertTrue(!now.equals(last), "repeated " + now);
            last = now;
        }
    }

    static final class FakeVoice implements VoiceOut {
        final List<String> said = new ArrayList<>();
        boolean speaking;

        @Override public void say(String resource) { said.add(resource); }
        @Override public boolean speaking() { return speaking; }
    }
}
