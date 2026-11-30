package spaceinc;

import java.util.HashSet;
import java.util.Set;

/**
 * What the player has done with the object list panel: where it is, how big it is,
 * which tab and scroll position it shows and which planets are folded away.
 */
public final class ObjectListState {
    enum Drag { NONE, MOVE, RESIZE_LEFT, RESIZE_RIGHT, SCROLL }

    ObjectListTab tab = ObjectListTab.PLANETS;
    int scroll = 0;
    /** Position and height are negative until the player moves or resizes the panel. */
    float x = -1f;
    float y = -1f;
    float width = ObjectListLayout.DEFAULT_WIDTH;
    float height = -1f;

    Drag drag = Drag.NONE;
    /** From the mouse to the corner being dragged. */
    float dragOffsetX;
    float dragOffsetY;

    private final Set<String> collapsed = new HashSet<>();

    boolean isCollapsed(String key) {
        return collapsed.contains(key);
    }

    void toggleCollapsed(String key) {
        if (!collapsed.remove(key)) collapsed.add(key);
    }
}
