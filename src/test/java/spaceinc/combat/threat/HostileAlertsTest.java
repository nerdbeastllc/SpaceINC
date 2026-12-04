package spaceinc.combat.threat;

import spaceinc.game.GameState;
import spaceinc.story.CommsMessage;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** LEDGER speaks up whenever hostile ships enter the system, with a line for how they came. */
class HostileAlertsTest {
    private final GameState s = TestGames.in("VEGA");

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
    }

    /** The voice files LEDGER has said, once the comms card has shown everything waiting. */
    private List<String> said() {
        for (int i = 0; i < 6; i++) s.story.comms.update(20.0, s.playClock.seconds());
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList();
    }

    private void assertSaid(String kind) {
        List<String> files = said();
        assertTrue(files.stream().anyMatch(f -> f.contains("vo_ledger_hostiles_" + kind + "_")), files.toString());
    }

    @Test
    void aSquadAfterTheDrones() {
        ThreatEvents.harass(s);
        assertSaid("squad");
    }

    @Test
    void aRaidArriving() {
        ThreatEvents.launch(s, new PendingRaid(0.0, 45.0, 0.0));
        assertSaid("raid");
    }

    @Test
    void anAmbush() {
        FrontierEvents.spring(s);
        assertSaid("ambush");
    }

    @Test
    void aPatrol() {
        FrontierEvents.patrol(s);
        assertSaid("patrol");
    }
}
