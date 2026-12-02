package spaceinc.ui.fleet;

import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/**
 * Draws the fleet command window: the drone list with its buttons, or the list an
 * order is being chosen from.
 */
public final class FleetOverlay {
    private static final HudOverlay.Rgba BACKGROUND = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.95f);
    private static final HudOverlay.Rgba TITLE = new HudOverlay.Rgba(0.08f, 0.14f, 0.22f, 0.98f);
    private static final HudOverlay.Rgba SELECTED = new HudOverlay.Rgba(0.10f, 0.24f, 0.34f, 0.96f);
    private static final HudOverlay.Rgba ROW = new HudOverlay.Rgba(0.06f, 0.09f, 0.15f, 0.95f);
    private static final HudOverlay.Rgba BUTTON = new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f);
    private static final HudOverlay.Rgba DISABLED = new HudOverlay.Rgba(0.07f, 0.09f, 0.13f, 0.95f);
    private static final HudOverlay.Rgba TRACK = new HudOverlay.Rgba(0.07f, 0.10f, 0.15f, 0.90f);
    private static final float TEXT = 1.25f;
    /** Where the second part of a choice starts, from the left of its row. */
    private static final float DETAIL_INDENT = 250f;

    private FleetOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.fleet.open) return;
        FleetLayout at = FleetLayout.of(s);
        drawFrame(hud, at);
        if (s.fleet.page == FleetState.Page.ROSTER) {
            drawRoster(hud, s, at);
        } else {
            drawChooser(hud, s, at);
        }
        int rows = FleetController.rowCount(s);
        if (rows > at.visibleRows()) drawScrollbar(hud, s, at, rows);
    }

    private static void drawFrame(HudOverlay hud, FleetLayout at) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), BACKGROUND);
        hud.drawRect(at.x(), at.y(), at.width(), FleetLayout.TITLE_HEIGHT, TITLE);
        hud.drawRect(at.x(), at.y(), at.width(), 2, HudOverlay.CYAN);
        hud.drawText(at.x() + 12, at.y() + 8, 1.55f, "FLEET COMMAND", HudOverlay.CYAN);
        WindowRect close = at.closeButton();
        hud.drawRect(close.x(), close.y(), close.width(), close.height(), DISABLED);
        hud.drawText(close.x() + 6, close.y() + 5, 1.4f, "X", HudOverlay.WHITE);
        WindowRect handle = at.resizeHandle();
        hud.drawRect(handle.x() + 4, handle.y() + 4, 10, 10, HudOverlay.CYAN);
    }

    private static void drawRoster(HudOverlay hud, GameState s, FleetLayout at) {
        hud.drawText(at.x() + 14, at.toolbarY() + 8, TEXT, "SELECT:", HudOverlay.MUTED);
        for (FleetButton.Select button : FleetButton.Select.values()) {
            drawButton(hud, at.selectButton(button.ordinal()), button.label, true);
        }
        List<FleetLayout.Column> columns = at.columns();
        for (int i = 0; i < columns.size(); i++) {
            hud.drawText(columns.get(i).x(), at.headingY(), TEXT, FleetRoster.HEADINGS.get(i), HudOverlay.GOLD);
        }
        drawDrones(hud, s, at);
        hud.drawText(at.x() + 14, at.footerTextY(), TEXT, summary(s), HudOverlay.GREEN);
        for (FleetButton.Order order : FleetButton.Order.values()) {
            drawButton(hud, at.orderButton(order.ordinal()), order.label, order.isAvailable(s));
        }
        for (FleetButton.Fight fight : FleetButton.Fight.values()) {
            drawButton(hud, at.fightButton(fight.ordinal()), fight.label(), fight.isAvailable(s));
        }
    }

    private static void drawDrones(HudOverlay hud, GameState s, FleetLayout at) {
        List<FleetRoster.Row> rows = FleetRoster.rows(s);
        if (rows.isEmpty()) {
            hud.drawText(at.x() + 14, at.listTop() + 8, TEXT,
                "NO DRONES DEPLOYED - DEPLOY THEM FROM YOUR CARGO HOLD [I]", HudOverlay.MUTED);
            return;
        }
        int first = FleetController.clampScroll(s, rows.size());
        int shown = Math.min(at.visibleRows(), rows.size() - first);
        for (int position = 0; position < shown; position++) {
            drawDrone(hud, s, position, rows.get(first + position));
        }
    }

    private static void drawDrone(HudOverlay hud, GameState s, int position, FleetRoster.Row row) {
        FleetLayout at = FleetLayout.of(s);
        WindowRect area = at.row(position);
        boolean commandable = FleetCommand.isCommandable(s, row.drone());
        boolean selected = commandable && s.fleet.isSelected(row.drone().id);
        hud.drawRect(area.x(), area.y(), area.width(), area.height(), selected ? SELECTED : ROW);
        if (commandable) {
            hud.drawText(area.x() + 6, area.y() + 8, TEXT, selected ? "[X]" : "[ ]", HudOverlay.CYAN);
        }
        HudOverlay.Rgba color = row.here() ? HudOverlay.WHITE : HudOverlay.MUTED;
        List<FleetLayout.Column> columns = at.columns();
        for (int i = 0; i < columns.size(); i++) {
            FleetLayout.Column column = columns.get(i);
            hud.drawText(column.x(), area.y() + 8, TEXT, clip(row.cells().get(i), column.width() - 8f), color);
        }
        if (row.here()) drawButton(hud, at.viewButton(position), "VIEW", true);
    }

    /** Says who the next order goes to. */
    private static String summary(GameState s) {
        int selected = FleetCommand.selected(s).size();
        if (selected > 0) return "ORDERS GO TO " + selected + " SELECTED DRONE(S)";
        int all = FleetCommand.commandable(s).size();
        if (all == 0) return "NO DRONES HERE TAKE ORDERS";
        return "NONE SELECTED - ORDERS GO TO ALL " + all + " DRONE(S) HERE";
    }

    private static void drawChooser(HudOverlay hud, GameState s, FleetLayout at) {
        boolean targets = s.fleet.page == FleetState.Page.TARGETS;
        hud.drawText(at.x() + 14, at.toolbarY() + 6, 1.55f,
            targets ? "CHOOSE A TARGET" : "CHOOSE A DROPOFF", HudOverlay.GOLD);
        if (targets) {
            hud.drawText(at.x() + 14, at.headingY(), TEXT,
                "FOR AN ASTEROID, CLICK IT IN SPACE AND IT IS LISTED FIRST", HudOverlay.MUTED);
        }
        drawChoices(hud, s, at);
        hud.drawText(at.x() + 14, at.footerTextY(), TEXT, summary(s), HudOverlay.GREEN);
        drawButton(hud, at.orderButton(0), "CANCEL", true);
    }

    private static void drawChoices(HudOverlay hud, GameState s, FleetLayout at) {
        List<FleetChoices.Choice> choices = FleetChoices.of(s);
        if (choices.isEmpty()) {
            hud.drawText(at.x() + 14, at.listTop() + 8, TEXT, "NOTHING HERE FOR THESE DRONES", HudOverlay.MUTED);
            return;
        }
        int first = FleetController.clampScroll(s, choices.size());
        int shown = Math.min(at.visibleRows(), choices.size() - first);
        for (int position = 0; position < shown; position++) {
            WindowRect area = at.row(position);
            FleetChoices.Choice choice = choices.get(first + position);
            hud.drawRect(area.x(), area.y(), area.width(), area.height(), ROW);
            hud.drawText(area.x() + 10, area.y() + 8, TEXT,
                clip(choice.label(), DETAIL_INDENT - 18f), HudOverlay.WHITE);
            hud.drawText(area.x() + DETAIL_INDENT, area.y() + 8, TEXT,
                clip(choice.detail(), area.width() - DETAIL_INDENT - 8f), HudOverlay.MUTED);
        }
    }

    private static void drawButton(HudOverlay hud, WindowRect at, String label, boolean enabled) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), enabled ? BUTTON : DISABLED);
        hud.drawRect(at.x(), at.y(), at.width(), 1.5f, enabled ? HudOverlay.CYAN : HudOverlay.MUTED);
        // Each character is six units wide, the last without its one unit of spacing.
        float textWidth = (label.length() * 6f - 1f) * TEXT;
        hud.drawText(at.x() + (at.width() - textWidth) * 0.5f, at.y() + (at.height() - 7f * TEXT) * 0.5f,
            TEXT, label, enabled ? HudOverlay.WHITE : HudOverlay.MUTED);
    }

    private static void drawScrollbar(HudOverlay hud, GameState s, FleetLayout at, int rowCount) {
        float track = at.scrollTrack().height();
        float thumb = at.thumbHeight(rowCount);
        float travelled = (float) FleetController.clampScroll(s, rowCount) / (rowCount - at.visibleRows());
        hud.drawRect(at.scrollbarX(), at.listTop(), 8, track, TRACK);
        hud.drawRect(at.scrollbarX() + 1, at.listTop() + travelled * (track - thumb), 6, thumb, HudOverlay.CYAN);
    }

    /** As much of the text as fits in this width, keeping an asteroid's number on the end. */
    private static String clip(String text, float width) {
        int room = Math.max(0, (int) (width / (6f * TEXT)));
        if (text.length() <= room) return text;
        int numberAt = text.lastIndexOf(" #");
        String number = numberAt < 0 ? "" : text.substring(numberAt);
        if (number.length() >= room) return text.substring(0, room);
        return text.substring(0, room - number.length()) + number;
    }
}
