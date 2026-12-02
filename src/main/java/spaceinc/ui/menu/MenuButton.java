package spaceinc.ui.menu;

import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

/**
 * How the buttons of the main menu and the pause menu look.
 */
final class MenuButton {
    enum Style {
        NORMAL(new HudOverlay.Rgba(0.09f, 0.16f, 0.24f, 0.95f), HudOverlay.CYAN, HudOverlay.WHITE),
        QUIT(new HudOverlay.Rgba(0.24f, 0.07f, 0.08f, 0.95f),
            new HudOverlay.Rgba(0.95f, 0.32f, 0.32f, 0.9f), HudOverlay.WHITE),
        DISABLED(new HudOverlay.Rgba(0.05f, 0.07f, 0.11f, 0.80f),
            new HudOverlay.Rgba(0.20f, 0.26f, 0.34f, 0.8f), new HudOverlay.Rgba(0.42f, 0.48f, 0.56f, 0.8f));

        private final HudOverlay.Rgba fill, border, text;

        Style(HudOverlay.Rgba fill, HudOverlay.Rgba border, HudOverlay.Rgba text) {
            this.fill = fill;
            this.border = border;
            this.text = text;
        }
    }

    private MenuButton() {}

    static void draw(HudOverlay hud, WindowRect at, String label, Style style) {
        hud.drawRect(at.x(), at.y(), at.width(), at.height(), style.fill);
        hud.drawRect(at.x(), at.y(), at.width(), 1.5f, style.border);
        hud.drawText(at.x() + 20, at.y() + (at.height() - 14f) * 0.5f, 1.7f, label, style.text);
    }
}
