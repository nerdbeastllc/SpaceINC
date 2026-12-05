package spaceinc.directive;

import spaceinc.config.DirectiveRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameState;
import spaceinc.story.CommsMessage;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The epilogue once an ending is chosen: three voiced cards in turn, and seen again on request. */
class EpilogueTest {
    private static GameState chosen(Ending ending) {
        GameState s = TestGames.in("CRAB");
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.story.comms.restore(Set.of());
        s.directive.choose(s, ending);
        return s;
    }

    /** Lets the comms card show everything waiting. @return every line heard, oldest first */
    private static List<String> heard(GameState s) {
        for (int i = 0; i < 12; i++) StoryEvents.update(s, 30f, false);
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList().reversed();
    }

    private static boolean says(List<String> files, String line) {
        return files.stream().anyMatch(f -> f.contains(line));
    }

    @Test
    void everyEndingHasTheRelayTheFrontierAndTheCompany() {
        DirectiveRules rules = DirectiveRules.get();
        Map<Ending, String> frontier = Map.of(Ending.SHUT_DOWN, "VANCE", Ending.TAKE_COMMAND, "SORENSEN", Ending.REWRITE, "OKAFOR");

        for (Ending ending : Ending.values()) {
            List<DirectiveRules.EpilogueCard> cards = rules.epilogue(ending);
            assertEquals(List.of("THE RELAY", "THE FRONTIER", "THE COMPANY"), cards.stream().map(DirectiveRules.EpilogueCard::title).toList());
            assertEquals("FOREMAN", cards.get(0).said().speaker());
            assertEquals(frontier.get(ending), cards.get(1).said().speaker());
            assertEquals("LEDGER", cards.get(2).said().speaker());
        }
    }

    @Test
    void choosingAnEndingOpensItsFirstCardAndSpeaksIt() {
        GameState s = chosen(Ending.SHUT_DOWN);

        assertEquals(0, s.storyWindows.epilogueCard);
        assertSame(DirectiveRules.get().epilogue(Ending.SHUT_DOWN).get(0), Epilogue.showing(s));
        assertTrue(says(heard(s), "vo_foreman_epilogue_shut_down_01"));
    }

    @Test
    void goOnMovesThroughTheCardsAndClosesAfterTheLast() {
        GameState s = chosen(Ending.REWRITE);

        Epilogue.next(s);
        assertEquals(1, s.storyWindows.epilogueCard);
        Epilogue.next(s);
        assertEquals(2, s.storyWindows.epilogueCard);
        Epilogue.next(s);

        assertEquals(-1, s.storyWindows.epilogueCard);
        assertNull(Epilogue.showing(s));
        List<String> heard = heard(s);
        assertTrue(says(heard, "vo_okafor_epilogue_rewrite_01"));
        assertTrue(says(heard, "vo_ledger_epilogue_rewrite_01"));
    }

    @Test
    void theSideThatLosesOrWinsMostHasTheLastWord() {
        assertTrue(says(heard(chosen(Ending.SHUT_DOWN)), "vo_vance_chosen_shut_down_01"));
        assertTrue(says(heard(chosen(Ending.TAKE_COMMAND)), "vo_sorensen_chosen_take_command_01"));
        assertTrue(says(heard(chosen(Ending.REWRITE)), "vo_sorensen_chosen_rewrite_01"));
    }

    @Test
    void itCanBeSeenAgainButNotBeforeAnEnding() {
        GameState s = chosen(Ending.TAKE_COMMAND);
        s.storyWindows.closeAll();

        Epilogue.replay(s);
        assertEquals(0, s.storyWindows.epilogueCard);

        GameState unsettled = TestGames.in("CRAB");
        Epilogue.replay(unsettled);
        assertEquals(-1, unsettled.storyWindows.epilogueCard);
    }
}
