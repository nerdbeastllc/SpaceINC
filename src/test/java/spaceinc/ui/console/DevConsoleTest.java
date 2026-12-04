package spaceinc.ui.console;

import spaceinc.game.GameState;
import spaceinc.story.Induction;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_GRAVE_ACCENT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_UP;

class DevConsoleTest {
    private final GameState s = TestGames.sol();
    private final DevConsole console = s.console;

    private List<String> run(String line) {
        int before = console.lines().size();
        line.chars().forEach(console::type);
        console.submit(s);
        List<String> after = console.lines();
        return after.subList(Math.min(before, after.size()), after.size());
    }

    private int copper() {
        return s.ship.inventory.items.stream().filter(i -> i.spec.id.equals("EL_CU")).mapToInt(i -> i.count).sum();
    }

    private String last() {
        return console.lines().getLast();
    }

    @Test
    void theTildeKeyOpensAndClosesItAndIsNotTyped() {
        assertFalse(console.takesKey(s, GLFW_KEY_A));
        assertTrue(console.takesKey(s, GLFW_KEY_GRAVE_ACCENT));
        assertTrue(console.isOpen());
        assertTrue(console.takesChar('~'));
        assertTrue(console.takesChar('`'));
        assertTrue(console.takesChar('h'));
        assertEquals("h", console.input());
        assertTrue(console.takesKey(s, GLFW_KEY_A));
        console.takesKey(s, GLFW_KEY_BACKSPACE);
        assertEquals("", console.input());
        console.takesKey(s, GLFW_KEY_ESCAPE);
        assertFalse(console.isOpen());
        assertFalse(console.takesChar('h'));
    }

    @Test
    void cheatsNeedCheatModeFirst() {
        int credits = s.credits;
        run("grantCredits 5000");
        assertEquals("CHEATS ARE OFF. TYPE cheatMode FIRST", last());
        assertEquals(credits, s.credits);

        run("CHEATMODE");
        assertTrue(console.cheatsOn());
        run("grantCredits 1,000,000");
        assertEquals(credits + 1_000_000, s.credits);
        run("grantcredits -999999999999");
        assertEquals(0, s.credits);
        run("grantCredits 99999999999");
        assertEquals(Integer.MAX_VALUE, s.credits);
        run("grantCredits lots");
        assertTrue(last().startsWith("USAGE"));
    }

    @Test
    void itemsGoIntoTheCargoHold() {
        run("cheatMode");
        int before = copper();
        run("grantItem el_cu 5");
        assertEquals(before + 5, copper());
        run("grantItem NOT_A_THING");
        assertTrue(last().startsWith("NO ITEM"));
        run("grantItem el_cu 0");
        assertTrue(last().startsWith("USAGE"));
    }

    @Test
    void unknownCommandsAndItemSearch() {
        run("fly me to the moon");
        assertTrue(last().startsWith("UNKNOWN COMMAND"));
        List<String> found = run("findItem BP_WIRE");
        assertTrue(found.stream().anyMatch(l -> l.contains("BP_WIRE_HARNESS")));
        assertTrue(run("findItem zzzzqqq").getLast().startsWith("NO ITEMS MATCH"));
        assertTrue(run("help").size() > 5);
        run("clear");
        assertTrue(console.lines().isEmpty());
    }

    @Test
    void startingATourPutsAwayTheOneUnderWay() {
        run("cheatMode");
        s.story.tours.first().take(s);
        run("startTour fabrication");
        assertEquals("STARTED fabrication", last());
        assertTrue(s.story.tours.get("fabrication").isActive());
        assertEquals(Induction.Status.SKIPPED, s.story.tours.first().status());
        run("startTour nope");
        assertTrue(last().startsWith("NO TOUR"));
    }

    @Test
    void aTipCanBeSaidNowAndTheTipsForgotten() {
        run("cheatMode");
        run("tip second_miner");
        assertEquals("SAID second_miner", last());
        assertTrue(s.story.tips.said(s, "second_miner"));
        run("tip nope");
        assertTrue(last().startsWith("NO TIP"));
        assertTrue(run("tip").getLast().contains("recycler"));
        run("resetTips");
        assertFalse(s.story.tips.said(s, "second_miner"));
    }

    @Test
    void upAndDownRecallEarlierCommands() {
        run("help");
        run("clear");
        console.key(s, GLFW_KEY_UP);
        assertEquals("clear", console.input());
        console.key(s, GLFW_KEY_UP);
        assertEquals("help", console.input());
        console.key(s, GLFW_KEY_UP);
        assertEquals("help", console.input());
        console.key(s, GLFW_KEY_DOWN);
        console.key(s, GLFW_KEY_DOWN);
        assertEquals("", console.input());
    }

    @Test
    void theOutputKeepsOnlyTheLastLines() {
        for (int i = 0; i < 20; i++) console.print("LINE " + i);
        assertEquals(DevConsole.MAX_LINES, console.lines().size());
        assertEquals("LINE 19", last());
    }
}
