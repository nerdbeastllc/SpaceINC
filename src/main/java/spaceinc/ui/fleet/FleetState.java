package spaceinc.ui.fleet;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * What the player has done with the fleet command window: whether and where it is shown,
 * which page and scroll position it is on, and which drones are selected.
 */
public final class FleetState {
    public enum Drag { NONE, MOVE, RESIZE, SCROLL }

    /** The drone list, or one of the lists an order is chosen from. */
    public enum Page { ROSTER, TARGETS, DROPOFFS }

    public boolean open = false;
    public Page page = Page.ROSTER;
    public int scroll = 0;
    /** The position is negative until the player moves or resizes the window. */
    public float x = -1f;
    public float y = -1f;
    public float width = FleetLayout.DEFAULT_WIDTH;
    public float height = FleetLayout.DEFAULT_HEIGHT;

    public Drag drag = Drag.NONE;
    /** From the mouse to the corner being dragged. */
    float dragOffsetX;
    float dragOffsetY;

    private final Set<Integer> selected = new HashSet<>();

    public boolean isSelected(int droneId) {
        return selected.contains(droneId);
    }

    public void toggleSelected(int droneId) {
        if (!selected.remove(droneId)) selected.add(droneId);
    }

    public void deselect(int droneId) {
        selected.remove(droneId);
    }

    /** Selects exactly these drones. */
    public void select(Collection<Integer> droneIds) {
        selected.clear();
        selected.addAll(droneIds);
    }

    public void clearSelection() {
        selected.clear();
    }

    public void show(Page next) {
        page = next;
        scroll = 0;
    }

    /** Forgets the selection and any half given order, for when the drones around have changed. */
    public void reset() {
        clearSelection();
        show(Page.ROSTER);
    }
}
