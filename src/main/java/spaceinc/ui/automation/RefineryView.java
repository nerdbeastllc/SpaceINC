package spaceinc.ui.automation;

/**
 * Which part of a refinery's layout is on screen: how far it is scrolled, and the drag
 * that is scrolling it.
 */
public final class RefineryView {
    /** PAN drags the empty background; the others drag a scroll bar's thumb. */
    public enum Drag { NONE, PAN, ACROSS, DOWN }

    public float scrollX = 0f;
    public float scrollY = 0f;
    public Drag drag = Drag.NONE;
    /** Where the drag took hold, in the terms of its kind. */
    float grabX = 0f;
    float grabY = 0f;
    /** The farthest the drag may scroll, fixed when it starts so the bar does not shift under it. */
    float limitX = 0f;
    float limitY = 0f;

    /** Back to the top left corner. */
    public void reset() {
        scrollX = 0f;
        scrollY = 0f;
        drag = Drag.NONE;
    }
}
