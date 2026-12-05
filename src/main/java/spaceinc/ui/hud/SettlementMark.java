package spaceinc.ui.hud;

import spaceinc.config.SettlementRules;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlements;

import java.util.List;

/** The galaxy map's note of the company's settlements and colonies in a system. */
final class SettlementMark {
    private SettlementMark() {}

    /** "COLONY: HOLDFAST" or "2 SETTLEMENTS", or empty when the system has none. */
    static String text(GameState s, String systemId) {
        List<PlayerStructure> here = Settlements.all(s).stream().filter(ps -> ps.systemId.equals(systemId)).toList();
        if (here.isEmpty()) return "";
        if (here.size() > 1) return here.size() + " SETTLEMENTS";
        PlayerStructure ps = here.get(0);
        String level = ps.settlement.level == SettlementRules.Level.COLONY ? "COLONY: " : "SETTLEMENT: ";
        return level + ps.settlement.name;
    }

    static void draw(HudOverlay hud, GameState s, String systemId, float x, float y) {
        String text = text(s, systemId);
        if (!text.isEmpty()) hud.drawText(x, y, 1.15f, text, HudOverlay.GREEN);
    }
}
