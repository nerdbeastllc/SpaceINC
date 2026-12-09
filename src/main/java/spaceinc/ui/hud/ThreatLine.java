package spaceinc.ui.hud;

import spaceinc.combat.threat.SystemAlert;
import spaceinc.game.GameState;

/**
 * One line in the top-left panel saying how things stand in the current system: "CALM" in
 * green, "HOSTILE ACTIVITY LIKELY" in yellow, or "SYSTEM UNDER ATTACK" in red. The heat
 * behind it is never shown.
 */
public final class ThreatLine {
    static final float X = 30f;
    static final float Y = 90f;
    private static final HudOverlay.Rgba YELLOW = new HudOverlay.Rgba(1.00f, 0.86f, 0.25f, 1.0f);
    private static final HudOverlay.Rgba RED = new HudOverlay.Rgba(1.00f, 0.30f, 0.26f, 1.0f);

    private ThreatLine() {}

    static String text(GameState s) {
        return SystemAlert.of(s).label;
    }

    static HudOverlay.Rgba color(SystemAlert alert) {
        return switch (alert) {
            case CALM -> HudOverlay.GREEN;
            case LIKELY -> YELLOW;
            case UNDER_ATTACK -> RED;
        };
    }

    static void draw(HudOverlay hud, GameState s) {
        SystemAlert alert = SystemAlert.of(s);
        hud.drawText(X, Y, 1.35f, alert.label, color(alert));
    }
}
