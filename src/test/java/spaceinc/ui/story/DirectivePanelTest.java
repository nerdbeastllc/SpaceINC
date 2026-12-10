package spaceinc.ui.story;

import spaceinc.directive.Directive;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Between THE CODES and the ending the objective panel shows where to choose, and what Rewrite still needs. */
class DirectivePanelTest {
    private final GameState s = TestGames.sol();

    @Test
    void hiddenBeforeTheCodes() {
        assertFalse(DirectivePanel.shown(s));
    }

    @Test
    void shownOnceTheCodesAreDone() {
        s.story.missions.settle(DirectivePanel.CODES);

        assertTrue(DirectivePanel.shown(s));
    }

    @Test
    void hiddenOnceAnEndingIsChosen() {
        s.story.missions.settle(DirectivePanel.CODES);
        s.directive.restore(new Directive.Saved("REWRITE", 0.0));

        assertFalse(DirectivePanel.shown(s));
    }

    @Test
    void listsEachConditionMetOrNot() {
        s.story.tours.restore(Map.of());
        s.story.missions.settle(DirectivePanel.CODES);
        List<String> lines = DirectivePanel.lines(s);

        assertTrue(lines.contains("REWRITE NEEDS:"));
        assertTrue(lines.stream().anyMatch(l -> l.equals("NOT YET: A LEVIATHAN SEEN")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("NOT YET: HOLDOUTS FRIENDLY OR BETTER")));
    }
}
