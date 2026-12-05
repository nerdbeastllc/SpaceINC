package spaceinc.ui.hud;

import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;

/** The galaxy map's note of where the campaign held is fought: a frame round the system of its stage. */
final class CampaignMark {
    private static final HudOverlay.Rgba GOLD_EDGE = new HudOverlay.Rgba(1.00f, 0.84f, 0.42f, 0.9f);

    private CampaignMark() {}

    /** True if the campaign held has its stage under way in this system. */
    static boolean marks(GameState s, String systemId) {
        CampaignRules.Stage stage = s.company.campaigns.current();
        return stage != null && stage.system().equals(systemId);
    }

    /** A frame round the star and "CAMPAIGN" above it. */
    static void draw(HudOverlay hud, GameState s, String systemId, HudOverlay.Pos star, float half) {
        if (!marks(s, systemId)) return;
        float size = half * 2f + 12f;
        float x = star.x - half - 6f;
        float y = star.y - half - 6f;
        hud.drawRect(x, y, size, 2f, GOLD_EDGE);
        hud.drawRect(x, y + size - 2f, size, 2f, GOLD_EDGE);
        hud.drawRect(x, y, 2f, size, GOLD_EDGE);
        hud.drawRect(x + size - 2f, y, 2f, size, GOLD_EDGE);
        hud.drawText(x, y - 14f, 1.15f, "CAMPAIGN", HudOverlay.GOLD);
    }
}
