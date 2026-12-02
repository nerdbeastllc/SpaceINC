package spaceinc.ui.fleet;

import spaceinc.drones.Drone;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ui.UiWindow;
import spaceinc.ui.WindowRect;

import java.util.ArrayList;
import java.util.List;

/**
 * Mouse handling for the fleet command window: moving, resizing, scrolling, selecting
 * drones and giving them orders.
 */
public final class FleetController {
    private FleetController() {}

    public static void toggle(GameState s) {
        s.fleet.open = !s.fleet.open;
        s.fleet.drag = FleetState.Drag.NONE;
        s.fleet.show(FleetState.Page.ROSTER);
        s.setStatus(s.fleet.open ? "OPENED FLEET COMMAND" : "CLOSED FLEET COMMAND");
    }

    /** Returns true if escape stepped back from an order the player was choosing. */
    public static boolean cancelChoice(GameState s) {
        if (!s.fleet.open || s.fleet.page == FleetState.Page.ROSTER) return false;
        s.fleet.show(FleetState.Page.ROSTER);
        return true;
    }

    static int rowCount(GameState s) {
        return s.fleet.page == FleetState.Page.ROSTER ? s.deployedDrones.size() : FleetChoices.of(s).size();
    }

    static int clampScroll(GameState s, int rowCount) {
        int max = rowCount - FleetLayout.of(s).visibleRows();
        s.fleet.scroll = Math.max(0, Math.min(s.fleet.scroll, max));
        return s.fleet.scroll;
    }

    /** The galaxy map covers the screen under it, so the window ignores the mouse then. */
    private static boolean isUnderMouse(GameState s, float mouseX, float mouseY) {
        return s.fleet.open && !s.galaxyMapOpen
            && FleetLayout.of(s).bounds().contains(mouseX, mouseY);
    }

    /** Returns true if the press was anywhere on the window. */
    public static boolean press(GameState s, float mouseX, float mouseY) {
        if (!isUnderMouse(s, mouseX, mouseY)) return false;
        if (FleetLayout.of(s).closeButton().contains(mouseX, mouseY)) {
            toggle(s);
        } else if (!tryBeginDrag(s, mouseX, mouseY)) {
            pressPage(s, mouseX, mouseY);
        }
        return true;
    }

    private static boolean tryBeginDrag(GameState s, float mouseX, float mouseY) {
        FleetLayout at = FleetLayout.of(s);
        if (at.resizeHandle().contains(mouseX, mouseY)) {
            begin(s, FleetState.Drag.RESIZE, at.right() - mouseX, at.bottom() - mouseY);
        } else if (at.titleBar().contains(mouseX, mouseY)) {
            begin(s, FleetState.Drag.MOVE, mouseX - at.x(), mouseY - at.y());
        } else if (at.scrollTrack().contains(mouseX, mouseY) && rowCount(s) > at.visibleRows()) {
            begin(s, FleetState.Drag.SCROLL, 0f, 0f);
            scrollToMouse(s, mouseY);
        } else {
            return false;
        }
        return true;
    }

    /** Fixes the window where it is shown now, so dragging starts from there. */
    private static void begin(GameState s, FleetState.Drag drag, float offsetX, float offsetY) {
        UiWindow.FLEET_COMMAND.apply(s, FleetLayout.of(s).bounds());
        s.fleet.drag = drag;
        s.fleet.dragOffsetX = offsetX;
        s.fleet.dragOffsetY = offsetY;
    }

    private static void pressPage(GameState s, float mouseX, float mouseY) {
        if (s.fleet.page == FleetState.Page.ROSTER) {
            pressRoster(s, mouseX, mouseY);
        } else {
            pressChooser(s, mouseX, mouseY);
        }
    }

    private static void pressRoster(GameState s, float mouseX, float mouseY) {
        if (tryRosterButton(s, mouseX, mouseY)) return;
        List<FleetRoster.Row> rows = FleetRoster.rows(s);
        int position = rowAt(s, rows.size(), mouseX, mouseY);
        if (position < 0) return;
        FleetRoster.Row row = rows.get(s.fleet.scroll + position);
        if (!row.here()) return;
        if (FleetLayout.of(s).viewButton(position).contains(mouseX, mouseY)) {
            view(s, row.drone());
        } else if (FleetCommand.isCommandable(s, row.drone())) {
            s.fleet.toggleSelected(row.drone().id);
        }
    }

    /** A button in the roster's rows: where it is, whether it may be pressed, and what it does. */
    private record Button(WindowRect at, boolean enabled, Runnable press) {}

