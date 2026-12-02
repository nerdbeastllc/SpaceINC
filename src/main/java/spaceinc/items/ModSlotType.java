package spaceinc.items;

import spaceinc.ui.hud.HudOverlay;

/**
 * Ship fitting slot categories. A modification only fits into a slot of its own category.
 */
public enum ModSlotType {
    WEAPON("WEAPON", "WEAPONS", 0.95f, 0.36f, 0.30f),
    SHIELD("SHIELD", "SHIELDS", 0.28f, 0.78f, 1.00f),
    PROPULSION("PROPULSION", "PROPULSION", 1.00f, 0.76f, 0.24f),
    UTILITY("UTILITY", "UTILITY", 0.36f, 0.88f, 0.58f);

    public final String label;
    public final String groupTitle;
    final float r, g, b;

    ModSlotType(String label, String groupTitle, float r, float g, float b) {
        this.label = label;
        this.groupTitle = groupTitle;
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public HudOverlay.Rgba accent() {
        return new HudOverlay.Rgba(r, g, b, 1.0f);
    }
}
