package spaceinc.ui.objectlist;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mouse on the object list. The panel is put at 100, 100 with room for ten rows, so
 * its tabs are at y 124 to 154 and its list starts at y 160.
 */
class ObjectListControllerTest {
    private static final float LEFT = 100f;
    private static final float TOP = 100f;
    private static final float WIDTH = 400f;
    private static final float HEIGHT = 320f;
    private static final float LIST_TOP = 160f;
    private static final int VISIBLE = 10;

    private GameState game;
    private ObjectListState panel;
    private TestUi ui;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        ui = new TestUi(game);
        panel = game.objectList;
        panel.x = LEFT;
        panel.y = TOP;
        panel.width = WIDTH;
        panel.height = HEIGHT;
    }

    private static float rowY(int visibleIndex) {
        return LIST_TOP + visibleIndex * ObjectListLayout.ROW_HEIGHT + 12f;
    }

    private int rowCount() {
        return panel.tab.rows(game).size();
    }

    private String rowName(int index) {
        return panel.tab.rows(game).get(index).name();
    }

    private boolean press(float x, float y) {
        return ObjectListController.press(game, x, y);
    }

    private void assertPanel(float x, float y, float width, float height) {
        assertEquals(new ObjectListLayout(x, y, width, height), ObjectListLayout.of(game));
    }

    @ParameterizedTest
    @CsvSource({"99, 200", "501, 200", "300, 99", "300, 421"})
    void pressesOutsideThePanelAreNotTaken(float x, float y) {
        assertFalse(press(x, y));
        assertEquals(ObjectListState.Drag.NONE, panel.drag);
    }

    @Test
    void theGalaxyMapCoversThePanel() {
        game.galaxyMapOpen = true;

        assertFalse(press(300f, rowY(0)));
        assertFalse(ObjectListController.scroll(game, 300f, rowY(0), -1));
        assertNull(game.selectedTarget);
        assertEquals(0, panel.scroll);
    }

    @ParameterizedTest
    @CsvSource({"150, PLANETS", "250, STATIONS", "300, SHIPS", "400, DRONES", "450, SITES", "500, SITES", "100, PLANETS"})
    void clickingATabShowsItFromTheTop(float x, ObjectListTab tab) {
        panel.scroll = 5;

        assertTrue(press(x, 140f));

        assertEquals(tab, panel.tab);
        assertEquals(0, panel.scroll);
    }

    @Test
    void clickingARowTargetsItsObject() {
        assertTrue(press(300f, rowY(1)));

        assertEquals("VENUS", game.selectedTarget.name);
        assertEquals("TARGET LOCKED: VENUS", game.statusMsg);
    }

    @Test
    void rowsAreCountedFromTheScrollPosition() {
        panel.scroll = 2;

        press(300f, rowY(1));

        assertEquals(rowName(3), game.selectedTarget.name);
    }

    @Test
    void theFoldMarkerFoldsAndUnfoldsMoons() {
        int open = rowCount();

        press(LEFT + 20f, rowY(2));
        assertEquals(open - 1, rowCount());
        assertNull(game.selectedTarget);
        press(LEFT + 20f, rowY(2));

        assertEquals(open, rowCount());
    }

    @Test
    void theNameOfAFoldingRowStillTargetsIt() {
        press(LEFT + 60f, rowY(2));

        assertEquals("EARTH", game.selectedTarget.name);
    }

    @Test
    void theLeftEdgeOfARowWithoutMoonsTargetsIt() {
        press(LEFT + 20f, rowY(0));

        assertEquals("MERCURY", game.selectedTarget.name);
    }

    @ParameterizedTest
    @CsvSource({"157", "405"})
    void theGapsAboveAndBelowTheListDoNothing(float y) {
        assertTrue(press(300f, y));

        assertNull(game.selectedTarget);
        assertEquals(ObjectListState.Drag.NONE, panel.drag);
    }

    @Test
    void clickingBelowTheLastRowDoesNothing() {
        panel.tab = ObjectListTab.STATIONS;

        assertTrue(press(300f, rowY(5)));

        assertNull(game.selectedTarget);
    }

    @Test
    void aShortListHasNoScrollbarSoItsRightEdgeTargetsRows() {
        panel.tab = ObjectListTab.STATIONS;

        press(490f, rowY(0));

        assertEquals("EARTH HIGH EXCHANGE", game.selectedTarget.name);
    }

    @Test
    void pressingTheScrollbarJumpsAndDragsThroughTheList() {
        press(490f, 399f);
        assertEquals(ObjectListState.Drag.SCROLL, panel.drag);
        assertEquals(rowCount() - VISIBLE, panel.scroll);

        ObjectListController.drag(game, 490f, 0f);
        assertEquals(0, panel.scroll);
        ObjectListController.drag(game, 490f, LIST_TOP + VISIBLE * 12f);

        assertEquals(Math.round((rowCount() - VISIBLE) * 0.5f), panel.scroll);
        assertNull(game.selectedTarget);
    }

    @Test
    void draggingTheScrollbarOfAnEmptiedListStaysAtTheTop() {
        panel.tab = ObjectListTab.DRONES;
        panel.drag = ObjectListState.Drag.SCROLL;
        panel.scroll = 4;

        ObjectListController.drag(game, 490f, 390f);

        assertEquals(0, panel.scroll);
    }

    @ParameterizedTest
    @CsvSource({"-1, 1", "-30, 1", "1, 0"})
    void theWheelScrollsOneRowAtATime(double wheel, int scroll) {
        assertTrue(ObjectListController.scroll(game, 300f, rowY(0), wheel));

        assertEquals(scroll, panel.scroll);
    }

    @Test
    void theWheelStopsAtTheEndOfTheList() {
        panel.scroll = 500;

        ObjectListController.scroll(game, 300f, rowY(0), -1);

        assertEquals(rowCount() - VISIBLE, panel.scroll);
    }

    @Test
    void theWheelOutsideThePanelIsNotTaken() {
        assertFalse(ObjectListController.scroll(game, 20f, 20f, -1));
        assertEquals(0, panel.scroll);
    }

    @ParameterizedTest
    @CsvSource({"-5, 0", "3, 3", "9999, 16"})
    void theScrollPositionIsKeptWithinTheList(int wanted, int kept) {
        panel.scroll = wanted;

        assertEquals(kept, ObjectListController.clampScroll(game, 26));
        assertEquals(kept, panel.scroll);
    }

    @Test
    void draggingTheTitleBarMovesThePanel() {
        ui.drag(150f, 110f, 350f, 210f);

        assertPanel(300f, 200f, WIDTH, HEIGHT);
        assertEquals(ObjectListState.Drag.NONE, panel.drag);
    }

    @ParameterizedTest
    @CsvSource({"-500, -500, 0, 0", "5000, 5000, 1040, 580"})
    void thePanelCannotBeDraggedOutOfTheWindow(float toX, float toY, float x, float y) {
        ui.drag(150f, 110f, toX, toY);

        assertPanel(x, y, WIDTH, HEIGHT);
    }

    @Test
    void movingAPanelStillInItsDefaultPlaceStartsFromThere() {
        game.objectList.x = -1f;
        game.objectList.y = -1f;
        game.objectList.height = -1f;
        ObjectListLayout before = ObjectListLayout.of(game);

        ui.drag(before.x() + 20f, before.y() + 10f, before.x() - 80f, before.y() + 10f);

        assertPanel(before.x() - 100f, before.y(), before.width(), before.height());
    }

    @ParameterizedTest
    @CsvSource({"590, 510, 500, 420", "0, 0, 300, 152", "5000, 5000, 1340, 800"})
    void theRightCornerResizesFromTheLeft(float toX, float toY, float width, float height) {
        ui.drag(490f, 410f, toX, toY);

        assertPanel(LEFT, TOP, width, height);
    }

    @ParameterizedTest
    @CsvSource({"60, 450, 50, 450, 360", "400, 410, 200, 300, 320", "-500, 5000, 0, 500, 800"})
    void theLeftCornerResizesWhileTheRightEdgeStaysPut(float toX, float toY, float x, float width, float height) {
        ui.drag(110f, 410f, toX, toY);

        assertPanel(x, TOP, width, height);
    }

    @Test
    void theBottomBetweenTheCornersIsNotAHandle() {
        press(300f, 415f);

        assertEquals(ObjectListState.Drag.NONE, panel.drag);
    }

    @Test
    void movingTheMouseWithNothingHeldChangesNothing() {
        ObjectListController.drag(game, 900f, 900f);

        assertPanel(LEFT, TOP, WIDTH, HEIGHT);
        assertEquals(0, panel.scroll);
    }

    @Test
    void releasingTheButtonEndsTheDrag() {
        press(150f, 110f);

        ObjectListController.release(game);
        ObjectListController.drag(game, 900f, 500f);

        assertPanel(LEFT, TOP, WIDTH, HEIGHT);
    }

    @Test
    void theWheelOverThePanelDoesNotZoomTheCamera() {
        float zoom = game.camera.getZoom();

        ui.ui.handleScroll(-1, 300f, rowY(0));

        assertEquals(1, panel.scroll);
        assertEquals(zoom, game.camera.getZoom());
        assertTrue(rowCount() > VISIBLE);
    }
}