    private static List<Button> rosterButtons(GameState s) {
        FleetLayout at = FleetLayout.of(s);
        List<Button> buttons = new ArrayList<>();
        for (FleetButton.Select b : FleetButton.Select.values()) {
            buttons.add(new Button(at.selectButton(b.ordinal()), true, () -> b.press(s)));
        }
        for (FleetButton.Order b : FleetButton.Order.values()) {
            buttons.add(new Button(at.orderButton(b.ordinal()), b.isAvailable(s), () -> b.give(s)));
        }
        for (FleetButton.Fight b : FleetButton.Fight.values()) {
            buttons.add(new Button(at.fightButton(b.ordinal()), b.isAvailable(s), () -> b.give(s)));
        }
        return buttons;
    }

    /** Returns true if the press was on one of the roster's buttons, pressing it if it is enabled. */
    private static boolean tryRosterButton(GameState s, float mouseX, float mouseY) {
        for (Button b : rosterButtons(s)) {
            if (b.at().contains(mouseX, mouseY)) {
                if (b.enabled()) b.press().run();
                return true;
            }
        }
        return false;
    }

    /** The only button under a list of choices is "cancel". */
    private static void pressChooser(GameState s, float mouseX, float mouseY) {
        if (FleetLayout.of(s).orderButton(0).contains(mouseX, mouseY)) {
            s.fleet.show(FleetState.Page.ROSTER);
            return;
        }
        List<FleetChoices.Choice> choices = FleetChoices.of(s);
        int position = rowAt(s, choices.size(), mouseX, mouseY);
        if (position < 0) return;
        choices.get(s.fleet.scroll + position).order().run();
        s.fleet.show(FleetState.Page.ROSTER);
    }

    /** How far down the shown rows the mouse is, or -1 if it is on none of them. */
    private static int rowAt(GameState s, int rowCount, float mouseX, float mouseY) {
        FleetLayout at = FleetLayout.of(s);
        int shown = Math.min(at.visibleRows(), rowCount - clampScroll(s, rowCount));
        for (int position = 0; position < shown; position++) {
            if (at.row(position).contains(mouseX, mouseY)) return position;
        }
        return -1;
    }

    private static void view(GameState s, Drone drone) {
        s.selectedTarget = TargetInfo.forDrone(drone);
        s.cameraFocus.lookAt(s.selectedTarget);
        s.setStatus("CAMERA FOCUS: " + s.selectedTarget.name);
    }

    public static void drag(GameState s, float mouseX, float mouseY) {
        switch (s.fleet.drag) {
            case MOVE -> move(s, mouseX, mouseY);
            case RESIZE -> resize(s, mouseX, mouseY);
            case SCROLL -> scrollToMouse(s, mouseY);
            case NONE -> { }
        }
    }

    public static void release(GameState s) {
        s.fleet.drag = FleetState.Drag.NONE;
    }

    private static void move(GameState s, float mouseX, float mouseY) {
        FleetState state = s.fleet;
        state.x = FleetLayout.within(mouseX - state.dragOffsetX, 0f, s.winWidth - state.width);
        state.y = FleetLayout.within(mouseY - state.dragOffsetY, 0f, s.winHeight - state.height);
    }

    private static void resize(GameState s, float mouseX, float mouseY) {
        FleetState state = s.fleet;
        state.width = FleetLayout.within(mouseX + state.dragOffsetX - state.x,
            FleetLayout.MIN_WIDTH, s.winWidth - state.x);
        state.height = FleetLayout.within(mouseY + state.dragOffsetY - state.y,
            FleetLayout.MIN_HEIGHT, s.winHeight - state.y);
    }

    /** Puts the middle of the scrollbar thumb under the mouse. */
    private static void scrollToMouse(GameState s, float mouseY) {
        FleetLayout at = FleetLayout.of(s);
        int rowCount = rowCount(s);
        float thumb = at.thumbHeight(Math.max(1, rowCount));
        float travel = Math.max(1f, at.scrollTrack().height() - thumb);
        float fraction = FleetLayout.within((mouseY - at.listTop() - thumb * 0.5f) / travel, 0f, 1f);
        s.fleet.scroll = Math.round(fraction * (rowCount - at.visibleRows()));
        clampScroll(s, rowCount);
    }

    /** Returns true if the mouse was over the window, so the wheel should not zoom the camera. */
    public static boolean scroll(GameState s, float mouseX, float mouseY, double wheel) {
        if (!isUnderMouse(s, mouseX, mouseY)) return false;
        s.fleet.scroll -= (int) Math.signum(wheel);
        clampScroll(s, rowCount(s));
        return true;
    }
}
