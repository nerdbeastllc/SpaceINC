package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.ship.WarpDrive;
import spaceinc.ui.WindowRect;

/**
 * The oxygen, hydrogen and xenon gauges above the speed panel, each with the number of
 * spare units in the cargo hold.
 */
public final class TankGauges {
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

    private static final float BUTTON_GAP = 8f;
    private static final HudOverlay.Rgba PURPLE = new HudOverlay.Rgba(0.70f, 0.30f, 1.00f, 1.0f);

    private TankGauges() {}

    /** The warp drive's square button, beside the gauges. */
    public static WindowRect warpButton(GameState s) {
        return new WindowRect(X + WIDTH + BUTTON_GAP, s.winHeight - FROM_BOTTOM - HEIGHT, HEIGHT, HEIGHT);
    }

    private static void drawWarpButton(HudOverlay hud, GameState s) {
        WindowRect b = warpButton(s);
        boolean on = s.ship.isWarping();
        boolean ready = on || WarpDrive.hasXenon(s);
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.10f, 0.05f, 0.18f, on ? 0.92f : 0.72f));
        HudOverlay.Rgba edge = on ? PURPLE : ready ? HudOverlay.MUTED : new HudOverlay.Rgba(0.35f, 0.15f, 0.15f, 1f);
        float t = on ? 4f : 2f;
        hud.drawRect(b.x(), b.y(), b.width(), t, edge);
        hud.drawRect(b.x(), b.y() + b.height() - t, b.width(), t, edge);
        hud.drawRect(b.x(), b.y(), t, b.height(), edge);
        hud.drawRect(b.x() + b.width() - t, b.y(), t, b.height(), edge);
        drawCentredIn(hud, b, 16f, 1.8f, "WARP", on ? PURPLE : HudOverlay.WHITE);
        drawCentredIn(hud, b, 42f, 1.5f, on ? "ON" : ready ? "OFF" : "NO XE", on ? PURPLE : HudOverlay.MUTED);
        drawCentredIn(hud, b, 68f, 1.3f, "[X]", HudOverlay.MUTED);
    }

    private static void drawCentredIn(HudOverlay hud, WindowRect box, float down, float scale, String text,
                                      HudOverlay.Rgba color) {
        float width = (text.length() * 6f - 1f) * scale;
        hud.drawText(box.x() + (box.width() - width) * 0.5f, box.y() + down, scale, text, color);
    }

    static void draw(HudOverlay hud, GameState s) {
        float top = s.winHeight - FROM_BOTTOM - HEIGHT;
        hud.drawRect(X, top, WIDTH, HEIGHT, new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.72f));
        float y = top + 12f;
        for (ShipTanks.Tank tank : ShipTanks.Tank.values()) {
            drawGauge(hud, s, tank, y);
            y += 27f;
        }
        drawWarpButton(hud, s);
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
