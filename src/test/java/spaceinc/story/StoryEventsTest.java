package spaceinc.story;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The story in a game, with the lines and factions of config/story.yaml. */
class StoryEventsTest {
    private final GameState s = TestGames.sol();

    /** Moves the comms card on until everything waiting has been shown. @return the speakers, in order */
    private List<String> heard() {
        for (int i = 0; i < 12; i++) StoryEvents.update(s, 20f, false);
        return s.story.log.newestFirst().reversed().stream().map(CommsMessage::speaker).toList();
    }

    @Test
    void nothingIsSaidBeforeAGameBegins() {
        StoryEvents.raise(s, StoryEvent.DRONE_DESTROYED);
        StoryEvents.update(s, 1f, false);

        assertNull(s.story.comms.showing());
        assertTrue(s.story.log.isEmpty());
    }

    @Test
    void ledgerGreetsANewGameAndOffersTheInduction() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);

        assertEquals(List.of("LEDGER", "LEDGER"), heard());
        assertTrue(s.story.log.newestFirst().get(1).resource().contains("vo_ledger_new_game_"));
        assertEquals(Induction.Status.OFFERED, s.story.induction.status());
    }

    @Test
    void aLoadedGameNeverOffersTheInduction() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);

        assertEquals(Induction.Status.NONE, s.story.induction.status());
    }

    @Test
    void onlyTheFirstVisitToASystemIsNoted() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.jumpToSystem(s.galaxyMap.findById("CENTAURI"));
        s.jumpToSystem(s.galaxyMap.findById("SOL"));
        s.jumpToSystem(s.galaxyMap.findById("CENTAURI"));

        assertEquals(List.of("LEDGER", "LEDGER"), heard());
    }

    @Test
    void aChangeOfStandingIsSpokenAbout() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);

        StoryEvents.standing(s, StoryEffects.FEDERATION, 30.0);

        assertEquals(List.of("LEDGER", "OKAFOR", "OKAFOR"), heard());
        assertTrue(s.story.log.newestFirst().get(1).text().startsWith("This is Officer Dalia Okafor"));
    }

    @Test
    void killingScavengersAngersThemAndPleasesTheFederation() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);

        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SCAVENGERS");

        assertTrue(s.story.reputation.of("SCAVENGERS") < 0.0);
        assertTrue(s.story.reputation.of(StoryEffects.FEDERATION) > 0.0);
        assertTrue(s.story.reputation.hasMet("SCAVENGERS"));
    }

    @Test
    void firstContactIsNoticedOnce() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        heard();

        s.combat.threat.firstContactDone = true;
        StoryEvents.update(s, 0.1f, false);
        StoryEvents.update(s, 0.1f, false);

        List<CommsMessage> log = s.story.log.newestFirst();
        assertEquals(2, log.size());
        assertTrue(log.get(0).text().startsWith("Scavenger skiffs"));
    }

    @Test
    void aLoadedGameRaisesNothingForWhatWasAlreadySo() {
        s.combat.threat.firstContactDone = true;
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);

        assertEquals(List.of("LEDGER"), heard());
    }

    @Test
    void theStoryGoesIntoASaveAndBack() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);
        StoryEvents.raise(s, StoryEvent.HOSTILE_KILLED, "SCAVENGERS");
        heard();

        Story.Saved saved = spaceinc.save.StorySaves.fromProto(spaceinc.save.StorySaves.toProto(s.story.saved()));
        GameState loaded = TestGames.sol();
        loaded.story.restore(saved);

        assertEquals(s.story.log.newestFirst(), loaded.story.log.newestFirst());
        assertEquals(s.story.reputation.standings(), loaded.story.reputation.standings());
        assertEquals(s.story.reputation.met(), loaded.story.reputation.met());
        assertEquals(s.story.comms.said(), loaded.story.comms.said());
        assertTrue(saved.visited().contains("SOL"));
    }
}
