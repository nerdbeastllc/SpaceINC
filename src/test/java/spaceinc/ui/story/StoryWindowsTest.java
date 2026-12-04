package spaceinc.ui.story;

import spaceinc.config.ReputationRules;
import spaceinc.game.GameState;
import spaceinc.story.CommsMessage;
import spaceinc.story.Reputation;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.TankGauges;
import spaceinc.ui.objectlist.ObjectListLayout;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoryWindowsTest {
    @Test
    void textBreaksBetweenWords() {
        assertEquals(List.of("THE QUICK", "BROWN FOX"), TextWrap.lines("the quick brown fox", 10).stream()
            .map(String::toUpperCase).toList());
        assertEquals(List.of("ABCDE", "FGH"), TextWrap.lines("abcdefgh", 5).stream().map(String::toUpperCase).toList());
        assertEquals(List.of(), TextWrap.lines("   ", 5));
    }

    @Test
    void everyCardLineFitsOnTheCard() {
        String longest = "Construction complete. Our first structure. I'd frame the invoice, but we can't afford a frame.";
        for (float width : new float[] {CommsCard.WIDTH, CommsCard.MIN_WIDTH}) {
            for (String line : TextWrap.lines(longest, CommsCard.lineChars(width))) {
                assertTrue(6f * CommsCard.TEXT * line.length() <= width - 30f, line);
            }
        }
    }

    @Test
    void theCardStaysClearOfTheGaugesAndTheObjectList() {
        GameState s = TestGames.sol();
        WindowRect warp = TankGauges.warpButton(s);

        assertTrue(CommsCard.X >= warp.x() + warp.width());
        assertTrue(CommsCard.X + CommsCard.width(s) <= ObjectListLayout.of(s).x());
    }

    @Test
    void theLogSaysWhenInHoursAndMinutesOfPlay() {
        assertEquals("0:42", CommsLogWindow.when(42 * 60 + 59));
        assertEquals("1:05", CommsLogWindow.when(65 * 60));
    }

    @Test
    void aFactionNotMetIsUnknown() {
        Reputation reputation = new Reputation(ReputationRules.get());
        assertEquals(FactionsWindow.UNKNOWN, FactionsWindow.standingText(reputation, "SYNDICATE"));
        reputation.adjust("SYNDICATE", 34.0);
        assertEquals("FRIENDLY (+34)", FactionsWindow.standingText(reputation, "SYNDICATE"));
    }

    @Test
    void theKeysOpenOneWindowAtATimeAndEscapeClosesThem() {
        GameState s = TestGames.sol();
        assertTrue(StoryKeys.press(s, org.lwjgl.glfw.GLFW.GLFW_KEY_L));
        assertTrue(s.storyWindows.logOpen);
        StoryKeys.press(s, org.lwjgl.glfw.GLFW.GLFW_KEY_N);
        assertTrue(s.storyWindows.factionsOpen);
        assertFalse(s.storyWindows.logOpen);
        assertFalse(StoryKeys.press(s, org.lwjgl.glfw.GLFW.GLFW_KEY_W));
        s.storyWindows.closeAll();
        assertFalse(s.storyWindows.anyOpen());
    }

    @Test
    void theLogScrollsOnlyAsFarAsItsMessages() {
        GameState s = TestGames.sol();
        s.story.log.add(new CommsMessage("LEDGER", "one", "", 0));
        s.story.log.add(new CommsMessage("LEDGER", "two", "", 1));
        assertFalse(CommsLogWindow.scroll(s, -1));
        CommsLogWindow.toggle(s);

        for (int i = 0; i < 5; i++) CommsLogWindow.scroll(s, -1);

        assertEquals(1, s.storyWindows.logScroll);
    }
}
