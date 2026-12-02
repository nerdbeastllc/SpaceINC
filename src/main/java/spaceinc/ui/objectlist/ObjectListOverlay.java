package spaceinc.ui.objectlist;

import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/**
 * Draws the movable, resizable object list panel: title bar, tabs, rows,
 * scrollbar and resize handles.
 */
public final class ObjectListOverlay {
    private static final HudOverlay.Rgba BACKGROUND = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.90f);
    private static final HudOverlay.Rgba TITLE = new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.96f);
    private static final HudOverlay.Rgba HIGHLIGHT = new HudOverlay.Rgba(0.10f, 0.24f, 0.34f, 0.96f);
    private static final HudOverlay.Rgba IDLE_TAB = new HudOverlay.Rgba(0.07f, 0.10f, 0.16f, 0.95f);
    private static final HudOverlay.Rgba TRACK = new HudOverlay.Rgba(0.07f, 0.10f, 0.15f, 0.90f);

    private ObjectListOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        ObjectListLayout at = ObjectListLayout.of(s);
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), BACKGROUND);
        hud.drawRect(at.x(), at.y(), at.width(), ObjectListLayout.TITLE_HEIGHT, TITLE);
        hud.drawRect(at.x(), at.y(), at.width(), 2, HudOverlay.CYAN);
        hud.drawText(at.x() + 12, at.y() + 8, 1.35f, "SYSTEM OBJECTS", HudOverlay.CYAN);
        drawTabs(hud, s.objectList.tab, at);
        drawRows(hud, s, at);
        drawResizeHandles(hud, at);
    }

    private static void drawTabs(HudOverlay hud, ObjectListTab selected, ObjectListLayout at) {
        float x = at.x();
        float y = at.tabTop();
        float width = at.tabWidth();
        for (ObjectListTab tab : ObjectListTab.values()) {
            boolean active = tab == selected;
            hud.drawRect(x + 1, y, width - 2, ObjectListLayout.TAB_HEIGHT, active ? HIGHLIGHT : IDLE_TAB);
            if (active) hud.drawRect(x + 1, y, width - 2, 2, HudOverlay.CYAN);
            float textX = x + (width - tab.label.length() * 7.8f) * 0.5f;
            hud.drawText(textX, y + 11, 1.3f, tab.label, active ? HudOverlay.WHITE : HudOverlay.MUTED);
            x += width;
        }
    }

    private static void drawRows(HudOverlay hud, GameState s, ObjectListLayout at) {
        ObjectListState state = s.objectList;
        List<ObjectListTab.Row> rows = state.tab.rows(s);
        if (rows.isEmpty()) {
            hud.drawText(at.x() + 14, at.listTop() + 8, 1.25f, state.tab.emptyMessage, HudOverlay.MUTED);
            return;
        }
        int first = ObjectListController.clampScroll(s, rows.size());
        int end = Math.min(rows.size(), first + at.visibleRows());
        String selected = s.selectedTarget == null ? null : s.selectedTarget.name;
        for (int i = first; i < end; i++) {
            ObjectListTab.Row row = rows.get(i);
            float y = at.listTop() + (i - first) * ObjectListLayout.ROW_HEIGHT;
            boolean isSelected = row.name().equals(selected);
            if (isSelected) {
                hud.drawRect(at.x() + 6, y, at.width() - 24, ObjectListLayout.ROW_HEIGHT - 2, HIGHLIGHT);
            }
            drawRow(hud, row, new HudOverlay.Pos(at.x(), y), isSelected);
        }
        if (rows.size() > at.visibleRows()) drawScrollbar(hud, at, rows.size(), first);
    }

    private static void drawRow(HudOverlay hud, ObjectListTab.Row row, HudOverlay.Pos pos, boolean selected) {
        ObjectListTab.Style style = row.style();
        if (!style.marker.isEmpty()) {
            hud.drawText(pos.x + 12, pos.y + 6, 1.35f, style.marker, HudOverlay.GOLD);
        }
        HudOverlay.Rgba color = style == ObjectListTab.Style.CHILD ? HudOverlay.MUTED : HudOverlay.WHITE;
        hud.drawText(pos.x + style.indent, pos.y + 6, 1.35f, row.name(), selected ? HudOverlay.CYAN : color);
        if (row.note() != null) {
            float after = pos.x + style.indent + HudOverlay.textWidth(row.name(), 1.35f) + 8f;
            hud.drawText(after, pos.y + 6, 1.35f, row.note(), HudOverlay.GOLD);
        }
    }

    private static void drawScrollbar(HudOverlay hud, ObjectListLayout at, int rowCount, int first) {
        float thumb = at.thumbHeight(rowCount);
        float travelled = (float) first / (rowCount - at.visibleRows());
        hud.drawRect(at.scrollbarX(), at.listTop(), 8, at.trackHeight(), TRACK);
        hud.drawRect(at.scrollbarX() + 1, at.listTop() + travelled * (at.trackHeight() - thumb), 6, thumb,
            HudOverlay.CYAN);
    }

    private static void drawResizeHandles(HudOverlay hud, ObjectListLayout at) {
        hud.drawRect(at.x() + 4, at.bottom() - 14, 10, 10, HudOverlay.CYAN);
        hud.drawRect(at.right() - 14, at.bottom() - 14, 10, 10, HudOverlay.CYAN);
    }
}
