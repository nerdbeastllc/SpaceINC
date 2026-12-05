package spaceinc.ui.hud;

import spaceinc.choir.ChoirCreature;
import spaceinc.choir.Herd;
import spaceinc.choir.Leviathan;
import spaceinc.config.ChoirRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;

import java.util.List;
import java.util.Locale;

/**
 * The body of a drifter's or leviathan's target card: that the sensors hear it singing, what it is
 * doing, how to gather its resin, and what hunting it costs. Its class says it is not hostile.
 */
final class ChoirCard {
    static final float HEIGHT = 168f;
    private static final float TEXT = 1.35f;
    private static final float ROW = 18f;
    static final HudOverlay.Rgba SONG = new HudOverlay.Rgba(0.78f, 0.62f, 1.00f, 1.0f);

    private ChoirCard() {}

    static boolean shows(TargetInfo sel) {
        return sel.combatTarget != null && sel.combatTarget.isChoir();
    }

    /** The five lines the card shows below its class. */
    static List<String> lines(GameState s, ChoirCreature c) {
        boolean locked = s.combat.lock.isOn(c);
        return List.of(
            "SENSORS: SINGING ON EVERY BAND",
            "STATE:  " + doing(s, c) + String.format(Locale.ROOT, " · HULL %.0f%%", c.hullShare() * 100.0),
            gathering(s, c),
            "HUNTING IT COSTS HOLDOUT AND DRIFTBORN STANDING",
            locked ? "LOCKED ON" : "PICK AGAIN TO LOCK ON");
    }

    /** What a drifter's herd or a leviathan is doing. */
    static String doing(GameState s, ChoirCreature c) {
        if (c.kind == ChoirCreature.Kind.DRIFTER) {
            Herd herd = s.choir.herd();
            return herd == null ? "ALONE" : herd.mood().name();
        }
        Leviathan l = s.choir.leviathan();
        return l == null ? "UP" : l.phase().name();
    }

    /** How long until resin sheds while staying near, or how near to come. */
    static String gathering(GameState s, ChoirCreature c) {
        double in = s.choir.shedIn(s);
        if (in >= 0) return String.format(Locale.ROOT, "STAYING NEAR: RESIN SHEDS IN %.0f S", Math.ceil(in));
        ChoirRules rules = s.choir.rules;
        double near = c.kind == ChoirCreature.Kind.DRIFTER ? rules.drifters().harvest().near() : rules.leviathans().harvest().near();
        return String.format(Locale.ROOT, "STAY WITHIN %.0f KM WHILE IT IS CALM TO GATHER RESIN", near);
    }

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos panel) {
        if (!(s.selectedTarget.combatTarget instanceof ChoirCreature c)) return;
        List<String> lines = lines(s, c);
        HudOverlay.Rgba[] colors = {SONG, HudOverlay.WHITE, HudOverlay.GREEN, HudOverlay.GOLD, HudOverlay.MUTED};
        for (int i = 0; i < lines.size(); i++) {
            hud.drawText(panel.x + 14, panel.y + 62 + i * ROW, TEXT, lines.get(i), colors[i]);
        }
    }
}
