package spaceinc;

/**
 * The oxygen, hydrogen and xenon gauges above the speed panel, each with the number of
 * spare units in the cargo hold.
 */
final class TankGauges {
    private static final float X = 18f;
    private static final float WIDTH = 410f;
    private static final float HEIGHT = 92f;
    /** Height of the speed panel below, plus the gap to it. */
    private static final float FROM_BOTTOM = 100f;
    private static final float BAR_WIDTH = 190f;

    private static final HudOverlay.Rgba[] COLORS = {
        new HudOverlay.Rgba(0.26f, 0.56f, 1.00f, 1.0f),
        new HudOverlay.Rgba(1.00f, 0.86f, 0.18f, 1.0f),
        new HudOverlay.Rgba(1.00f, 0.28f, 0.24f, 1.0f)
    };

    private TankGauges() {}

    static void draw(HudOverlay hud, GameState s) {
        float top = s.winHeight - FROM_BOTTOM - HEIGHT;
        hud.drawRect(X, top, WIDTH, HEIGHT, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.72f));
        float y = top + 12f;
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) {
            drawGauge(hud, s, tank, y);
            y += 27f;
        }
    }

    private static void drawGauge(HudOverlay hud, GameState s, ShipTanks.Tank tank, float y) {
        HudOverlay.Rgba color = COLORS[tank.ordinal()];
        float level = (float) s.ship.tanks.level(tank);
        hud.drawText(X + 12, y + 2, 1.35f, tank.name(), color);
        hud.drawRect(X + 94, y, BAR_WIDTH, 14, new HudOverlay.Rgba(0.10f, 0.13f, 0.19f, 0.95f));
        hud.drawRect(X + 94, y, BAR_WIDTH * level, 14, color);
        // Rounded up, so that a gauge reads 0 only when the tank is empty.
        int percent = (int) Math.ceil(level * 100.0 - 1e-6);
        hud.drawText(X + 94 + BAR_WIDTH + 10, y + 2, 1.35f, percent + "%", HudOverlay.WHITE);
        int spare = ShipTanks.spareUnits(tank, s.ship.inventory);
        hud.drawText(X + 346, y + 2, 1.35f, "X" + spare, HudOverlay.MUTED);
    }
}
