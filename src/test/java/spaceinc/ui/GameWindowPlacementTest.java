package spaceinc.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class GameWindowPlacementTest {
    private static final float TITLE = 30f;
    private static final WindowRect MAIN = new WindowRect(0f, 0f, 1920f, 1040f);
    private static final WindowRect SECOND = new WindowRect(1920f, 0f, 1280f, 1000f);
    private static final List<WindowRect> SCREENS = List.of(MAIN, SECOND);
    /** Centred on the main screen, below its title bar. */
    private static final WindowRect CENTRED = new WindowRect(460f, 170f, 1000f, 730f);

    private static WindowRect fitted(float x, float y) {
        GameWindowPlacement saved = new GameWindowPlacement(new WindowRect(x, y, 1000f, 730f), false);
        return saved.fittedTo(SCREENS, TITLE).bounds();
    }

    @ParameterizedTest
    @CsvSource({
        "100, 100",
        "2000, 200",
        // Only just enough of the title bar to grab, at each side.
        "-900, 100",
        "3100, 100",
        // The middle of the title bar at the very top of a screen.
        "100, 15",
    })
    void aWindowThatCanBeReachedStaysWhereItWas(float x, float y) {
        assertEquals(new WindowRect(x, y, 1000f, 730f), fitted(x, y));
    }

    @ParameterizedTest
    @CsvSource({
        "-901, 100",
        "3101, 100",
        "100, 14",
        "100, -500",
        "100, 1055",
        "5000, 5000",
    })
    void aWindowOutOfReachIsCentredOnTheFirstScreen(float x, float y) {
        assertEquals(CENTRED, fitted(x, y));
    }

    @Test
    void aWindowIsNeverSmallerThanTheSmallestSize() {
        GameWindowPlacement tiny = new GameWindowPlacement(new WindowRect(50f, 60f, 10f, 20f), true);

        GameWindowPlacement result = tiny.fittedTo(SCREENS, TITLE);

        assertEquals(new GameWindowPlacement(
            new WindowRect(50f, 60f, GameWindowPlacement.MIN_WIDTH, GameWindowPlacement.MIN_HEIGHT), true), result);
    }

    @Test
    void aMovedWindowShrinksToFitASmallerScreen() {
        GameWindowPlacement lost = new GameWindowPlacement(new WindowRect(9000f, 9000f, 2500f, 1400f), true);

        GameWindowPlacement result = lost.fittedTo(List.of(new WindowRect(10f, 20f, 800f, 600f)), TITLE);

        assertEquals(new GameWindowPlacement(new WindowRect(10f, 50f, 800f, 570f), true), result);
    }

    @Test
    void withNoScreensToGoByTheSavedPlacementIsKept() {
        GameWindowPlacement saved = new GameWindowPlacement(new WindowRect(-50f, -50f, 5f, 5f), false);

        assertSame(saved, saved.fittedTo(List.of(), TITLE));
    }
}
