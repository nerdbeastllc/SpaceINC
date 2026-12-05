package spaceinc.ui.discovery;

import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.discovery.SurveyScan;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.TextWrap;

/**
 * The part of the target card for a site: what it is, and SALVAGE or how to scan it. A site with
 * Halcyon salvage left shows the usual ores and ASSIGN DRONES above this.
 */
public final class SiteCard {
    static final float CARD_X_MARGIN = 18f;
    static final float CARD_WIDTH = 590f;
    static final float CARD_TOP = 18f;
    /** Where the ore list ends, before any ASSIGN DRONES row. */
    static final float ORES_TOP = 118f;
    static final float FIRST_LINE = 78f;
    static final float SECTION = 92f;
    static final float LINE = 20f;
    static final float TEXT = 1.3f;
    static final float BUTTON_W = 160f;
    static final float BUTTON_H = 26f;
    static final int WRAP = 70;

    private SiteCard() {}

    /** The site section's top, below anything the mining part of the card drew. */
    static float top(TargetInfo sel, boolean hasMiners) {
        if (sel.deposits.isEmpty()) return CARD_TOP + FIRST_LINE;
        return CARD_TOP + ORES_TOP + sel.deposits.size() * LINE + (hasMiners ? 40f : 8f);
    }

    /** The whole card's height for a site. */
    public static float height(TargetInfo sel, boolean hasMiners) {
        return top(sel, hasMiners) - CARD_TOP + SECTION;
    }

    static WindowRect button(GameState s, TargetInfo sel, boolean hasMiners) {
        float x = s.winWidth - CARD_WIDTH - CARD_X_MARGIN + 14f;
        return new WindowRect(x, top(sel, hasMiners) + 2 * LINE + 8f, BUTTON_W, BUTTON_H);
    }

    public static void draw(HudOverlay hud, GameState s, TargetInfo sel, boolean hasMiners) {
        Site site = sel.site;
        float x = s.winWidth - CARD_WIDTH - CARD_X_MARGIN + 14f;
        float y = top(sel, hasMiners);
        String about = site.isKnown() ? site.def.description() : "A RETURN THAT DOES NOT MATCH ANYTHING CHARTED.";
        for (String line : TextWrap.lines(about.toUpperCase(java.util.Locale.ROOT), WRAP)) {
            hud.drawText(x, y, TEXT, line, HudOverlay.MUTED);
            y += LINE;
        }
        WindowRect b = button(s, sel, hasMiners);
        float distance = sel.getPosition().distance(s.ship.position);
        hud.drawText(b.x() + BUTTON_W + 14f, b.y() + 7f, TEXT, String.format("DIST: %.0f KM", distance), HudOverlay.MUTED);
        if (!site.isKnown()) drawScanHint(hud, s, b);
        else if (site.canSalvage()) drawSalvage(hud, s.discoveries, site, b);
        else hud.drawText(b.x(), b.y() + 7f, TEXT, "SALVAGED", HudOverlay.GREEN);
    }

    private static void drawScanHint(HudOverlay hud, GameState s, WindowRect b) {
        double range = SurveyScan.range(s, s.discoveries.rules);
        hud.drawText(b.x(), b.y() + 7f, TEXT, String.format("HOLD V WITHIN %.0f KM TO SCAN", range), HudOverlay.GOLD);
    }

    private static void drawSalvage(HudOverlay hud, Discoveries d, Site site, WindowRect b) {
        boolean busy = d.salvage.site() == site;
        hud.drawRect(b.x(), b.y(), b.width(), b.height(), new HudOverlay.Rgba(0.10f, 0.24f, 0.20f, 0.95f));
        if (busy) hud.drawRect(b.x(), b.y(), b.width() * (float) d.salvage.share(d.rules), b.height(), new HudOverlay.Rgba(0.18f, 0.55f, 0.32f, 0.95f));
        hud.drawRect(b.x(), b.y(), b.width(), 1.5f, HudOverlay.GREEN);
        String label = busy ? String.format("SALVAGING %.0f%%", d.salvage.share(d.rules) * 100) : "SALVAGE";
        hud.drawText(b.x() + 10f, b.y() + 7f, TEXT, label, HudOverlay.WHITE);
    }

    /** A click on SALVAGE. @return true if it was on the button */
    public static boolean click(GameState s, float x, float y, boolean hasMiners) {
        TargetInfo sel = s.selectedTarget;
        if (sel == null || sel.site == null || !sel.site.canSalvage()) return false;
        if (!button(s, sel, hasMiners).contains(x, y)) return false;
        Discoveries d = s.discoveries;
        if (d.salvage.site() == sel.site) {
            d.salvage.cancel();
            s.setStatus("SALVAGE STOPPED");
        } else {
            s.setStatus(d.salvage.start(s, sel.site, d.rules));
        }
        return true;
    }
}
