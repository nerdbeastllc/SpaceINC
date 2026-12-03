package spaceinc.ui.hud;

import spaceinc.drones.SalvageOrder;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ui.WindowRect;

/**
 * On a wreck's card, beside ASSIGN DRONES: puts the mining drones to salvaging every wreck
 * in turn, nearest first, as the fleet window's SALVAGE WRECKS does.
 */
public final class SalvageAllButton {
    static final String LABEL = "SALVAGE ALL WRECKS";
    /** From the card's left edge; ASSIGN DRONES takes the first 204 px after a 14 px margin. */
    static final float X = 226f;
    static final float WIDTH = 214f;
    static final float HEIGHT = 26f;
    private static final HudOverlay.Rgba FACE = new HudOverlay.Rgba(0.10f, 0.24f, 0.34f, 0.95f);

    private SalvageAllButton() {}

    /** Where the button is on a card at cardX, on the row whose top is y. */
    public static WindowRect bounds(float cardX, float y) {
        return new WindowRect(cardX + X, y, WIDTH, HEIGHT);
    }

    static void draw(HudOverlay hud, TargetInfo sel, float cardX, float y) {
        if (!sel.isWreck()) return;
        WindowRect at = bounds(cardX, y);
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), FACE);
        hud.drawRect(at.x(), at.y(), at.width(), 1.5f, HudOverlay.GOLD);
        hud.drawText(at.x() + 10f, at.y() + 7f, 1.35f, LABEL, HudOverlay.WHITE);
    }

    /** @return true if the click was on the button of a wreck's card, which gives the order */
    public static boolean click(GameState s, TargetInfo sel, float cardX, float y, float clickX, float clickY) {
        if (!sel.isWreck() || !bounds(cardX, y).contains(clickX, clickY)) return false;
        SalvageOrder.give(s);
        return true;
    }
}
