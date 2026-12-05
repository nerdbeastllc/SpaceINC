package spaceinc.ui.discovery;

import spaceinc.discovery.Discoveries;
import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;

/** Below the centre of the screen while a survey scan or a salvage job runs: what it is, and how far. */
public final class ScanBar {
    static final float WIDTH = 360f;
    static final float HEIGHT = 16f;
    static final float FROM_BOTTOM = 0.30f;
    static final HudOverlay.Rgba BACK = new HudOverlay.Rgba(0.05f, 0.06f, 0.10f, 0.85f);

    private ScanBar() {}

    /** What the bar says, or null when nothing runs. */
    static String label(GameState s) {
        Discoveries d = s.discoveries;
        if (d.scan.scanning() != null) return "SURVEY SCAN · " + percent(d.scan.share());
        if (d.scan.surveying() != null) return "SURVEYING " + d.scan.surveying() + " · " + percent(d.scan.share());
        if (d.salvage.site() != null) return "SALVAGING " + d.salvage.site().def.name() + " · " + percent(d.salvage.share(d.rules));
        return null;
    }

    static double share(GameState s) {
        Discoveries d = s.discoveries;
        return d.scan.active() ? d.scan.share() : d.salvage.share(d.rules);
    }

    private static String percent(double share) {
        return String.format("%.0f%%", Math.min(1.0, share) * 100);
    }

    public static void draw(HudOverlay hud, GameState s) {
        String label = label(s);
        if (label == null) return;
        float x = (s.winWidth - WIDTH) * 0.5f;
        float y = s.winHeight * (1f - FROM_BOTTOM);
        hud.drawText(x + (WIDTH - HudOverlay.textWidth(label, 1.3f)) * 0.5f, y - 22f, 1.3f, label, HudOverlay.GOLD);
        hud.drawRect(x, y, WIDTH, HEIGHT, BACK);
        hud.drawRect(x, y, WIDTH * (float) Math.min(1.0, share(s)), HEIGHT, HudOverlay.GOLD);
    }
}
