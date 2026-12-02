package spaceinc.ui.menu;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.List;

/**
 * Draws the license and notices screen. The AI content statement stays at the top on
 * every tab, so it is seen the first time the game is played.
 */
public final class LegalOverlay {
    private static final HudOverlay.Rgba SHADE = new HudOverlay.Rgba(0.0f, 0.01f, 0.02f, 0.80f);
    private static final HudOverlay.Rgba PANEL = new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.98f);
    private static final HudOverlay.Rgba TAB = new HudOverlay.Rgba(0.06f, 0.09f, 0.15f, 0.95f);
    private static final HudOverlay.Rgba CHOSEN = new HudOverlay.Rgba(0.14f, 0.32f, 0.44f, 0.98f);
    private static final HudOverlay.Rgba ACCEPT = new HudOverlay.Rgba(0.10f, 0.28f, 0.34f, 0.95f);
    private static final HudOverlay.Rgba DECLINE = new HudOverlay.Rgba(0.24f, 0.07f, 0.08f, 0.95f);
    private static final float SMALL = 1.3f;

    private LegalOverlay() {}

    public static void draw(HudOverlay hud, GameState s) {
        LegalLayout at = LegalLayout.of(s);
        hud.drawRect(0, 0, s.winWidth, s.winHeight, SHADE);
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), PANEL);
        hud.drawRect(at.x(), at.y(), at.width(), 2, HudOverlay.CYAN);
        drawHeading(hud, at);
        for (LegalState.Page page : LegalState.Page.values()) {
            HudOverlay.Rgba fill = page == s.legal.page ? CHOSEN : TAB;
            drawButton(hud, at.tab(page.ordinal()), page.label, fill);
        }
        drawDocument(hud, s, at);
        drawButtons(hud, s, at);
    }

    private static void drawHeading(HudOverlay hud, LegalLayout at) {
        float left = at.x() + LegalLayout.MARGIN;
        hud.drawText(left, at.y() + 16, 2.0f, "SPACEINC", HudOverlay.CYAN);
        hud.drawText(left, at.y() + 40, SMALL, LegalDocuments.COPYRIGHT, HudOverlay.MUTED);
        int width = (int) ((at.width() - LegalLayout.MARGIN * 2f) / (6f * SMALL));
        List<String> summary = LegalDocuments.wrap(LegalDocuments.aiSummary(), width);
        for (int i = 0; i < summary.size(); i++) {
            hud.drawText(left, at.y() + 62 + i * 14, SMALL, summary.get(i), HudOverlay.GOLD);
        }
    }

    private static void drawDocument(HudOverlay hud, GameState s, LegalLayout at) {
        List<String> lines = LegalController.lines(s);
        int first = LegalController.clampedScroll(s, lines.size());
        int shown = Math.min(at.visibleLines(), lines.size() - first);
        for (int i = 0; i < shown; i++) {
            hud.drawText(at.x() + LegalLayout.MARGIN, at.textTop() + i * LegalLayout.LINE_HEIGHT,
                LegalLayout.TEXT, lines.get(first + i), HudOverlay.WHITE);
        }
        if (lines.size() <= at.visibleLines()) return;
        drawScrollbar(hud, at, (float) first / lines.size(), (float) shown / lines.size());
        hud.drawText(at.x() + LegalLayout.MARGIN, at.scrollNoteY(), SMALL,
            "SCROLL FOR MORE: LINES " + (first + 1) + "-" + (first + shown) + " OF " + lines.size(),
            HudOverlay.CYAN);
    }

    /** @param start and size are parts of the whole document */
    private static void drawScrollbar(HudOverlay hud, LegalLayout at, float start, float size) {
        WindowRect track = at.scrollTrack();
        hud.drawRect(track.x(), track.y(), track.width(), track.height(), TAB);
        hud.drawRect(track.x(), track.y() + start * track.height(), track.width(),
            size * track.height(), HudOverlay.CYAN);
    }

    private static void drawButtons(HudOverlay hud, GameState s, LegalLayout at) {
        if (s.legal.mode == LegalState.Mode.ABOUT) {
            drawButton(hud, at.backButton(), "BACK", TAB);
            return;
        }
        drawButton(hud, at.acceptButton(), "I ACCEPT", ACCEPT);
        drawButton(hud, at.declineButton(), "DECLINE AND QUIT", DECLINE);
    }

    private static void drawButton(HudOverlay hud, WindowRect at, String label, HudOverlay.Rgba fill) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), fill);
        hud.drawRect(at.x(), at.y(), at.width(), 1.5f, HudOverlay.CYAN);
        // Each character is six units wide, the last without its one unit of spacing.
        float textWidth = (label.length() * 6f - 1f) * LegalLayout.TEXT;
        hud.drawText(at.x() + (at.width() - textWidth) * 0.5f, at.y() + (at.height() - 7f * LegalLayout.TEXT) * 0.5f,
            LegalLayout.TEXT, label, HudOverlay.WHITE);
    }
}
