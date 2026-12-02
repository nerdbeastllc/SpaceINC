package spaceinc.ui.hud;

import spaceinc.combat.AttackAlert;
import spaceinc.game.GameState;

/**
 * The red warning under the status banner, at the top left, while something of the player's is under fire.
 */
final class AttackAlertBanner {
    static final float LEFT = 18f;
    static final float WIDTH = 560f;
    static final float HEIGHT = 34f;
    /** Just below the status banner, which ends at 160. */
    static final float TOP = 166f;
    private static final HudOverlay.Rgba LIT = new HudOverlay.Rgba(0.70f, 0.06f, 0.05f, 0.92f);
    private static final HudOverlay.Rgba DIM = new HudOverlay.Rgba(0.30f, 0.03f, 0.03f, 0.85f);
    private static final HudOverlay.Rgba TEXT = new HudOverlay.Rgba(1.00f, 0.92f, 0.86f, 1.0f);

    private AttackAlertBanner() {}

    static void draw(HudOverlay hud, GameState s) {
        AttackAlert alert = s.combat.alert;
        if (!alert.isActive()) return;
        float x = LEFT;
        hud.drawRect(x, TOP, WIDTH, HEIGHT, alert.isLit(s.currentElapsed) ? LIT : DIM);
        hud.drawText(x + 16, TOP + 10, 1.7f, alert.message(), TEXT);
    }
}
