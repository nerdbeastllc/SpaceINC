package spaceinc.ui.automation;

import spaceinc.game.GameState;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * Scrolling in the refinery window: where the window, its layout area and its scroll bars
 * are, and how far the layout can be moved.
 *
 * <p>The layout can be scrolled until the farthest node reaches the top or left edge, so
 * there is always room beyond it to drag nodes into. Nothing scrolls by itself: if that
 * limit shrinks, the view stays put until the player scrolls back.
 */
public final class RefineryScroll {
    /** The largest a layout may grow, measured like node positions. */
    static final float LAYOUT_WIDTH = 4000f;
    static final float LAYOUT_HEIGHT = 3000f;
    /** From the window's top to the layout area, below the toolbar. */
    private static final float AREA_TOP = 76f;
    /** From the layout area to the window's bottom: a scroll bar and two lines of help. */
    private static final float AREA_BOTTOM = 62f;
    private static final float BAR = 8f;
    private static final float SHORTEST_THUMB = 30f;
    /** Pixels moved by one notch of the mouse wheel. */
    private static final float WHEEL_STEP = 48f;

    /** A turn of the mouse wheel or a swipe, as the window system reports it. */
    public record Wheel(double across, double down) {}

    /**
     * One scroll bar: where it runs, how far it can scroll and where it is now.
     *
     * @param track the whole bar
     * @param view  how much of the layout is on screen in this direction
     */
    record Bar(WindowRect track, boolean across, float view, float limit, float scroll) {
        float length() {
            return across ? track.width() : track.height();
        }

        float start() {
            return across ? track.x() : track.y();
        }

        float thumbLength() {
            return Math.min(length(), Math.max(SHORTEST_THUMB, length() * view / (view + limit)));
        }

        float thumbStart() {
            return start() + (length() - thumbLength()) * (limit > 0f ? scroll / limit : 0f);
        }

        WindowRect thumb() {
            return across ? new WindowRect(thumbStart(), track.y(), thumbLength(), track.height())
                : new WindowRect(track.x(), thumbStart(), track.width(), thumbLength());
        }

        /** The scroll that puts the thumb's start here. */
        float scrollAt(float thumbStart) {
            float room = length() - thumbLength();
            return room > 0f ? clamp((thumbStart - start()) / room * limit, limit) : 0f;
        }
    }

    private RefineryScroll() {}

    public static WindowRect window(GameState s) {
        float width = s.winWidth * 0.80f, height = s.winHeight * 0.80f;
        return new WindowRect((s.winWidth - width) * 0.5f, (s.winHeight - height) * 0.5f, width, height);
    }

    /** The part of the window the nodes and wires are shown in. */
    static WindowRect area(GameState s) {
        WindowRect window = window(s);
        return new WindowRect(window.x() + 2f, window.y() + AREA_TOP, window.width() - BAR - 8f,
            window.height() - AREA_TOP - AREA_BOTTOM);
    }

    /** The point on screen that node positions are measured from. */
    static HudOverlay.Pos origin(GameState s) {
        WindowRect window = window(s);
        return new HudOverlay.Pos(window.x() - s.refineryView.scrollX, window.y() - s.refineryView.scrollY);
    }

    static Bar acrossBar(GameState s, RefineryGraph graph) {
        WindowRect area = area(s);
        float farthest = 0f;
        for (RefineryNode n : graph.nodes) farthest = Math.max(farthest, n.x - RefineryLayout.MIN_X);
        WindowRect track = new WindowRect(area.x() + 6f, area.y() + area.height() + 2f, area.width() - 8f, BAR);
        float scroll = s.refineryView.scrollX;
        return new Bar(track, true, area.width(), Math.max(farthest, scroll), scroll);
    }

    static Bar downBar(GameState s, RefineryGraph graph) {
        WindowRect area = area(s);
        float farthest = 0f;
        for (RefineryNode n : graph.nodes) farthest = Math.max(farthest, n.y - RefineryLayout.MIN_Y);
        WindowRect track = new WindowRect(area.x() + area.width() + 2f, area.y(), BAR, area.height());
        float scroll = s.refineryView.scrollY;
        return new Bar(track, false, area.height(), Math.max(farthest, scroll), scroll);
    }

    static void wheel(GameState s, RefineryGraph graph, Wheel wheel) {
        RefineryView view = s.refineryView;
        view.scrollX = clamp(view.scrollX - (float) wheel.across() * WHEEL_STEP, acrossBar(s, graph).limit());
        view.scrollY = clamp(view.scrollY - (float) wheel.down() * WHEEL_STEP, downBar(s, graph).limit());
    }

    /** Takes hold of a scroll bar under the mouse; returns false if there is none there. */
    static boolean pressBar(GameState s, RefineryGraph graph, HudOverlay.Pos mouse) {
        Bar across = acrossBar(s, graph), down = downBar(s, graph);
        if (across.limit() > 0f && across.track().contains(mouse.x, mouse.y)) {
            grab(s, across, mouse.x);
        } else if (down.limit() > 0f && down.track().contains(mouse.x, mouse.y)) {
            grab(s, down, mouse.y);
        } else {
            return false;
        }
        drag(s, graph, mouse);
        return true;
    }

    /** Pressing the thumb keeps it under the mouse; pressing beside it brings its middle there. */
    private static void grab(GameState s, Bar bar, float mouse) {
        float into = mouse - bar.thumbStart();
        boolean onThumb = into >= 0f && into <= bar.thumbLength();
        float held = onThumb ? into : bar.thumbLength() * 0.5f;
        RefineryView view = s.refineryView;
        if (bar.across()) {
            view.drag = RefineryView.Drag.ACROSS;
            view.grabX = held;
            view.limitX = bar.limit();
        } else {
            view.drag = RefineryView.Drag.DOWN;
            view.grabY = held;
            view.limitY = bar.limit();
        }
    }

    /** Starts dragging the layout itself, which follows the mouse. */
    static void beginPan(GameState s, RefineryGraph graph, HudOverlay.Pos mouse) {
        RefineryView view = s.refineryView;
        view.limitX = acrossBar(s, graph).limit();
        view.limitY = downBar(s, graph).limit();
        view.grabX = mouse.x + view.scrollX;
        view.grabY = mouse.y + view.scrollY;
        view.drag = RefineryView.Drag.PAN;
    }

    static void drag(GameState s, RefineryGraph graph, HudOverlay.Pos mouse) {
        RefineryView view = s.refineryView;
        switch (view.drag) {
            case PAN -> {
                view.scrollX = clamp(view.grabX - mouse.x, view.limitX);
                view.scrollY = clamp(view.grabY - mouse.y, view.limitY);
            }
            case ACROSS -> view.scrollX = withLimit(acrossBar(s, graph), view.limitX).scrollAt(mouse.x - view.grabX);
            case DOWN -> view.scrollY = withLimit(downBar(s, graph), view.limitY).scrollAt(mouse.y - view.grabY);
            case NONE -> { }
        }
    }

    private static Bar withLimit(Bar bar, float limit) {
        return new Bar(bar.track(), bar.across(), bar.view(), limit, bar.scroll());
    }

    private static float clamp(float scroll, float limit) {
        return Math.max(0f, Math.min(limit, scroll));
    }
}
