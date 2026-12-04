package spaceinc.ui.company;

import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;

/** Across the top of the HUD for a few seconds after a rank-up: "RANK 2 · LICENSED CONTRACTOR". */
public final class RankBanner {
    static final float TOP = 96f;
    static final float HEIGHT = 46f;
    static final float SCALE = 2.2f;

    private RankBanner() {}

    static String text(GameState s) {
        return "RANK " + s.company.rank() + " · " + s.company.rankName();
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.company.ranking.bannerShowing(s)) return;
        String text = text(s);
        float width = HudOverlay.textWidth(text, SCALE) + 80f;
        float x = (s.winWidth - width) * 0.5f;
        hud.drawRect(x, TOP, width, HEIGHT, new HudOverlay.Rgba(0.05f, 0.06f, 0.10f, 0.92f));
        hud.drawRect(x, TOP, width, 2f, HudOverlay.GOLD);
        hud.drawRect(x, TOP + HEIGHT - 2f, width, 2f, HudOverlay.GOLD);
        hud.drawText(x + 40f, TOP + 14f, SCALE, text, HudOverlay.GOLD);
    }
}
