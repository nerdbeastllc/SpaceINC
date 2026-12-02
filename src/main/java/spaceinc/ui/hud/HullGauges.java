package spaceinc.ui.hud;

import spaceinc.combat.Hitpoints;
import spaceinc.game.GameState;

/**
 * The shield and hull gauges, just above the tank gauges.
 */
final class HullGauges {
    private static final float X = 18f;
    private static final float WIDTH = 410f;
    static final float HEIGHT = 62f;
    /** The tank gauges' distance from the bottom of the window, plus their height and a gap. */
    private static final float FROM_BOTTOM = 100f + 92f + 8f;
    private static final float BAR_X = 94f;
    private static final float BAR_WIDTH = 190f;
    private static final float ROW_GAP = 27f;

    static final HudOverlay.Rgba SHIELD_COLOR = new HudOverlay.Rgba(0.28f, 0.78f, 1.00f, 1.0f);
    private static final HudOverlay.Rgba HULL_GOOD = new HudOverlay.Rgba(0.36f, 0.88f, 0.48f, 1.0f);
    private static final HudOverlay.Rgba HULL_WORN = new HudOverlay.Rgba(1.00f, 0.66f, 0.20f, 1.0f);
    private static final HudOverlay.Rgba HULL_CRITICAL = new HudOverlay.Rgba(1.00f, 0.26f, 0.22f, 1.0f);
    private static final HudOverlay.Rgba BAR_BACK = new HudOverlay.Rgba(0.10f, 0.13f, 0.19f, 0.95f);

    /** A gauge row: its label, how full it is out of how much, and its color. */
    private record Row(String label, double value, double max, HudOverlay.Rgba color) {}

    private HullGauges() {}

    static float top(GameState s) {
        return s.winHeight - FROM_BOTTOM - HEIGHT;
    }

    static void draw(HudOverlay hud, GameState s) {
        float top = top(s);
        hud.drawRect(X, top, WIDTH, HEIGHT, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.72f));
        Hitpoints.Capacity max = s.ship.capacity();
        double hull = s.ship.hitpoints.hull(max);
        drawRow(hud, top + 12f, new Row("SHIELD", s.ship.hitpoints.shield(max), max.shield(), SHIELD_COLOR));
        drawRow(hud, top + 12f + ROW_GAP, new Row("HULL", hull, max.hull(), hullColor(hull / max.hull())));
    }

    /** Green while the hull is sound, orange once half is gone, red under a quarter. */
    static HudOverlay.Rgba hullColor(double fraction) {
        if (fraction < 0.25) return HULL_CRITICAL;
        return fraction < 0.5 ? HULL_WORN : HULL_GOOD;
    }

    private static void drawRow(HudOverlay hud, float y, Row row) {
        hud.drawText(X + 12, y + 2, 1.35f, row.label(), row.color());
        hud.drawRect(X + BAR_X, y, BAR_WIDTH, 14, BAR_BACK);
        if (row.max() <= 0.0) {
            hud.drawText(X + BAR_X + 8, y + 3, 1.15f, "NONE FITTED", HudOverlay.MUTED);
            return;
        }
        float fraction = (float) Math.min(1.0, row.value() / row.max());
        hud.drawRect(X + BAR_X, y, BAR_WIDTH * fraction, 14, row.color());
        String amount = String.format("%.0f / %.0f", Math.ceil(row.value()), row.max());
        hud.drawText(X + BAR_X + BAR_WIDTH + 10, y + 2, 1.35f, amount, HudOverlay.WHITE);
    }
}
