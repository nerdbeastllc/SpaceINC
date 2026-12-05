package spaceinc.ui.hud;

import spaceinc.directive.Directive;
import spaceinc.directive.Relay;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ui.WindowRect;

import java.util.List;
import java.util.Locale;

/**
 * The body of the command relay's target card: what it is, whether the Directive is open or settled,
 * how near the ship is, and HAIL.
 */
public final class RelayCard {
    static final float HEIGHT = 150f;
    static final float CARD_WIDTH = 590f;
    static final float CARD_MARGIN = 18f;
    static final float FIRST_LINE = 62f;
    static final float ROW = 18f;
    static final float TEXT = 1.35f;
    static final float BUTTON_TOP = 112f;
    static final float BUTTON_W = 120f;
    static final float BUTTON_H = 26f;
    static final HudOverlay.Rgba HALCYON = new HudOverlay.Rgba(0.70f, 0.72f, 0.76f, 1.0f);

    private RelayCard() {}

    static boolean shows(TargetInfo sel) {
        return sel.relay;
    }

    /** The three lines the card shows below its class. */
    static List<String> lines(GameState s) {
        float distance = s.ship.position.distance(Relay.position());
        String reach = Relay.isNear(s) ? " · IN RANGE TO HAIL"
            : String.format(Locale.ROOT, " · HAIL FROM WITHIN %.0f KM", s.directive.rules.relay().near());
        return List.of("SIGNAL: A DISH TURNING IN STEP WITH THE PULSAR", state(s),
            String.format(Locale.ROOT, "DIST: %.0f KM", distance) + reach);
    }

    static String state(GameState s) {
        Directive d = s.directive;
        if (d.isSettled()) return "DIRECTIVE: " + d.rules.ending(d.ending()).name();
        if (d.isOpen(s)) return "THE FOUNDRY HAS FALLEN · THE DIRECTIVE CAN BE OPENED";
        return "FOREMAN LISTENS FOR REGISTERED HALCYON PERSONNEL";
    }

    static WindowRect button(GameState s) {
        return new WindowRect(s.winWidth - CARD_WIDTH - CARD_MARGIN + 14f, CARD_MARGIN + BUTTON_TOP, BUTTON_W, BUTTON_H);
    }

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos panel) {
        List<String> lines = lines(s);
        HudOverlay.Rgba[] colors = {HALCYON, s.directive.isOpen(s) ? HudOverlay.GOLD : HudOverlay.MUTED, HudOverlay.WHITE};
        for (int i = 0; i < lines.size(); i++) {
            hud.drawText(panel.x + 14, panel.y + FIRST_LINE + i * ROW, TEXT, lines.get(i), colors[i]);
        }
        WindowRect b = button(s);
        HudOverlay.Rgba edge = Relay.isNear(s) ? HudOverlay.GREEN : HudOverlay.MUTED;
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.09f, 0.20f, 0.28f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, edge);
        hud.drawText(b.x() + 10f, b.y() + 7f, TEXT, "HAIL", HudOverlay.WHITE);
    }

    /** A click on HAIL. @return true if it was on the button */
    public static boolean click(GameState s, float x, float y) {
        TargetInfo sel = s.selectedTarget;
        if (sel == null || !sel.relay || !button(s).contains(x, y)) return false;
        s.setStatus(s.directive.hail(s));
        return true;
    }
}
