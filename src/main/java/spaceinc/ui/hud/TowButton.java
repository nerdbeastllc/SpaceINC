package spaceinc.ui.hud;

import spaceinc.game.GameState;
import spaceinc.ship.SurvivalController;
import spaceinc.ship.TowCall;
import spaceinc.ui.WindowRect;

/** CALL FOR TOW, on its own row under the ship card's buttons. */
public final class TowButton {
    /** The ship card's height, with room for this row. */
    public static final float CARD_HEIGHT = 184f;
    private static final float TOP = 140f;
    private static final float LEFT = 14f;
    private static final float WIDTH = 300f;
    private static final float HEIGHT = 30f;

    private TowButton() {}

    private static WindowRect button(float cardX, float cardY) {
        return new WindowRect(cardX + LEFT, cardY + TOP, WIDTH, HEIGHT);
    }

    static String label(GameState s) {
        return "CALL FOR TOW: " + SurvivalController.rescueFee(s) + " CR";
    }

    static void draw(HudOverlay hud, GameState s, float cardX, float cardY) {
        WindowRect b = button(cardX, cardY);
        boolean offered = TowCall.refusal(s) == null;
        HudOverlay.Rgba accent = offered ? HudOverlay.GOLD : HudOverlay.MUTED;
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.24f, 0.16f, 0.06f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, accent);
        hud.drawText(b.x() + 10, b.y() + 9, 1.25f, label(s), offered ? HudOverlay.WHITE : HudOverlay.MUTED);
    }

    /** @return true if the click was on the button */
    public static boolean click(GameState s, float cardX, float mouseX, float mouseY) {
        if (!button(cardX, 18f).contains(mouseX, mouseY)) return false;
        TowCall.ask(s);
        return true;
    }
}
