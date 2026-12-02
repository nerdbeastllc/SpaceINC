package spaceinc.ui.fleet;

import spaceinc.game.GameState;
import spaceinc.testsupport.AutomationKit;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Moving, resizing and scrolling the fleet command window (FleetController). */
class FleetWindowDragTest {
    private static final int DRONES = 40;

    private GameState game;
    private TestUi player;

    @BeforeEach
    void openWindow() {
        TestSandbox.empty();
        game = AutomationKit.game();
        player = new TestUi(game);
        for (int i = 0; i < DRONES; i++) AutomationKit.drone(game, "MINING");
        game.fleet.x = 100f;
        game.fleet.y = 100f;
        game.fleet.width = FleetLayout.DEFAULT_WIDTH;
        game.fleet.height = FleetLayout.DEFAULT_HEIGHT;
        FleetController.toggle(game);
    }

    private FleetLayout at() {
        return FleetLayout.of(game);
    }

    private int lastScroll() {
        return DRONES - at().visibleRows();
    }

    private void wheel(double notches) {
        player.ui.handleScroll(notches, AutomationKit.midX(at().bounds()), at().listTop() + 5f);
    }

    @Test
    void draggingTheTitleBarMovesTheWindow() {
        player.drag(200f, 110f, 260f, 150f);

        assertEquals(new FleetLayout(160f, 140f, 780f, 456f), at());
        assertEquals(FleetState.Drag.NONE, game.fleet.drag);
    }

    @Test
    void theWindowCannotBeDraggedOffTheScreen() {
        player.drag(200f, 110f, -500f, 5000f);

        assertEquals(0f, at().x());
        assertEquals(900f, at().bottom());
    }

    @Test
    void draggingTheCornerResizesTheWindow() {
        float x = at().right() - 8f, y = at().bottom() - 8f;

        player.drag(x, y, x + 100f, y + 60f);

        assertEquals(new FleetLayout(100f, 100f, 880f, 516f), at());
    }

    @Test
    void theWindowKeepsWithinItsSizeLimits() {
        player.drag(at().right() - 8f, at().bottom() - 8f, 0f, 0f);
        assertEquals(FleetLayout.MIN_WIDTH, at().width());
        assertEquals(FleetLayout.MIN_HEIGHT, at().height());

        player.drag(at().right() - 8f, at().bottom() - 8f, 5000f, 5000f);
        assertEquals(1440f, at().right());
        assertEquals(900f, at().bottom());
    }

    @Test
    void aReleasedWindowStaysPut() {
        player.drag(200f, 110f, 260f, 150f);

        player.ui.handleMouseMove(600f, 600f);

        assertEquals(160f, at().x());
    }

    @Test
    void theWheelScrollsOneRowAtATime() {
        float zoom = game.camera.getZoom();

        wheel(-1);
        wheel(-1);
        wheel(1);

        assertEquals(1, game.fleet.scroll);
        assertEquals(zoom, game.camera.getZoom());
    }

    @Test
    void scrollingStopsAtEitherEnd() {
        wheel(1);
        assertEquals(0, game.fleet.scroll);

        for (int i = 0; i < DRONES; i++) wheel(-1);
        assertEquals(lastScroll(), game.fleet.scroll);
    }

    @Test
    void aShorterListPullsTheScrollBack() {
        game.fleet.scroll = lastScroll();
        game.deployedDrones.subList(3, DRONES).clear();

        assertEquals(0, FleetController.clampScroll(game, FleetController.rowCount(game)));
    }

    @Test
    void theScrollBarThumbFollowsTheMouse() {
        WindowRect track = at().scrollTrack();
        float x = AutomationKit.midX(track);

        player.press(x, AutomationKit.midY(track));
        int middle = game.fleet.scroll;
        player.ui.handleMouseMove(x, track.y() + track.height() + 80f);
        int bottom = game.fleet.scroll;
        player.ui.handleMouseMove(x, 0f);

        assertAll(
            () -> assertTrue(Math.abs(middle - lastScroll() / 2) <= 1, "middle " + middle),
            () -> assertEquals(lastScroll(), bottom),
            () -> assertEquals(0, game.fleet.scroll));
    }

    @Test
    void aReleasedScrollBarStaysPut() {
        WindowRect track = at().scrollTrack();
        player.click(AutomationKit.midX(track), track.y() + track.height() - 1f);

        player.ui.handleMouseMove(AutomationKit.midX(track), track.y());

        assertEquals(lastScroll(), game.fleet.scroll);
    }

    @Test
    void aShortListHasNoScrollBarToGrab() {
        game.deployedDrones.subList(2, DRONES).clear();
        WindowRect track = at().scrollTrack();

        assertTrue(FleetController.press(game, AutomationKit.midX(track), track.y() + 40f));

        assertEquals(FleetState.Drag.NONE, game.fleet.drag);
    }

    @Test
    void aWindowThatWasNeverPlacedIsFixedWhereItAppearsWhenDragged() {
        game.fleet.x = -1f;
        game.fleet.y = -1f;

        player.press(at().x() + 50f, at().y() + 10f);

        assertEquals(330f, game.fleet.x);
        assertEquals(222f, game.fleet.y);
    }
}
