package spaceinc.ui.hud;

import spaceinc.combat.allies.AlliedShip;
import spaceinc.game.GameState;

import java.util.List;
import java.util.Locale;

/** The body of an allied ship's target card: who it flies for, what it is doing and how it is holding up. */
final class AllyCard {
    static final float HEIGHT = 128f;
    private static final float TEXT = 1.35f;

    private AllyCard() {}

    /** The three lines the card shows below its class. */
    static List<String> lines(GameState s, AlliedShip ship, String faction) {
        String condition = String.format(Locale.ROOT, "HULL %.0f%%", ship.healthFraction() * 100.0);
        if (ship.role == AlliedShip.Role.ESCORT) {
            long minutes = (long) Math.ceil(s.combat.allies.escorts.secondsLeft(s) / 60.0);
            condition += " · HIRE: " + minutes + " MIN LEFT";
        }
        return List.of("FACTION: " + faction, "STATE:  " + ship.doing, condition);
    }

    static void draw(HudOverlay hud, GameState s, HudOverlay.Pos panel) {
        AlliedShip ship = s.selectedTarget.ally;
        List<String> lines = lines(s, ship, s.selectedTarget.faction);
        hud.drawText(panel.x + 14, panel.y + 58, TEXT, lines.get(0), HudOverlay.WHITE);
        hud.drawText(panel.x + 14, panel.y + 76, TEXT, lines.get(1), HudOverlay.GREEN);
        hud.drawText(panel.x + 14, panel.y + 94, TEXT, lines.get(2), ship.healthFraction() < 0.35 ? HudOverlay.GOLD : HudOverlay.WHITE);
    }
}
