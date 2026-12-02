package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.structures.RefineryGraph;
import spaceinc.testsupport.AutomationKit;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefineryScrollTest {
    /** How far the default layout scrolls: its farthest node to the top or left edge. */
    private static final float ACROSS = 650f - RefineryLayout.MIN_X;
    private static final float DOWN = 150f - RefineryLayout.MIN_Y;

    private GameState game;
    private RefineryGraph graph;
    private RefineryView view;

    @BeforeEach
    void defaultLayout() {
        game = AutomationKit.game();
        graph = RefineryGraph.createDefault();
        view = game.refineryView;
    }

    private RefineryScroll.Bar across() {
        return RefineryScroll.acrossBar(game, graph);
    }

    private RefineryScroll.Bar down() {
        return RefineryScroll.downBar(game, graph);
    }

    private static HudOverlay.Pos at(float x, float y) {
        return new HudOverlay.Pos(x, y);
    }

    private void wheel(double acrossNotches, double downNotches) {
        RefineryScroll.wheel(game, graph, new RefineryScroll.Wheel(acrossNotches, downNotches));
    }

    private boolean press(float x, float y) {
        return RefineryScroll.pressBar(game, graph, at(x, y));
    }

    private void drag(float x, float y) {
        RefineryScroll.drag(game, graph, at(x, y));
    }

    @Test
    void theWindowTakesTheMiddleFourFifthsOfTheScreen() {
        assertEquals(new WindowRect(144f, 90f, 1152f, 720f), roundOf(RefineryScroll.window(game)));
    }

    private static WindowRect roundOf(WindowRect r) {
        return new WindowRect(Math.round(r.x()), Math.round(r.y()), Math.round(r.width()), Math.round(r.height()));
    }

    @Test
    void theScrollBarsFrameTheLayoutAreaInsideTheWindow() {
        WindowRect window = RefineryScroll.window(game), area = RefineryScroll.area(game);

        assertEquals(area, area.overlap(window));
        assertTrue(across().track().y() >= area.y() + area.height());
        assertTrue(down().track().x() >= area.x() + area.width());
        assertTrue(across().track().y() + across().track().height() < window.y() + window.height());
    }

    @Test
    void theOriginMovesAgainstTheScroll() {
        view.scrollX = 30f;
        view.scrollY = 20f;

        HudOverlay.Pos origin = RefineryScroll.origin(game);

        assertEquals(RefineryScroll.window(game).x() - 30f, origin.x);
        assertEquals(RefineryScroll.window(game).y() - 20f, origin.y);
    }

    @Test
    void theLayoutScrollsUntilTheFarthestNodeReachesTheEdge() {
        assertEquals(ACROSS, across().limit());
        assertEquals(DOWN, down().limit());
    }

    @Test
    void theViewNeverJumpsWhenTheLimitShrinks() {
        view.scrollX = 900f;
        view.scrollY = 400f;

        assertEquals(900f, across().limit());
        assertEquals(400f, down().limit());
    }

    @ParameterizedTest
    @CsvSource({
        "0, -1,   0, 48",
        "0, -100, 0, 70",
        "0, 5,    0, 0",
        "-2, 0,   96, 0",
        "-100, 0, 634, 0",
        "0, -0.25, 0, 12",
    })
    void theWheelScrollsWithinTheLimits(double notchesAcross, double notchesDown, float x, float y) {
        wheel(notchesAcross, notchesDown);

        assertEquals(x, view.scrollX);
        assertEquals(y, view.scrollY);
    }

    @Test
    void theThumbShowsTheShareInViewAndWhereItIs() {
        RefineryScroll.Bar bar = across();

        assertEquals(bar.length() * bar.view() / (bar.view() + bar.limit()), bar.thumbLength(), 0.01f);
        assertEquals(bar.start(), bar.thumbStart());
        view.scrollX = ACROSS;
        assertEquals(bar.start() + bar.length(), across().thumbStart() + across().thumbLength(), 0.01f);
    }

    @Test
    void aBarWithNothingToScrollIsAllThumb() {
        RefineryScroll.Bar bar = new RefineryScroll.Bar(new WindowRect(10f, 0f, 200f, 8f), true, 200f, 0f, 0f);

        assertEquals(200f, bar.thumbLength());
        assertEquals(10f, bar.thumbStart());
        assertEquals(0f, bar.scrollAt(150f));
    }

    @Test
    void aVeryLongLayoutKeepsAGrabbableThumb() {
        RefineryScroll.Bar bar = new RefineryScroll.Bar(new WindowRect(0f, 5f, 8f, 100f), false, 100f, 9000f, 0f);

        assertEquals(30f, bar.thumbLength());
        assertEquals(new WindowRect(0f, 5f, 8f, 30f), bar.thumb());
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "35, 300", "70, 600", "-50, 0", "500, 600"})
    void theThumbPositionGivesTheScroll(float thumbStart, float scroll) {
        RefineryScroll.Bar bar = new RefineryScroll.Bar(new WindowRect(0f, 0f, 8f, 100f), false, 60f, 600f, 0f);

        assertEquals(scroll, bar.scrollAt(thumbStart), 0.01f);
    }

    @Test
    void pressingTheThumbDoesNotMoveTheView() {
        WindowRect thumb = across().thumb();

        assertTrue(press(thumb.x() + 10f, thumb.y() + 4f));

        assertEquals(0f, view.scrollX, 0.01f);
        assertEquals(RefineryView.Drag.ACROSS, view.drag);
    }

    @Test
    void draggingTheSidewaysThumbScrollsTheWholeRange() {
        WindowRect thumb = across().thumb();
        press(thumb.x() + 10f, thumb.y() + 4f);

        drag(thumb.x() + 3000f, thumb.y() + 40f);
        assertEquals(ACROSS, view.scrollX, 0.01f);
        drag(thumb.x() + 10f, thumb.y() + 4f);

        assertEquals(0f, view.scrollX, 0.01f);
    }

    @Test
    void pressingBesideTheThumbBringsItsMiddleThere() {
        graph.nodes.get(2).x = 3000f;
        RefineryScroll.Bar bar = across();
        float target = bar.start() + bar.length() * 0.6f;

        press(target, bar.track().y() + 4f);

        assertEquals(target, across().thumbStart() + across().thumbLength() / 2f, 0.01f);
    }

    @Test
    void pressingBeforeTheThumbBringsItBack() {
        graph.nodes.get(2).x = 3000f;
        view.scrollX = across().limit();

        press(across().start() + 1f, across().track().y() + 4f);

        assertEquals(0f, view.scrollX, 0.01f);
    }

    @Test
    void theDownBarWorksTheSameWay() {
        WindowRect track = down().track();

        assertTrue(press(track.x() + 4f, track.y() + track.height() - 1f));
        assertEquals(DOWN, view.scrollY, 0.01f);
        drag(track.x() + 4f, track.y() - 100f);

        assertEquals(0f, view.scrollY, 0.01f);
    }

    @Test
    void aPressElsewhereIsNotTheBars() {
        assertFalse(press(700f, 450f));

        assertEquals(RefineryView.Drag.NONE, view.drag);
    }

    @Test
    void barsWithNothingToScrollCannotBeGrabbed() {
        graph.nodes.forEach(n -> {
            n.x = RefineryLayout.MIN_X;
            n.y = RefineryLayout.MIN_Y;
        });
        WindowRect sideways = across().track(), upright = down().track();

        assertFalse(press(sideways.x() + 50f, sideways.y() + 4f));
        assertFalse(press(upright.x() + 4f, upright.y() + 50f));
    }

    @Test
    void panningMovesTheLayoutWithTheMouse() {
        RefineryScroll.beginPan(game, graph, at(700f, 450f));

        drag(500f, 410f);

        assertEquals(200f, view.scrollX);
        assertEquals(40f, view.scrollY);
    }

    @Test
    void panningStopsAtTheLimits() {
        RefineryScroll.beginPan(game, graph, at(700f, 450f));

        drag(-5000f, -5000f);
        assertAll(() -> assertEquals(ACROSS, view.scrollX), () -> assertEquals(DOWN, view.scrollY));
        drag(5000f, 5000f);

        assertAll(() -> assertEquals(0f, view.scrollX), () -> assertEquals(0f, view.scrollY));
    }

    @Test
    void theLimitIsFixedForTheLengthOfADrag() {
        view.scrollX = 900f;
        RefineryScroll.beginPan(game, graph, at(700f, 450f));
        drag(900f, 450f);

        drag(0f, 450f);

        assertEquals(900f, view.scrollX);
    }

    @Test
    void movingWithoutADragScrollsNothing() {
        drag(10f, 10f);

        assertEquals(0f, view.scrollX);
        assertEquals(0f, view.scrollY);
    }
}
