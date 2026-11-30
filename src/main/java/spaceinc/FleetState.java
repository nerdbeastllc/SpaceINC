package spaceinc;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * What the player has done with the fleet command window: whether and where it is shown,
 * which page and scroll position it is on, and which drones are selected.
 */
final class FleetState {
    enum Drag { NONE, MOVE, RESIZE, SCROLL }

    /** The drone list, or one of the lists an order is chosen from. */
    enum Page { ROSTER, TARGETS, DROPOFFS }

    boolean open = false;
    Page page = Page.ROSTER;
    int scroll = 0;
    /** The position is negative until the player moves or resizes the window. */
    float x = -1f;
    float y = -1f;
    float width = FleetLayout.DEFAULT_WIDTH;
    float height = FleetLayout.DEFAULT_HEIGHT;

    Drag drag = Drag.NONE;
    /** From the mouse to the corner being dragged. */
    float dragOffsetX;
    float dragOffsetY;

    private final Set<Integer> selected = new HashSet<>();

    boolean isSelected(int droneId) {
        return selected.contains(droneId);
    }

    void toggleSelected(int droneId) {
        if (!selected.remove(droneId)) selected.add(droneId);
    }

    void deselect(int droneId) {
        selected.remove(droneId);
    }

    /** Selects exactly these drones. */
    void select(Collection<Integer> droneIds) {
        selected.clear();
        selected.addAll(droneIds);
    }

    void clearSelection() {
        selected.clear();
    }

    void show(Page next) {
        page = next;
        scroll = 0;
    }

    /** Forgets the selection and any half given order, for when the drones around have changed. */
    void reset() {
        clearSelection();
        show(Page.ROSTER);
    }
}
