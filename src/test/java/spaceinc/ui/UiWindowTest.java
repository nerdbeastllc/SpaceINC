package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiWindowTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    private List<WindowRect> allWindows() {
        return Arrays.stream(UiWindow.values()).map(w -> w.read(game)).toList();
    }

    @ParameterizedTest
    @EnumSource(UiWindow.class)
    void eachWindowIsMovedOnItsOwn(UiWindow window) {
        List<WindowRect> before = allWindows();
        WindowRect moved = new WindowRect(33f, 44f, 700f, 450f);

        window.apply(game, moved);

        List<WindowRect> expected = new java.util.ArrayList<>(before);
        expected.set(window.ordinal(), moved);
        assertEquals(expected, allWindows());
    }

    @ParameterizedTest
    @EnumSource(UiWindow.class)
    void eachWindowStartsOnScreenAtItsSmallestSizeOrMore(UiWindow window) {
        WindowRect start = window.read(game);

        assertTrue(start.width() >= window.minWidth && start.height() >= window.minHeight, start.toString());
        assertEquals(start, start.overlap(new WindowRect(0f, 0f, game.winWidth, game.winHeight)));
    }

    @Test
    void everyWindowHasItsOwnNameInTheSettings() {
        long names = Arrays.stream(UiWindow.values()).map(w -> w.key).distinct().count();

        assertEquals(UiWindow.values().length, names);
    }

    @Test
    void aMarketNeverPlacedIsInTheMiddle() {
        game.resizeWindow(1000, 800);

        assertEquals(new WindowRect(230f, 230f, 540f, 340f), UiWindow.MARKET.read(game));
    }
}
