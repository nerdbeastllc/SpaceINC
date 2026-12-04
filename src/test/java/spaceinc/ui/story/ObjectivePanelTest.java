package spaceinc.ui.story;

import spaceinc.game.GameState;
import spaceinc.story.Induction;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The induction's panel on the HUD. */
class ObjectivePanelTest {
    private final GameState s = TestGames.sol();

    private boolean click(WindowRect button) {
        return ObjectivePanel.click(s, button.x() + 4f, button.y() + 4f);
    }

    @Test
    void thereIsNoPanelInAGameWithoutTheTour() {
        assertFalse(click(ObjectivePanel.takeButton(s)));
        assertEquals(Induction.Status.NONE, s.story.induction.status());
    }

    @Test
    void theOfferCanBeTaken() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);

        assertTrue(click(ObjectivePanel.takeButton(s)));

        assertEquals(Induction.Status.RUNNING, s.story.induction.status());
    }

    @Test
    void theOfferCanBeTurnedDown() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);

        click(ObjectivePanel.rightButton(s));

        assertEquals(Induction.Status.SKIPPED, s.story.induction.status());
    }

    @Test
    void skippingARunningTourTakesASecondClick() {
        s.story.induction.take(s);

        click(ObjectivePanel.rightButton(s));
        assertEquals(Induction.Status.RUNNING, s.story.induction.status());
        click(ObjectivePanel.rightButton(s));

        assertEquals(Induction.Status.SKIPPED, s.story.induction.status());
    }

    @Test
    void aClickElsewhereOnThePanelCancelsTheSkip() {
        s.story.induction.take(s);
        click(ObjectivePanel.rightButton(s));

        assertTrue(ObjectivePanel.click(s, ObjectivePanel.X + 200f, ObjectivePanel.TOP + 10f));
        click(ObjectivePanel.rightButton(s));

        assertEquals(Induction.Status.RUNNING, s.story.induction.status());
    }

    @Test
    void theFinishedTourIsClosedWithAButtonThatSaysSo() {
        s.story.induction.restore(new Induction.Saved(Induction.Status.HOMEWORK, 0, false));
        assertEquals("CLOSE", ObjectivePanel.rightLabel(s));

        click(ObjectivePanel.rightButton(s));

        assertEquals(Induction.Status.DONE, s.story.induction.status());
    }

    @Test
    void clicksAwayFromThePanelAreLeftForTheGame() {
        s.story.induction.take(s);

        assertFalse(ObjectivePanel.click(s, s.winWidth - 5f, s.winHeight - 5f));
    }

    @Test
    void thePanelIsHiddenUnderTheGalaxyMap() {
        StoryEvents.begin(s, StoryEvent.NEW_GAME);
        s.galaxyMapOpen = true;

        assertFalse(click(ObjectivePanel.takeButton(s)));
    }
}
