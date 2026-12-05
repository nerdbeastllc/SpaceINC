package spaceinc.ui.story;

import spaceinc.config.ReputationRules;
import spaceinc.game.GameState;
import spaceinc.story.Reputation;
import spaceinc.story.StandingBand;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * How each faction sees the company: its band and standing on a bar from hostile to allied,
 * and a line about it. Factions not yet met show as unknown.
 */
public final class FactionsWindow {
    static final float WIDTH = 720f;
    static final float ROW = 54f;
    static final float BAR_W = 220f;
    static final float BAR_H = 8f;
    static final String UNKNOWN = "UNKNOWN";

    private FactionsWindow() {}

    public static void toggle(GameState s) {
        StoryWindowState w = s.storyWindows;
        w.factionsOpen = !w.factionsOpen;
        w.logOpen = false;
        w.contractsOpen = false;
        w.archiveOpen = false;
    }

    static float height() {
        return StoryPanel.CONTENT_Y + ReputationRules.get().factions().size() * ROW + StoryPanel.MARGIN;
    }

    /** "FRIENDLY (+34)", or UNKNOWN for a faction not met. */
    static String standingText(Reputation reputation, String faction) {
        if (!reputation.hasMet(faction)) return UNKNOWN;
        long value = Math.round(reputation.of(faction));
        return reputation.band(faction) + " (" + (value > 0 ? "+" : "") + value + ")";
    }

    static HudOverlay.Rgba bandColor(StandingBand band) {
        return switch (band) {
            case HOSTILE -> new HudOverlay.Rgba(1.00f, 0.30f, 0.28f, 1f);
            case UNFRIENDLY -> new HudOverlay.Rgba(1.00f, 0.62f, 0.30f, 1f);
            case NEUTRAL -> HudOverlay.WHITE;
            case FRIENDLY -> HudOverlay.GREEN;
            case ALLIED -> HudOverlay.CYAN;
        };
    }

    public static void draw(HudOverlay hud, GameState s) {
        if (!s.storyWindows.factionsOpen) return;
        WindowRect panel = StoryPanel.area(s, WIDTH, height());
        StoryPanel.frame(hud, panel, "FACTIONS", "N TO CLOSE");
        float y = panel.y() + StoryPanel.CONTENT_Y;
        for (ReputationRules.Faction faction : ReputationRules.get().factions().values()) {
            drawRow(hud, s.story.reputation, faction, new HudOverlay.Pos(panel.x() + StoryPanel.MARGIN, y));
            y += ROW;
        }
    }

    private static void drawRow(HudOverlay hud, Reputation reputation, ReputationRules.Faction faction, HudOverlay.Pos at) {
        boolean met = reputation.hasMet(faction.key());
        StandingBand band = reputation.band(faction.key());
        HudOverlay.Rgba color = met ? bandColor(band) : StoryPanel.MUTED;
        hud.drawText(at.x, at.y, 1.45f, met ? faction.name() : UNKNOWN + " FACTION", met ? HudOverlay.GOLD : StoryPanel.MUTED);
        float barX = at.x + WIDTH - StoryPanel.MARGIN * 2f - BAR_W;
        hud.drawText(barX - 10f - HudOverlay.textWidth(standingText(reputation, faction.key()), 1.25f), at.y + 1f, 1.25f,
            standingText(reputation, faction.key()), color);
        hud.drawRect(barX, at.y + 2f, BAR_W, BAR_H, new HudOverlay.Rgba(0.10f, 0.13f, 0.19f, 1f));
        hud.drawRect(barX + BAR_W * 0.5f - 0.5f, at.y, 1f, BAR_H + 4f, StoryPanel.MUTED);
        if (met) drawFill(hud, reputation.of(faction.key()), new HudOverlay.Pos(barX, at.y + 2f), color);
        hud.drawText(at.x, at.y + 22f, 1.2f, met ? faction.about() : "NOT YET MET", StoryPanel.MUTED);
    }

    /** The bar fills from the middle: right for good standing, left for bad. */
    private static void drawFill(HudOverlay hud, double standing, HudOverlay.Pos bar, HudOverlay.Rgba color) {
        float half = BAR_W * 0.5f;
        float length = (float) (half * Math.abs(standing) / ReputationRules.HIGHEST);
        float from = standing >= 0 ? bar.x + half : bar.x + half - length;
        hud.drawRect(from, bar.y, length, BAR_H, color);
    }
}
