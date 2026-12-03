package spaceinc.ui.story;

import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/** The frame both story windows share: a panel in the middle of the screen with a title. */
final class StoryPanel {
    static final float MARGIN = 22f;
    /** Where the content starts, down from the panel's top. */
    static final float CONTENT_Y = 52f;
    static final HudOverlay.Rgba MUTED = new HudOverlay.Rgba(0.65f, 0.72f, 0.82f, 0.9f);

    private StoryPanel() {}

    static WindowRect area(GameState s, float width, float height) {
        float h = Math.min(height, s.winHeight - 80f);
        return new WindowRect((s.winWidth - width) * 0.5f, (s.winHeight - h) * 0.5f, width, h);
    }

    static void frame(HudOverlay hud, WindowRect panel, String title, String hint) {
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.96f));
        hud.drawRect(panel.x(), panel.y(), panel.width(), 2f, HudOverlay.CYAN);
        hud.drawText(panel.x() + MARGIN, panel.y() + 16f, 1.75f, title, HudOverlay.CYAN);
        float hintX = panel.x() + panel.width() - MARGIN - HudOverlay.textWidth(hint, 1.2f);
        hud.drawText(hintX, panel.y() + 20f, 1.2f, hint, MUTED);
    }
}
