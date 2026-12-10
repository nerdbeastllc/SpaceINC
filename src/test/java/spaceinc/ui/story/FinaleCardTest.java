package spaceinc.ui.story;

import spaceinc.company.Company;
import spaceinc.directive.Directive;
import spaceinc.directive.Epilogue;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** After THE ELDEST: a closing card, THE FRONTIER IS YOURS, with the company's top rank under it. */
class FinaleCardTest {
    private static final String ELDEST = "THE_ELDEST";
    private static final String TITLE = "THE FRONTIER IS YOURS";

    private GameState s;

    @BeforeEach
    void anEndingChosen() {
        s = TestGames.sol();
        s.company.restore(new Company.Saved(6, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.directive.restore(new Directive.Saved("REWRITE", 0.0));
    }

    @Test
    void theEpilogueHasNoClosingCardBeforeTheEldest() {
        assertFalse(Epilogue.finaleReached(s));
        assertEquals(s.directive.rules.epilogue(s.directive.ending()).size(), Epilogue.cards(s).size());
    }

    @Test
    void theEldestDoneOpensTheClosingCard() {
        s.story.missions.settle(ELDEST);

        Epilogue.missionDone(s, ELDEST);

        assertTrue(Epilogue.showingFinale(s));
        assertEquals(TITLE, EndingCard.title(s));
        assertEquals("COMPANY RANK 6: SOVEREIGN CHARTER", EndingCard.rankBadge(s));
    }

    @Test
    void anotherMissionDoesNotOpenIt() {
        s.story.missions.settle(ELDEST);

        Epilogue.missionDone(s, "LOT_7");

        assertFalse(Epilogue.showingFinale(s));
    }

    @Test
    void aReplayEndsWithTheClosingCard() {
        s.story.missions.settle(ELDEST);
        List<?> cards = Epilogue.cards(s);

        assertEquals(s.directive.rules.epilogue(s.directive.ending()).size() + 1, cards.size());
        assertEquals(s.directive.rules.finale().card(), cards.get(cards.size() - 1));
    }
}
