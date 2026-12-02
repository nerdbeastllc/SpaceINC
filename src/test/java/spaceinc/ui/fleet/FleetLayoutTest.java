package spaceinc.ui.fleet;

import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetLayoutTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        game = AutomationKit.game();
        game.fleet.x = -1f;
        game.fleet.y = -1f;
        game.fleet.width = FleetLayout.DEFAULT_WIDTH;
        game.fleet.height = FleetLayout.DEFAULT_HEIGHT;
    }

    private static boolean inside(WindowRect part, WindowRect whole) {
        return part.x() >= whole.x() && part.y() >= whole.y()
            && part.x() + part.width() <= whole.x() + whole.width()
            && part.y() + part.height() <= whole.y() + whole.height();
    }

    @Test
    void anUnplacedWindowIsCentred() {
        FleetLayout at = FleetLayout.of(game);

        assertEquals(new FleetLayout(330f, 222f, 780f, 456f), at);
    }

    @Test
    void aPlacedWindowStaysWhereItWasPut() {
        game.fleet.x = 20f;
        game.fleet.y = 30f;

        assertEquals(new WindowRect(20f, 30f, 780f, 456f), FleetLayout.of(game).bounds());
    }

    @Test
    void theWindowIsKeptOnScreen() {
        game.fleet.x = 5000f;
        game.fleet.y = 5000f;
        game.fleet.width = 9000f;
        game.fleet.height = 10f;

        FleetLayout at = FleetLayout.of(game);

        assertAll(
            () -> assertEquals(0f, at.x()),
            () -> assertEquals(1440f, at.width()),
            () -> assertEquals(FleetLayout.MIN_HEIGHT, at.height()),
            () -> assertEquals(900f, at.bottom()));
    }

    @Test
    void aTinyScreenStillGetsTheSmallestWindowAtTheCorner() {
        game.winWidth = 300;
        game.winHeight = 100;

        FleetLayout at = FleetLayout.of(game);

        assertEquals(new FleetLayout(0f, 0f, FleetLayout.MIN_WIDTH, FleetLayout.MIN_HEIGHT), at);
    }

    @ParameterizedTest
    @CsvSource({"5, 0, 10, 5", "-5, 0, 10, 0", "15, 0, 10, 10", "7, 8, 2, 8"})
    void clampingPrefersTheMinimum(float value, float min, float max, float expected) {
        assertEquals(expected, FleetLayout.within(value, min, max));
    }

    @Test
    void theSmallestWindowShowsThreeRows() {
        FleetLayout small = new FleetLayout(0f, 0f, FleetLayout.MIN_WIDTH, FleetLayout.MIN_HEIGHT);

        assertEquals(3, small.visibleRows());
    }

    @Test
    void everyControlIsInsideTheWindow() {
        FleetLayout at = new FleetLayout(10f, 20f, FleetLayout.MIN_WIDTH, FleetLayout.MIN_HEIGHT);
        List<WindowRect> parts = List.of(at.titleBar(), at.closeButton(), at.resizeHandle(),
            at.selectButton(FleetButton.Select.values().length - 1),
            at.orderButton(FleetButton.Order.values().length - 1),
            at.row(at.visibleRows() - 1), at.viewButton(0), at.scrollTrack());

        assertTrue(parts.stream().allMatch(part -> inside(part, at.bounds())), parts.toString());
    }

    @Test
    void theListDoesNotRunIntoTheFooterOrScrollBar() {
        FleetLayout at = FleetLayout.of(game);
        WindowRect last = at.row(at.visibleRows() - 1);

        assertTrue(last.y() + last.height() <= at.footerTextY());
        assertTrue(last.x() + last.width() <= at.scrollTrack().x());
        assertTrue(at.toolbarY() < at.headingY() && at.headingY() < at.listTop());
    }

    @ParameterizedTest
    @CsvSource({"680", "780", "1200"})
    void theColumnsFitBetweenTheTickBoxAndTheViewButton(float width) {
        FleetLayout at = new FleetLayout(0f, 0f, width, 420f);
        List<FleetLayout.Column> columns = at.columns();
        FleetLayout.Column last = columns.get(columns.size() - 1);

        assertEquals(FleetRoster.HEADINGS.size(), columns.size());
        assertEquals(columns.get(2).width(), columns.get(3).width());
        assertTrue(last.x() + last.width() <= at.viewButton(0).x());
    }

    @Test
    void eachColumnStartsWhereTheLastEnds() {
        List<FleetLayout.Column> columns = FleetLayout.of(game).columns();

        for (int i = 1; i < columns.size(); i++) {
            assertEquals(columns.get(i - 1).x() + columns.get(i - 1).width(), columns.get(i).x(), 0.001f);
        }
    }

    @Test
    void theScrollThumbShrinksWithTheListButStaysGrabbable() {
        FleetLayout at = FleetLayout.of(game);
        int rows = at.visibleRows();

        assertEquals(at.scrollTrack().height() / 2f, at.thumbHeight(rows * 2), 0.001f);
        assertEquals(24f, at.thumbHeight(10_000));
    }
}
