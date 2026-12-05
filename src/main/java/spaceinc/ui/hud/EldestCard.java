package spaceinc.ui.hud;

import spaceinc.directive.Eldest;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;

import java.util.List;
import java.util.Locale;

/** The body of the eldest's target card: that it sings, how near to stay, how long it has listened, and what it decided. */
final class EldestCard {
    static final float HEIGHT = 130f;
    private static final float TEXT = 1.35f;
    private static final float ROW = 18f;

    private EldestCard() {}

    static boolean shows(TargetInfo sel) {
        return sel.eldest;
    }

    /** The three lines the card shows below its class. */
    static List<String> lines(GameState s) {
        Eldest eldest = s.directive.eldest;
        float distance = s.ship.position.distance(eldest.position());
        return List.of("SENSORS: ONE VOICE, LOWER THAN ANY", String.format(Locale.ROOT, "DIST: %.0f KM", distance) + reach(s, eldest),
            decision(eldest));
    }

    private static String reach(GameState s, Eldest eldest) {
        return eldest.isNear(s) ? " · IT IS LISTENING" : String.format(Locale.ROOT, " · STAY WITHIN %.0f KM",
            s.directive.rules.eldest().near());
    }

    static String decision(Eldest eldest) {
        if (eldest.wellsStir()) return "IT HAS DECIDED: THE WELLS STIR";
        if (eldest.hasDecided()) return "IT HAS DECIDED: THE WELLS STAY CLOSED";
        return String.format(Locale.ROOT, "LISTENING: %.0f%%", eldest.listenedShare() * 100.0);
    }

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos panel) {
        List<String> lines = lines(s);
        HudOverlay.Rgba[] colors = {ChoirCard.SONG, HudOverlay.WHITE, s.directive.eldest.hasDecided() ? HudOverlay.GOLD : HudOverlay.MUTED};
        for (int i = 0; i < lines.size(); i++) {
            hud.drawText(panel.x + 14, panel.y + 62 + i * ROW, TEXT, lines.get(i), colors[i]);
        }
    }
}
