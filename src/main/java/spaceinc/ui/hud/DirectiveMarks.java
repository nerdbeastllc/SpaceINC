package spaceinc.ui.hud;

import spaceinc.directive.Relay;
import spaceinc.game.GameState;

/**
 * The galaxy map's notes for the endgame: the relay's system once the Foundry has fallen, and
 * "THE WELLS STIR" under every known well once the eldest has decided they will.
 */
final class DirectiveMarks {
    private static final HudOverlay.Rgba STIR = new HudOverlay.Rgba(0.80f, 0.60f, 1.00f, 0.95f);

    private DirectiveMarks() {}

    static void draw(HudOverlay hud, GameState s, String systemId, float x, float y) {
        if (Relay.isIn(systemId) && s.directive.isOpen(s)) {
            hud.drawText(x, y, 1.1f, "COMMAND RELAY", RelayCard.HALCYON);
        } else if (s.directive.eldest.wellsStir() && s.wells.isKnown(systemId)) {
            hud.drawText(x, y, 1.1f, "THE WELLS STIR", STIR);
        }
    }
}
