package spaceinc.ui.objectlist;

import spaceinc.game.GameState;
import spaceinc.ui.CombatKeys;

import java.util.List;

/**
 * Mouse handling for the object list panel: moving it by its title bar, resizing
 * it from either bottom corner, scrolling, switching tabs, folding moon lists and
 * targeting objects.
 */
public final class ObjectListController {
    private ObjectListController() {}

    static int clampScroll(GameState s, int rowCount) {
        int max = rowCount - ObjectListLayout.of(s).visibleRows();
        s.objectList.scroll = Math.max(0, Math.min(s.objectList.scroll, max));
        return s.objectList.scroll;
    }

    /** The galaxy map covers the screen under it, so the panel ignores the mouse then. */
    private static boolean isUnderMouse(GameState s, float mouseX, float mouseY) {
        return !s.galaxyMapOpen && ObjectListLayout.of(s).contains(mouseX, mouseY);
    }

    /** Returns true if the press was anywhere on the panel. */
    public static boolean press(GameState s, float mouseX, float mouseY) {
        if (!isUnderMouse(s, mouseX, mouseY)) return false;
        ObjectListLayout at = ObjectListLayout.of(s);
        if (tryBeginWindowDrag(s, mouseX, mouseY)) return true;
        if (mouseY < at.tabTop() + ObjectListLayout.TAB_HEIGHT) {
            selectTab(s, (int) ((mouseX - at.x()) / at.tabWidth()));
        } else if (mouseY >= at.listTop()) {
            pressList(s, mouseX, mouseY);
        }
        return true;
    }

    private static boolean tryBeginWindowDrag(GameState s, float mouseX, float mouseY) {
        ObjectListLayout at = ObjectListLayout.of(s);
        boolean nearBottom = mouseY >= at.bottom() - ObjectListLayout.HANDLE;
        if (nearBottom && mouseX <= at.x() + ObjectListLayout.HANDLE) {
            begin(s, ObjectListState.Drag.RESIZE_LEFT, mouseX - at.x(), at.bottom() - mouseY);
        } else if (nearBottom && mouseX >= at.right() - ObjectListLayout.HANDLE) {
            begin(s, ObjectListState.Drag.RESIZE_RIGHT, at.right() - mouseX, at.bottom() - mouseY);
        } else if (mouseY < at.tabTop()) {
            begin(s, ObjectListState.Drag.MOVE, mouseX - at.x(), mouseY - at.y());
        } else {
            return false;
        }
        return true;
    }

    /** Fixes the panel where it is shown now, so dragging starts from there. */
    private static void begin(GameState s, ObjectListState.Drag drag, float offsetX, float offsetY) {
        ObjectListLayout at = ObjectListLayout.of(s);
        ObjectListState state = s.objectList;
        state.x = at.x();
        state.y = at.y();
        state.width = at.width();
        state.height = at.height();
        state.drag = drag;
        state.dragOffsetX = offsetX;
        state.dragOffsetY = offsetY;
    }

    private static void selectTab(GameState s, int index) {
        ObjectListTab[] tabs = ObjectListTab.values();
        s.objectList.tab = tabs[Math.max(0, Math.min(tabs.length - 1, index))];
        s.objectList.scroll = 0;
    }

    private static void pressList(GameState s, float mouseX, float mouseY) {
        ObjectListLayout at = ObjectListLayout.of(s);
        List<ObjectListTab.Row> rows = s.objectList.tab.rows(s);
        int visibleIndex = (int) ((mouseY - at.listTop()) / ObjectListLayout.ROW_HEIGHT);
        if (visibleIndex >= at.visibleRows()) return;
        if (rows.size() > at.visibleRows() && mouseX >= at.scrollbarX() - 4) {
            s.objectList.drag = ObjectListState.Drag.SCROLL;
            scrollToMouse(s, mouseY);
            return;
        }
        int index = clampScroll(s, rows.size()) + visibleIndex;
        if (index >= rows.size()) return;
        pressRow(s, rows.get(index), mouseX - at.x());
    }

    private static void pressRow(GameState s, ObjectListTab.Row row, float offsetX) {
        if (row.foldKey() != null && offsetX < row.style().indent) {
            s.objectList.toggleCollapsed(row.foldKey());
            return;
        }
        CombatKeys.select(s, row.target().get());
    }

    public static void drag(GameState s, float mouseX, float mouseY) {
        switch (s.objectList.drag) {
            case MOVE -> move(s, mouseX, mouseY);
            case RESIZE_LEFT -> resizeLeft(s, mouseX, mouseY);
            case RESIZE_RIGHT -> resizeRight(s, mouseX, mouseY);
            case SCROLL -> scrollToMouse(s, mouseY);
            case NONE -> { }
        }
    }

    public static void release(GameState s) {
        s.objectList.drag = ObjectListState.Drag.NONE;
    }

    private static void move(GameState s, float mouseX, float mouseY) {
        ObjectListState state = s.objectList;
        state.x = ObjectListLayout.within(mouseX - state.dragOffsetX, 0f, s.winWidth - state.width);
        state.y = ObjectListLayout.within(mouseY - state.dragOffsetY, 0f, s.winHeight - state.height);
    }

    private static void resizeRight(GameState s, float mouseX, float mouseY) {
        ObjectListState state = s.objectList;
        state.width = ObjectListLayout.within(mouseX + state.dragOffsetX - state.x,
            ObjectListLayout.MIN_WIDTH, s.winWidth - state.x);
        resizeHeight(s, mouseY);
    }

    /** The right edge stays put while the left edge follows the mouse. */
    private static void resizeLeft(GameState s, float mouseX, float mouseY) {
        ObjectListState state = s.objectList;
        float right = state.x + state.width;
        state.x = Math.max(0f, Math.min(mouseX - state.dragOffsetX, right - ObjectListLayout.MIN_WIDTH));
        state.width = right - state.x;
        resizeHeight(s, mouseY);
    }

    private static void resizeHeight(GameState s, float mouseY) {
        ObjectListState state = s.objectList;
        state.height = ObjectListLayout.within(mouseY + state.dragOffsetY - state.y,
            ObjectListLayout.MIN_HEIGHT, s.winHeight - state.y);
    }

    /** Puts the middle of the scrollbar thumb under the mouse. */
    private static void scrollToMouse(GameState s, float mouseY) {
        ObjectListLayout at = ObjectListLayout.of(s);
        int rowCount = s.objectList.tab.rows(s).size();
        float thumb = at.thumbHeight(Math.max(1, rowCount));
        float travel = Math.max(1f, at.trackHeight() - thumb);
        float fraction = ObjectListLayout.within((mouseY - at.listTop() - thumb * 0.5f) / travel, 0f, 1f);
        s.objectList.scroll = Math.round(fraction * (rowCount - at.visibleRows()));
        clampScroll(s, rowCount);
    }

    /** Returns true if the mouse was over the panel, so the wheel should not zoom the camera. */
    public static boolean scroll(GameState s, float mouseX, float mouseY, double wheel) {
        if (!isUnderMouse(s, mouseX, mouseY)) return false;
        s.objectList.scroll -= (int) Math.signum(wheel);
        clampScroll(s, s.objectList.tab.rows(s).size());
        return true;
    }
}
