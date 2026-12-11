package spaceinc.story;

import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.CommsRules;
import spaceinc.config.MissionRules;
import spaceinc.directive.Relay;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FREE PLAY: every game system, but no plot. STORY is the same game with the plot. */
class FreePlayTest {
    /** A rank 5 company in a system with the Foundry won, in this mode. */
    private static GameState game(String system, GameMode mode) {
        GameState s = TestGames.in(system);
        s.mode = mode;
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.tours.restore(Map.of());
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("RIGEL_LINE", "FOUNDRY"), List.of(), -1.0));
        return s;
    }

    private static void tick(GameState s) {
        StoryEvents.update(s, 0.1f, false);
    }

    private static CommsRules.Line lineOf(String speaker) {
        return MissionRules.get().missions().stream().flatMap(m -> m.allLines().stream())
            .filter(l -> speaker.equals(l.speaker())).findFirst().orElseThrow();
    }

    /** The comms card after this line is asked for. */
    private static CommsMessage heard(GameState s, CommsRules.Line line) {
        tick(s);
        s.story.comms.insist(line, 0.0);
        s.story.comms.update(30.0, 30.0);
        for (int i = 0; i < 20 && s.story.comms.showing() != null && !line.speaker().equals(s.story.comms.showing().speaker()); i++) {
            s.story.comms.update(30.0, 30.0 + i * 30.0);
        }
        return s.story.comms.showing();
    }

    @Test
    void noStoryMissionIsOffered() {
        GameState story = game("SOL", GameMode.STORY);
        GameState free = game("SOL", GameMode.FREE_PLAY);
        for (GameState s : List.of(story, free)) {
            s.story.tours.restore(Map.of("induction", new Induction.Saved(Induction.Status.SKIPPED, 0, false)));
        }

        tick(story);
        tick(free);

        assertEquals("THE_PAPERWORK", story.story.missions.shown().id());
        assertNull(free.story.missions.shown());
    }

    @Test
    void thereIsNoRelayAndNoDirective() {
        GameState story = game("CRAB", GameMode.STORY);
        GameState free = game("CRAB", GameMode.FREE_PLAY);

        assertTrue(Relay.isHere(story));
        assertTrue(story.directive.isOpen(story));
        assertFalse(Relay.isHere(free));
        assertNull(Relay.target(free));
        assertFalse(free.directive.isOpen(free));
    }

    @Test
    void foremanNeverTakesNotice() {
        assertTrue(Foreman.speaks(game("SOL", GameMode.STORY)));
        assertFalse(Foreman.speaks(game("SOL", GameMode.FREE_PLAY)));
    }

    @Test
    void theStorysOwnVoicesAreSilent() {
        for (String speaker : FreePlay.SILENT) {
            CommsMessage free = heard(game("SOL", GameMode.FREE_PLAY), lineOf(speaker));
            CommsMessage story = heard(game("SOL", GameMode.STORY), lineOf(speaker));

            assertTrue(free == null || !speaker.equals(free.speaker()), speaker);
            assertEquals(speaker, story.speaker());
        }
    }

    @Test
    void theOtherCharactersStillSpeak() {
        CommsMessage okafor = heard(game("SOL", GameMode.FREE_PLAY), lineOf("OKAFOR"));

        assertEquals("OKAFOR", okafor.speaker());
    }

    @Test
    void theArchiveDecryptsNothing() {
        GameState story = game("SOL", GameMode.STORY);
        GameState free = game("SOL", GameMode.FREE_PLAY);

        assertTrue(story.discoveries.archive.unlock(story, "gate_first"));
        assertFalse(free.discoveries.archive.unlock(free, "gate_first"));
        assertFalse(free.discoveries.archive.isUnlocked("gate_first"));
    }
}
