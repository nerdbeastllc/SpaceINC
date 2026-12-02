package spaceinc.ui.objectlist;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ObjectListLayoutTest {
    private GameState game;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
    }

    private ObjectListLayout layout() {
        return ObjectListLayout.of(game);
    }

    private void place(float x, float y, float width, float height) {
        game.objectList.x = x;
        game.objectList.y = y;
        game.objectList.width = width;
        game.objectList.height = height;
    }

    @Test
    void thePanelStartsBelowTheInfoPanelOnTheRight() {
        assertEquals(new ObjectListLayout(1440f - 18f - 360f, 276f, 360f, 900f - 124f - 276f), layout());
    }

    @Test
    void aPanelThePlayerPlacedStaysThere() {
        place(100f, 120f, 400f, 300f);

        assertEquals(new ObjectListLayout(100f, 120f, 400f, 300f), layout());
    }

    @ParameterizedTest
    @CsvSource({
        // stored x, y, width, height, then what is shown
        "2000, 2000, 400, 300, 1040, 600, 400, 300",
        "10, 10, 100, 20, 10, 10, 300, 152",
        "10, 10, 9000, 9000, 0, 0, 1440, 900"})
    void thePanelIsKeptInTheWindowAtASensibleSize(float x, float y, float width, float height,
                                                  float shownX, float shownY, float shownWidth, float shownHeight) {
        place(x, y, width, height);

        assertEquals(new ObjectListLayout(shownX, shownY, shownWidth, shownHeight), layout());
    }

    @Test
    void aWindowTooSmallForThePanelShowsItsTopLeftAtTheCorner() {
        game.resizeWindow(200, 100);

        assertEquals(new ObjectListLayout(0f, 0f, 300f, 152f), layout());
    }

    @Test
    void thePartsAreStackedFromTheTop() {
        ObjectListLayout at = new ObjectListLayout(100f, 200f, 400f, 320f);

        assertEquals(500f, at.right());
        assertEquals(520f, at.bottom());
        assertEquals(224f, at.tabTop());
        assertEquals(100f, at.tabWidth());
        assertEquals(260f, at.listTop());
        assertEquals(486f, at.scrollbarX());
    }

    @ParameterizedTest
    @CsvSource({"152, 3", "320, 10", "343, 10", "344, 11"})
    void onlyWholeRowsAreShown(float height, int rows) {
        ObjectListLayout at = new ObjectListLayout(0f, 0f, 360f, height);

        assertEquals(rows, at.visibleRows());
        assertEquals(rows * 24f, at.trackHeight());
    }

    @ParameterizedTest
    @CsvSource({"20, 120", "40, 60", "1000, 24"})
    void theScrollbarThumbShrinksAsTheListGrowsButStaysGraspable(int rowCount, float thumb) {
        ObjectListLayout at = new ObjectListLayout(0f, 0f, 360f, 320f);

        assertEquals(thumb, at.thumbHeight(rowCount));
    }

    @ParameterizedTest
    @CsvSource({"5, 0, 10, 5", "-1, 0, 10, 0", "11, 0, 10, 10", "5, 8, 2, 8"})
    void clampingPrefersTheMinimum(float value, float min, float max, float result) {
        assertEquals(result, ObjectListLayout.within(value, min, max));
    }

    @ParameterizedTest
    @CsvSource({"100, 200, true", "500, 520, true", "99, 300, false", "300, 521, false"})
    void thePanelKnowsWhatIsOnIt(float x, float y, boolean inside) {
        assertEquals(inside, new ObjectListLayout(100f, 200f, 400f, 320f).contains(x, y));
    }
}
